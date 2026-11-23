package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class AnimationDownloader {
    private final AnimationLocalStorage storage;
    private final AnimationDownloadSource downloadSource;
    private final LottieJsonValidator validator;
    private final AnimationChecksumVerifier checksumVerifier;
    private final ExecutorService executorService;
    private final ConcurrentHashMap<DownloadKey, SharedDownloadTask> inFlight
            = new ConcurrentHashMap<>();
    private final Object lock = new Object();

    public AnimationDownloader(AnimationLocalStorage storage,
                               AnimationDownloadSource downloadSource) {
        this(storage, downloadSource, new LottieJsonValidator(),
                new AnimationChecksumVerifier(), Executors.newFixedThreadPool(2));
    }

    public AnimationDownloader(AnimationLocalStorage storage,
                               AnimationDownloadSource downloadSource,
                               LottieJsonValidator validator,
                               AnimationChecksumVerifier checksumVerifier,
                               ExecutorService executorService) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.downloadSource = Objects.requireNonNull(downloadSource, "downloadSource");
        this.validator = Objects.requireNonNull(validator, "validator");
        this.checksumVerifier = Objects.requireNonNull(checksumVerifier, "checksumVerifier");
        this.executorService = Objects.requireNonNull(executorService, "executorService");
    }

    public Future<AnimationResult<ResolvedAnimationAsset>> download(AnimationAsset asset) {
        Objects.requireNonNull(asset, "asset");
        DownloadKey key = new DownloadKey(asset.getId(), asset.getVersion());
        synchronized (lock) {
            SharedDownloadTask existing = inFlight.get(key);
            if (existing != null) {
                Future<AnimationResult<ResolvedAnimationAsset>> existingHandle =
                        existing.newHandleIfActive();
                if (existingHandle != null) {
                    return existingHandle;
                }
                inFlight.remove(key, existing);
            }

            SharedDownloadTask shared = new SharedDownloadTask(key, asset);
            Future<AnimationResult<ResolvedAnimationAsset>> handle = shared.newHandle();
            inFlight.put(key, shared);
            try {
                executorService.execute(shared.task);
            } catch (RejectedExecutionException exception) {
                inFlight.remove(key, shared);
                FutureTask<AnimationResult<ResolvedAnimationAsset>> failedTask =
                        new FutureTask<>(() -> AnimationResult.failure(
                                AnimationErrorCode.DOWNLOAD_FAILED,
                                "Animation download executor rejected the task"));
                failedTask.run();
                return failedTask;
            }
            return handle;
        }
    }

    public Future<AnimationResult<ResolvedAnimationAsset>> downloadAsset(AnimationAsset asset) {
        return download(asset);
    }

    public void shutdown() {
        executorService.shutdownNow();
    }

    private AnimationResult<ResolvedAnimationAsset> performDownload(AnimationAsset asset) {
        if (asset.getSource() != AnimationSource.DOWNLOADED
                || asset.getRemoteLocation() == null) {
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Downloaded animation requires a remote location");
        }
        AnimationResult<File> tempResult = storage.createTempFile(asset);
        if (tempResult.isFailure()) {
            return AnimationResult.failure(tempResult.getErrorCode(),
                    tempResult.getErrorMessage());
        }
        File temp = tempResult.getValue();
        try {
            if (isInterrupted()) {
                return cancelled();
            }
            AnimationResult<File> downloaded = downloadSource.download(asset, temp);
            if (downloaded == null || downloaded.isFailure()) {
                if (downloaded == null) {
                    return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                            "Animation download source returned no result");
                }
                return AnimationResult.failure(downloaded.getErrorCode(),
                        downloaded.getErrorMessage());
            }
            if (downloaded.getValue() == null
                    || !downloaded.getValue().getCanonicalFile().equals(temp.getCanonicalFile())) {
                return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                        "Animation download did not use the supplied temp file");
            }
            if (isInterrupted()) {
                return cancelled();
            }
            if (asset.getFileSize() > 0 && temp.length() != asset.getFileSize()) {
                return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                        "Downloaded animation size does not match catalog metadata");
            }
            AnimationResult<File> validated = validator.validate(temp);
            if (validated.isFailure()) {
                return failureFrom(validated);
            }
            if (asset.getSha256() != null) {
                AnimationResult<File> checksum = checksumVerifier.verify(temp, asset.getSha256());
                if (checksum.isFailure()) {
                    return failureFrom(checksum);
                }
            }
            AnimationResult<File> installed = storage.installValidated(asset, temp);
            if (installed.isFailure()) {
                return failureFrom(installed);
            }
            File localFile = installed.getValue();
            AnimationResult<File> indexed = storage.writeInstalledAsset(asset);
            if (indexed.isFailure()) {
                storage.deleteInstalledFile(localFile);
                return failureFrom(indexed);
            }
            AnimationInput input = () -> new FileInputStream(localFile);
            return AnimationResult.success(new ResolvedAnimationAsset(asset, input, localFile));
        } catch (IOException exception) {
            if (isInterrupted()) {
                return cancelled();
            }
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Animation download I/O failed");
        } catch (RuntimeException exception) {
            if (isInterrupted()) {
                return cancelled();
            }
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Animation download failed");
        } finally {
            storage.deleteTempFile(temp);
        }
    }

    private static <T> AnimationResult<ResolvedAnimationAsset> failureFrom(
            AnimationResult<T> result) {
        return AnimationResult.failure(result.getErrorCode(), result.getErrorMessage());
    }

    private static AnimationResult<ResolvedAnimationAsset> cancelled() {
        return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                "Animation download was cancelled");
    }

    private static boolean isInterrupted() {
        return Thread.currentThread().isInterrupted();
    }

    private static final class DownloadKey {
        private final String assetId;
        private final int version;

        private DownloadKey(String assetId, int version) {
            this.assetId = assetId;
            this.version = version;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof DownloadKey)) {
                return false;
            }
            DownloadKey candidate = (DownloadKey) other;
            return version == candidate.version && assetId.equals(candidate.assetId);
        }

        @Override
        public int hashCode() {
            return 31 * assetId.hashCode() + version;
        }
    }

    private final class SharedDownloadTask {
        private final DownloadKey key;
        private final FutureTask<AnimationResult<ResolvedAnimationAsset>> task;
        private int activeWaiters;
        private boolean abandoned;

        private SharedDownloadTask(DownloadKey key, AnimationAsset asset) {
            this.key = key;
            task = new FutureTask<AnimationResult<ResolvedAnimationAsset>>(
                    () -> performDownload(asset)) {
                @Override
                protected void done() {
                    finished();
                }
            };
        }

        private synchronized Future<AnimationResult<ResolvedAnimationAsset>> newHandle() {
            activeWaiters++;
            return new WaiterFuture(this);
        }

        private synchronized Future<AnimationResult<ResolvedAnimationAsset>>
        newHandleIfActive() {
            if (abandoned || task.isDone()) {
                return null;
            }
            return newHandle();
        }

        private synchronized boolean cancelWaiter() {
            activeWaiters--;
            abandoned = activeWaiters == 0;
            notifyAll();
            return abandoned;
        }

        private void finished() {
            synchronized (this) {
                notifyAll();
            }
            synchronized (lock) {
                inFlight.remove(key, this);
            }
        }
    }

    private static final class WaiterFuture
            implements Future<AnimationResult<ResolvedAnimationAsset>> {
        private final SharedDownloadTask shared;
        private boolean cancelled;

        private WaiterFuture(SharedDownloadTask shared) {
            this.shared = shared;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            boolean cancelTask;
            synchronized (shared) {
                if (cancelled || shared.task.isDone()) {
                    return false;
                }
                cancelled = true;
                cancelTask = shared.cancelWaiter();
            }
            if (cancelTask) {
                shared.task.cancel(mayInterruptIfRunning);
            }
            return true;
        }

        @Override
        public boolean isCancelled() {
            synchronized (shared) {
                return cancelled;
            }
        }

        @Override
        public boolean isDone() {
            synchronized (shared) {
                return cancelled || shared.task.isDone();
            }
        }

        @Override
        public AnimationResult<ResolvedAnimationAsset> get()
                throws InterruptedException, ExecutionException {
            synchronized (shared) {
                while (!cancelled && !shared.task.isDone()) {
                    shared.wait();
                }
                if (cancelled) {
                    throw new CancellationException();
                }
            }
            return shared.task.get();
        }

        @Override
        public AnimationResult<ResolvedAnimationAsset> get(long timeout, TimeUnit unit)
                throws InterruptedException, ExecutionException, TimeoutException {
            Objects.requireNonNull(unit, "unit");
            long remaining = unit.toNanos(timeout);
            long deadline = System.nanoTime() + remaining;
            synchronized (shared) {
                while (!cancelled && !shared.task.isDone()) {
                    if (remaining <= 0) {
                        throw new TimeoutException();
                    }
                    TimeUnit.NANOSECONDS.timedWait(shared, remaining);
                    remaining = deadline - System.nanoTime();
                }
                if (cancelled) {
                    throw new CancellationException();
                }
            }
            return shared.task.get();
        }
    }
}
