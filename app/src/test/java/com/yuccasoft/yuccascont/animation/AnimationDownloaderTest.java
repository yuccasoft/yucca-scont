package com.yuccasoft.yuccascont.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class AnimationDownloaderTest {
    private static final String VALID_JSON = "{\"v\":\"5.12.2\",\"w\":100,\"h\":100,"
            + "\"ip\":0,\"op\":30,\"layers\":[]}";

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void downloadsAndResolvesValidAnimationWithChecksum() throws Exception {
        byte[] bytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset asset = downloadedAsset("presentation.success", 1, bytes, true);
        AnimationLocalStorage storage = storage();
        AnimationDownloader downloader = downloader(storage,
                (candidate, temp) -> writeResult(temp, bytes));

        AnimationResult<ResolvedAnimationAsset> result = downloader.download(asset).get();

        assertTrue(result.isSuccess());
        assertTrue(result.getValue().hasLocalFile());
        assertSame(asset, result.getValue().getAsset());
        assertEquals(bytes.length, result.getValue().getInput().open().available());
        assertEquals(storage.getInstalledFile(asset).getCanonicalFile(),
                result.getValue().getLocalFile().getCanonicalFile());
        downloader.shutdown();
    }

    @Test
    public void rejectsChecksumWithoutInstalling() throws Exception {
        byte[] bytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset asset = AnimationAsset.downloaded("presentation.bad-checksum", 1,
                AnimationFormat.LOTTIE_JSON, "https://cdn.example.test/bad.json",
                Collections.emptyMap(), "0000000000000000000000000000000000000000000000000000000000000000",
                bytes.length);
        AnimationLocalStorage storage = storage();
        AnimationDownloader downloader = downloader(storage,
                (candidate, temp) -> writeResult(temp, bytes));

        AnimationResult<ResolvedAnimationAsset> result = downloader.download(asset).get();

        assertEquals(AnimationErrorCode.INVALID_CHECKSUM, result.getErrorCode());
        assertFalse(storage.getInstalledFile(asset).exists());
        assertNoTemps(storage.getRoot());
        downloader.shutdown();
    }

    @Test
    public void reportsInvalidJsonAndCleansTemp() throws Exception {
        byte[] bytes = "{\"v\":\"5\",\"layers\":[]}".getBytes(StandardCharsets.UTF_8);
        AnimationAsset asset = downloadedAsset("presentation.invalid", 1, bytes, false);
        AnimationLocalStorage storage = storage();
        AnimationDownloader downloader = downloader(storage,
                (candidate, temp) -> writeResult(temp, bytes));

        AnimationResult<ResolvedAnimationAsset> result = downloader.download(asset).get();

        assertEquals(AnimationErrorCode.INVALID_JSON, result.getErrorCode());
        assertFalse(storage.getInstalledFile(asset).exists());
        assertNoTemps(storage.getRoot());
        downloader.shutdown();
    }

    @Test
    public void reportsCancellationAndIOExceptionWithoutPartialFinal() throws Exception {
        AnimationAsset asset = downloadedAsset("presentation.cancel", 1,
                VALID_JSON.getBytes(StandardCharsets.UTF_8), false);
        AnimationLocalStorage storage = storage();
        AnimationDownloader cancelledDownloader = downloader(storage, (candidate, temp) -> {
            write(temp, new byte[] {1});
            Thread.currentThread().interrupt();
            throw new IOException("interrupted");
        });

        AnimationResult<ResolvedAnimationAsset> cancelled = cancelledDownloader.download(asset).get();
        assertEquals(AnimationErrorCode.CANCELLED, cancelled.getErrorCode());
        assertFalse(storage.getInstalledFile(asset).exists());
        assertNoTemps(storage.getRoot());
        cancelledDownloader.shutdown();

        AnimationDownloader failedDownloader = downloader(storage, (candidate, temp) -> {
            write(temp, new byte[] {1});
            throw new IOException("connection failed");
        });
        AnimationResult<ResolvedAnimationAsset> failed = failedDownloader.download(asset).get();
        assertEquals(AnimationErrorCode.DOWNLOAD_FAILED, failed.getErrorCode());
        assertFalse(storage.getInstalledFile(asset).exists());
        assertNoTemps(storage.getRoot());
        failedDownloader.shutdown();
    }

    @Test
    public void versionUpdatePreservesOldFileAndFailedUpdateKeepsInstalledCurrent() throws Exception {
        byte[] versionOneBytes = VALID_JSON.replace("5.12.2", "5.12.1")
                .getBytes(StandardCharsets.UTF_8);
        byte[] versionTwoBytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset versionOne = downloadedAsset("presentation.update", 1,
                versionOneBytes, true);
        AnimationAsset versionTwo = downloadedAsset("presentation.update", 2,
                versionTwoBytes, true);
        AnimationLocalStorage storage = storage();
        AtomicInteger call = new AtomicInteger();
        AnimationDownloader downloader = downloader(storage, (candidate, temp) -> {
            byte[] bytes = candidate.getVersion() == 1 ? versionOneBytes : versionTwoBytes;
            call.incrementAndGet();
            return writeResult(temp, bytes);
        });

        assertTrue(downloader.download(versionOne).get().isSuccess());
        File oldFile = storage.getInstalledFile(versionOne);
        assertTrue(downloader.download(versionTwo).get().isSuccess());
        File newFile = storage.getInstalledFile(versionTwo);
        byte[] newContents = java.nio.file.Files.readAllBytes(newFile.toPath());

        assertTrue(oldFile.isFile());
        assertTrue(newFile.isFile());

        AnimationAsset invalidVersionThree = downloadedAsset("presentation.update", 3,
                "not-json".getBytes(StandardCharsets.UTF_8), false);
        AnimationDownloader failedDownloader = downloader(storage,
                (candidate, temp) -> writeResult(temp, invalidVersionThreeBytes()));
        assertEquals(AnimationErrorCode.INVALID_JSON,
                failedDownloader.download(invalidVersionThree).get().getErrorCode());
        assertFalse(storage.getInstalledFile(invalidVersionThree).exists());
        assertTrue(newFile.isFile());
        assertTrue(java.util.Arrays.equals(newContents,
                java.nio.file.Files.readAllBytes(newFile.toPath())));
        assertEquals(2, call.get());
        downloader.shutdown();
        failedDownloader.shutdown();
    }

    @Test
    public void coalescesSameVersionThroughDistinctHandles() throws Exception {
        byte[] bytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset asset = downloadedAsset("presentation.duplicate", 1, bytes, false);
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AnimationDownloader downloader = downloader(storage(), (candidate, temp) -> {
            calls.incrementAndGet();
            entered.countDown();
            await(release);
            return writeResult(temp, bytes);
        });

        Future<AnimationResult<ResolvedAnimationAsset>> first = downloader.download(asset);
        assertTrue(entered.await(5, TimeUnit.SECONDS));
        Future<AnimationResult<ResolvedAnimationAsset>> duplicate = downloader.download(asset);

        assertNotSame(first, duplicate);
        release.countDown();
        assertTrue(first.get().isSuccess());
        assertTrue(duplicate.get().isSuccess());
        assertEquals(1, calls.get());
        downloader.shutdown();
    }

    @Test
    public void versionsOfSameAnimationDoNotCoalesce() throws Exception {
        byte[] bytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset versionOne = downloadedAsset("presentation.concurrent", 1, bytes, false);
        AnimationAsset versionTwo = downloadedAsset("presentation.concurrent", 2, bytes, false);
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch entered = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        AnimationDownloader downloader = downloader(storage(), (candidate, temp) -> {
            calls.incrementAndGet();
            entered.countDown();
            await(release);
            return writeResult(temp, bytes);
        });

        Future<AnimationResult<ResolvedAnimationAsset>> first = downloader.download(versionOne);
        Future<AnimationResult<ResolvedAnimationAsset>> second = downloader.download(versionTwo);

        boolean bothEntered = entered.await(5, TimeUnit.SECONDS);
        release.countDown();
        AnimationResult<ResolvedAnimationAsset> firstResult = first.get(5, TimeUnit.SECONDS);
        AnimationResult<ResolvedAnimationAsset> secondResult = second.get(5, TimeUnit.SECONDS);
        assertTrue("Expected two version-specific downloads, observed " + calls.get()
                        + ", result errors " + firstResult.getErrorCode() + "/"
                        + secondResult.getErrorCode(),
                bothEntered);
        assertEquals(2, calls.get());
        assertTrue(firstResult.isSuccess());
        assertTrue(secondResult.isSuccess());
        assertEquals(1, firstResult.getValue().getVersion());
        assertEquals(2, secondResult.getValue().getVersion());
        downloader.shutdown();
    }

    @Test
    public void cancellingOneWaiterDoesNotCancelSharedSameVersionDownload() throws Exception {
        byte[] bytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset asset = downloadedAsset("presentation.cancellation", 1, bytes, false);
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AnimationDownloader downloader = downloader(storage(), (candidate, temp) -> {
            calls.incrementAndGet();
            entered.countDown();
            await(release);
            return writeResult(temp, bytes);
        });

        Future<AnimationResult<ResolvedAnimationAsset>> first = downloader.download(asset);
        assertTrue(entered.await(5, TimeUnit.SECONDS));
        Future<AnimationResult<ResolvedAnimationAsset>> second = downloader.download(asset);

        assertTrue(first.cancel(true));
        assertTrue(first.isCancelled());
        assertFalse(second.isCancelled());
        try {
            first.get();
            fail("Cancelled waiter returned the shared result");
        } catch (CancellationException expected) {
            // Expected for this handle only.
        }
        release.countDown();
        assertTrue(second.get().isSuccess());
        assertEquals(1, calls.get());
        downloader.shutdown();
    }

    @Test
    public void indexWriteFailureDeletesNewlyInstalledFile() throws Exception {
        byte[] bytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset asset = downloadedAsset("presentation.index-failure", 1, bytes, false);
        File root = temporaryFolder.newFolder();
        assertTrue(new File(root, "installed.json").mkdir());
        AnimationLocalStorage storage = new AnimationLocalStorage(root);
        AnimationDownloader downloader = downloader(storage,
                (candidate, temp) -> writeResult(temp, bytes));

        AnimationResult<ResolvedAnimationAsset> result = downloader.download(asset).get();

        assertEquals(AnimationErrorCode.STORAGE_FAILED, result.getErrorCode());
        assertFalse(storage.getInstalledFile(asset).exists());
        assertNoTemps(root);
        downloader.shutdown();
    }

    private AnimationLocalStorage storage() throws Exception {
        return new AnimationLocalStorage(temporaryFolder.newFolder());
    }

    private static AnimationDownloader downloader(AnimationLocalStorage storage,
                                                   AnimationDownloadSource source) {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        return new AnimationDownloader(storage, source, new LottieJsonValidator(),
                new AnimationChecksumVerifier(), executor);
    }

    private static AnimationAsset downloadedAsset(String id, int version, byte[] bytes,
                                                   boolean checksum) throws Exception {
        String digest = checksum ? sha256(bytes) : null;
        return AnimationAsset.downloaded(id, version, AnimationFormat.LOTTIE_JSON,
                "https://cdn.example.test/" + id + ".json", Collections.emptyMap(),
                digest, bytes.length);
    }

    private static AnimationResult<File> writeResult(File file, byte[] bytes) throws IOException {
        write(file, bytes);
        return AnimationResult.success(file);
    }

    private static void write(File file, byte[] bytes) throws IOException {
        try (FileOutputStream output = new FileOutputStream(file, false)) {
            output.write(bytes);
        }
    }

    private static String sha256(byte[] bytes) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder result = new StringBuilder();
        for (byte value : digest) {
            result.append(String.format("%02x", value & 0xff));
        }
        return result.toString();
    }

    private static byte[] invalidVersionThreeBytes() {
        return "not-json".getBytes(StandardCharsets.UTF_8);
    }

    private static void await(CountDownLatch latch) throws IOException {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("cancelled", exception);
        }
    }

    private static void assertNoTemps(File directory) {
        File[] children = directory.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            assertFalse(child.getName().endsWith(".part"));
            if (child.isDirectory()) {
                assertNoTemps(child);
            }
        }
    }
}
