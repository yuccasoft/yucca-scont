package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;

public final class DefaultAnimationAssetRepository implements AnimationAssetRepository {
    private final AnimationLocalStorage storage;
    private final AnimationBundledSource bundledSource;
    private final AnimationCatalog bundledCatalog;
    private final AnimationCatalogSource catalogSource;
    private final AnimationDownloader downloader;
    private final ExecutorService executor;
    private final AnimationCatalogParser parser;

    private AnimationCatalog remoteCatalog = emptyCatalog();
    private AnimationCatalog installedCatalog = emptyCatalog();
    private AnimationAssetRegistry registry;
    private boolean catalogLoaded;

    public DefaultAnimationAssetRepository(AnimationLocalStorage storage,
                                           AnimationBundledSource bundledSource,
                                           AnimationCatalog bundledCatalog,
                                           AnimationCatalogSource catalogSource,
                                           AnimationDownloader downloader) {
        this(storage, bundledSource, bundledCatalog, catalogSource, downloader,
                new AnimationCatalogParser(), Executors.newSingleThreadExecutor());
    }

    public DefaultAnimationAssetRepository(AnimationLocalStorage storage,
                                           AnimationBundledSource bundledSource,
                                           AnimationCatalog bundledCatalog,
                                           AnimationCatalogSource catalogSource,
                                           AnimationDownloader downloader,
                                           AnimationCatalogParser parser,
                                           ExecutorService executor) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.bundledSource = Objects.requireNonNull(bundledSource, "bundledSource");
        this.bundledCatalog = validateBundledCatalog(
                Objects.requireNonNull(bundledCatalog, "bundledCatalog"));
        this.catalogSource = Objects.requireNonNull(catalogSource, "catalogSource");
        this.downloader = Objects.requireNonNull(downloader, "downloader");
        this.parser = Objects.requireNonNull(parser, "parser");
        this.executor = Objects.requireNonNull(executor, "executor");
        AnimationResult<AnimationAssetRegistry> initial = buildRegistry(
                this.bundledCatalog, emptyCatalog(), emptyCatalog());
        if (initial.isFailure()) {
            throw new IllegalArgumentException(initial.getErrorMessage());
        }
        registry = initial.getValue();
    }

    @Override
    public Future<AnimationResult<AnimationCatalog>> loadCatalog() {
        return submit(() -> loadCatalogState());
    }

    @Override
    public Future<AnimationResult<AnimationCatalog>> refreshCatalog() {
        return submit(this::refreshCatalogState);
    }

    @Override
    public Future<AnimationResult<ResolvedAnimationAsset>> resolveAsset(String assetId) {
        return submit(() -> resolveAssetState(assetId));
    }

    @Override
    public Future<AnimationResult<File>> getLocalFile(String assetId) {
        return submit(() -> {
            AnimationResult<AnimationAsset> metadata = loadAndFind(assetId);
            if (metadata.isFailure()) {
                return failureFrom(metadata);
            }
            AnimationAsset asset = metadata.getValue();
            if (asset.getSource() == AnimationSource.BUNDLED) {
                return AnimationResult.failure(AnimationErrorCode.UNSUPPORTED_FEATURE,
                        "Bundled animation assets do not have writable local files");
            }
            AnimationResult<File> installed = installedFile(asset.getId());
            if (installed.isFailure()) {
                return installed;
            }
            return AnimationResult.success(installed.getValue());
        });
    }

    @Override
    public Future<AnimationResult<Boolean>> isAvailable(String assetId) {
        return submit(() -> {
            AnimationResult<AnimationAsset> metadata = loadAndFind(assetId);
            if (metadata.isFailure()) {
                return metadata.getErrorCode() == AnimationErrorCode.UNKNOWN_ID
                        ? AnimationResult.success(false) : failureFrom(metadata);
            }
            AnimationAsset asset = metadata.getValue();
            if (asset.getSource() == AnimationSource.DOWNLOADED) {
                return AnimationResult.success(installedFile(asset.getId()).isSuccess());
            }
            AnimationResult<InputStream> opened = bundledSource.open(
                    asset.getSourceDescriptor().getAssetPath());
            if (opened.isSuccess()) {
                try {
                    opened.getValue().close();
                } catch (IOException exception) {
                    return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                            "Unable to close bundled animation asset");
                }
                return AnimationResult.success(true);
            }
            if (opened.getErrorCode() == AnimationErrorCode.MISSING_ASSET) {
                return AnimationResult.success(false);
            }
            return failureFrom(opened);
        });
    }

    @Override
    public Future<AnimationResult<ResolvedAnimationAsset>> downloadAsset(String assetId) {
        return submit(() -> downloadOrReuse(assetId));
    }

    @Override
    public Future<AnimationResult<ResolvedAnimationAsset>> preload(String assetId) {
        return submit(() -> downloadOrReuse(assetId));
    }

    @Override
    public Future<AnimationResult<Map<String, String>>> getMetadata(String assetId) {
        return submit(() -> {
            AnimationResult<AnimationAsset> found = loadAndFind(assetId);
            if (found.isFailure()) {
                return failureFrom(found);
            }
            return AnimationResult.success(Collections.unmodifiableMap(
                    new LinkedHashMap<>(found.getValue().getMetadata())));
        });
    }

    @Override
    public void shutdown() {
        executor.shutdownNow();
        downloader.shutdown();
    }

    private AnimationResult<AnimationCatalog> loadCatalogState() {
        if (catalogLoaded) {
            return AnimationResult.success(new AnimationCatalog(
                    AnimationCatalog.SCHEMA_VERSION, registry.getAssets()));
        }
        AnimationResult<AnimationCatalog> remoteResult = storage.readCatalog(parser);
        AnimationResult<AnimationCatalog> installedResult = storage.readInstalledCatalog();
        AnimationCatalog remote = remoteResult.isSuccess() ? remoteResult.getValue() : emptyCatalog();
        AnimationCatalog installed = installedResult.isSuccess()
                ? installedResult.getValue() : emptyCatalog();
        AnimationResult<AnimationAssetRegistry> merged = buildRegistry(
                bundledCatalog, remote, installed);
        if (merged.isFailure()) {
            return failureFrom(merged);
        }
        remoteCatalog = remote;
        installedCatalog = installed;
        registry = merged.getValue();
        catalogLoaded = true;
        return AnimationResult.success(new AnimationCatalog(
                AnimationCatalog.SCHEMA_VERSION, registry.getAssets()));
    }

    private AnimationResult<AnimationCatalog> refreshCatalogState() {
        AnimationResult<AnimationCatalog> installedResult = storage.readInstalledCatalog();
        if (installedResult.isFailure()
                && installedResult.getErrorCode() != AnimationErrorCode.MISSING_ASSET) {
            return failureFrom(installedResult);
        }
        AnimationCatalog candidateInstalled = installedResult.isSuccess()
                ? installedResult.getValue() : emptyCatalog();
        AnimationResult<String> fetched = catalogSource.fetch();
        if (fetched.isFailure()) {
            return failureFrom(fetched);
        }
        AnimationResult<AnimationCatalog> parsed = parser.parse(fetched.getValue());
        if (parsed.isFailure()) {
            return failureFrom(parsed);
        }
        AnimationCatalog candidate = parsed.getValue();
        AnimationResult<AnimationAssetRegistry> merged = buildRegistry(
                bundledCatalog, candidate, candidateInstalled);
        if (merged.isFailure()) {
            return failureFrom(merged);
        }
        AnimationResult<File> written = storage.writeCatalog(candidate);
        if (written.isFailure()) {
            return failureFrom(written);
        }
        remoteCatalog = candidate;
        installedCatalog = candidateInstalled;
        registry = merged.getValue();
        catalogLoaded = true;
        return AnimationResult.success(new AnimationCatalog(
                AnimationCatalog.SCHEMA_VERSION, registry.getAssets()));
    }

    private AnimationResult<ResolvedAnimationAsset> resolveAssetState(String assetId) {
        AnimationResult<AnimationAsset> found = loadAndFind(assetId);
        if (found.isFailure()) {
            return failureFrom(found);
        }
        AnimationAsset asset = found.getValue();
        if (asset.getSource() == AnimationSource.BUNDLED) {
            return resolveBundled(asset);
        }
        AnimationResult<File> installed = installedFile(asset.getId());
        if (installed.isFailure()) {
            return failureFrom(installed);
        }
        AnimationAsset installedAsset = installedCatalog.getAsset(asset.getId());
        File file = installed.getValue();
        AnimationInput input = () -> new FileInputStream(file);
        return AnimationResult.success(new ResolvedAnimationAsset(installedAsset, input, file));
    }

    private AnimationResult<ResolvedAnimationAsset> resolveBundled(AnimationAsset asset) {
        String path = asset.getSourceDescriptor().getAssetPath();
        AnimationResult<InputStream> probe = bundledSource.open(path);
        if (probe.isFailure()) {
            return failureFrom(probe);
        }
        try {
            probe.getValue().close();
        } catch (IOException exception) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to close bundled animation asset");
        }
        AnimationInput input = () -> {
            AnimationResult<InputStream> opened = bundledSource.open(path);
            if (opened.isFailure()) {
                throw new IOException(opened.getErrorMessage());
            }
            return opened.getValue();
        };
        return AnimationResult.success(new ResolvedAnimationAsset(asset, input, null));
    }

    private AnimationResult<ResolvedAnimationAsset> downloadOrReuse(String assetId) {
        AnimationResult<AnimationAsset> found = loadAndFind(assetId);
        if (found.isFailure()) {
            return failureFrom(found);
        }
        AnimationAsset asset = found.getValue();
        if (asset.getSource() == AnimationSource.BUNDLED) {
            return resolveBundled(asset);
        }
        AnimationAsset remote = remoteCatalog.getAsset(assetId);
        if (remote == null) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Remote metadata is unavailable for animation: " + assetId);
        }
        AnimationAsset installed = installedCatalog.getAsset(assetId);
        if (installed != null && installed.getVersion() == remote.getVersion()
                && installedFile(assetId).isSuccess()) {
            File file = storage.getInstalledFile(installed);
            return AnimationResult.success(new ResolvedAnimationAsset(installed,
                    () -> new FileInputStream(file), file));
        }
        Future<AnimationResult<ResolvedAnimationAsset>> download = downloader.download(remote);
        try {
            AnimationResult<ResolvedAnimationAsset> result = download.get();
            if (result.isSuccess()) {
                AnimationResult<AnimationCatalog> reread = storage.readInstalledCatalog();
                if (reread.isFailure()) {
                    return failureFrom(reread);
                }
                installedCatalog = reread.getValue();
                AnimationResult<AnimationAssetRegistry> merged = buildRegistry(
                        bundledCatalog, remoteCatalog, installedCatalog);
                if (merged.isSuccess()) {
                    registry = merged.getValue();
                }
            }
            return result;
        } catch (InterruptedException exception) {
            download.cancel(true);
            Thread.currentThread().interrupt();
            return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                    "Animation operation was cancelled");
        } catch (ExecutionException exception) {
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Animation download failed");
        }
    }

    private AnimationResult<AnimationAsset> loadAndFind(String assetId) {
        if (assetId == null || assetId.trim().isEmpty()) {
            return AnimationResult.failure(AnimationErrorCode.UNKNOWN_ID,
                    "Animation asset id is required");
        }
        AnimationResult<AnimationCatalog> loaded = loadCatalogState();
        if (loaded.isFailure()) {
            return failureFrom(loaded);
        }
        return registry.find(assetId);
    }

    private AnimationResult<File> installedFile(String assetId) {
        AnimationAsset installed = installedCatalog.getAsset(assetId);
        if (installed == null) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Animation asset is not installed: " + assetId);
        }
        File file = storage.getInstalledFile(installed);
        if (!file.isFile() || (installed.getFileSize() > 0 && file.length() != installed.getFileSize())) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Installed animation file is missing or invalid: " + assetId);
        }
        return AnimationResult.success(file);
    }

    private static AnimationResult<AnimationAssetRegistry> buildRegistry(
            AnimationCatalog bundled, AnimationCatalog remote, AnimationCatalog installed) {
        try {
            Map<String, AnimationAsset> merged = new LinkedHashMap<>();
            for (AnimationAsset asset : bundled.getAssets()) {
                if (asset.getSource() != AnimationSource.BUNDLED) {
                    return invalid("Bundled catalog contains a downloaded asset: " + asset.getId());
                }
                if (merged.put(asset.getId(), asset) != null) {
                    return collision(asset.getId());
                }
            }
            for (AnimationAsset asset : remote.getAssets()) {
                if (asset.getSource() != AnimationSource.DOWNLOADED) {
                    return invalid("Remote catalog contains a bundled asset: " + asset.getId());
                }
                if (merged.containsKey(asset.getId())) {
                    return collision(asset.getId());
                }
                merged.put(asset.getId(), asset);
            }
            for (AnimationAsset asset : installed.getAssets()) {
                if (asset.getSource() != AnimationSource.DOWNLOADED) {
                    return invalid("Installed index contains a bundled asset: " + asset.getId());
                }
                AnimationAsset existing = merged.get(asset.getId());
                if (existing != null && existing.getSource() == AnimationSource.BUNDLED) {
                    return collision(asset.getId());
                }
                if (existing == null) {
                    merged.put(asset.getId(), asset);
                }
            }
            AnimationAssetRegistry registry = new AnimationAssetRegistry();
            registry.registerAll(new ArrayList<>(merged.values()));
            return AnimationResult.success(registry);
        } catch (RuntimeException exception) {
            return invalid("Animation catalogs cannot be merged");
        }
    }

    private static AnimationCatalog validateBundledCatalog(AnimationCatalog catalog) {
        for (AnimationAsset asset : catalog.getAssets()) {
            if (asset.getSource() != AnimationSource.BUNDLED) {
                throw new IllegalArgumentException("Bundled catalog contains a downloaded asset");
            }
        }
        return catalog;
    }

    private static AnimationResult<AnimationAssetRegistry> invalid(String message) {
        return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG, message);
    }

    private static AnimationResult<AnimationAssetRegistry> collision(String id) {
        return AnimationResult.failure(AnimationErrorCode.COLLISION,
                "Bundled and remote animation asset ids collide: " + id);
    }

    private <T> Future<AnimationResult<T>> submit(Callable<AnimationResult<T>> operation) {
        FutureTask<AnimationResult<T>> task = new FutureTask<>(() -> {
            try {
                return operation.call();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                        "Animation operation was cancelled");
            } catch (RuntimeException exception) {
                return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                        "Animation repository operation failed");
            }
        });
        try {
            executor.execute(task);
        } catch (RejectedExecutionException exception) {
            task = new FutureTask<>(() -> AnimationResult.failure(
                    AnimationErrorCode.STORAGE_FAILED, "Animation repository is shut down"));
            task.run();
        }
        return task;
    }

    private static <T, R> AnimationResult<T> failureFrom(AnimationResult<R> failure) {
        return AnimationResult.failure(failure.getErrorCode(), failure.getErrorMessage());
    }

    private static AnimationCatalog emptyCatalog() {
        return new AnimationCatalog(AnimationCatalog.SCHEMA_VERSION, Collections.emptyList());
    }
}
