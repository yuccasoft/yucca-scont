package com.yuccasoft.yuccascont.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class DefaultAnimationAssetRepositoryTest {
    private static final String VALID_JSON = "{\"v\":\"5.12.2\",\"w\":100,\"h\":100,"
            + "\"ip\":0,\"op\":30,\"layers\":[]}";

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void resolvesBundledDirectlyAndReportsAvailabilityWithoutRemoteCatalog() throws Exception {
        FakeBundledSource bundled = new FakeBundledSource();
        bundled.put("animations/characters/yucca/waving.json", VALID_JSON);
        FakeCatalogSource catalog = FakeCatalogSource.failure(
                AnimationErrorCode.DOWNLOAD_FAILED, "offline");
        DefaultAnimationAssetRepository repository = repository(storage(), bundled, catalog,
                (asset, file) -> AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                        "unexpected download"));

        AnimationResult<ResolvedAnimationAsset> resolved = repository.resolveAsset(
                "yucca.character.waving").get();
        AnimationResult<Boolean> available = repository.isAvailable(
                "yucca.character.waving").get();
        AnimationResult<File> local = repository.getLocalFile("yucca.character.waving").get();

        assertTrue(resolved.isSuccess());
        assertNull(resolved.getValue().getLocalFile());
        assertEquals(VALID_JSON, readAll(resolved.getValue().getInput().open()));
        assertTrue(available.getValue());
        assertEquals(AnimationErrorCode.UNSUPPORTED_FEATURE, local.getErrorCode());
        assertEquals(0, catalog.fetchCount.get());
        repository.shutdown();
    }

    @Test
    public void corruptRemoteCacheDoesNotDisableBundledAnimations() throws Exception {
        AnimationLocalStorage storage = storage();
        File catalogFile = new File(storage.getRoot(), "catalog.json");
        storage.getRoot().mkdirs();
        try (FileOutputStream output = new FileOutputStream(catalogFile)) {
            output.write("not-json".getBytes(StandardCharsets.UTF_8));
        }
        FakeBundledSource bundled = new FakeBundledSource();
        bundled.put("animations/characters/yucca/waving.json", VALID_JSON);
        DefaultAnimationAssetRepository repository = repository(storage, bundled,
                FakeCatalogSource.failure(AnimationErrorCode.DOWNLOAD_FAILED, "offline"),
                validDownloadSource(VALID_JSON));

        assertTrue(repository.isAvailable("yucca.character.waving").get().getValue());
        assertTrue(repository.resolveAsset("yucca.character.waving").get().isSuccess());
        repository.shutdown();
    }

    @Test
    public void resolvesInstalledAssetOfflineWhenCachedRemoteCatalogIsMissing() throws Exception {
        AnimationLocalStorage storage = storage();
        AnimationAsset versionOne = remoteAsset("effects.spark", 1, VALID_JSON.length());
        AnimationDownloader installer = new AnimationDownloader(storage,
                validDownloadSource(VALID_JSON));
        assertTrue(installer.download(versionOne).get().isSuccess());
        installer.shutdown();
        DefaultAnimationAssetRepository repository = repository(storage,
                new FakeBundledSource(), FakeCatalogSource.failure(
                        AnimationErrorCode.MISSING_ASSET, "not configured"),
                (asset, file) -> AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                        "offline"));

        AnimationResult<AnimationCatalog> loaded = repository.loadCatalog().get();
        AnimationResult<ResolvedAnimationAsset> resolved = repository.resolveAsset(
                versionOne.getId()).get();

        assertTrue(loaded.isSuccess());
        assertTrue(resolved.isSuccess());
        assertEquals(1, resolved.getValue().getVersion());
        assertTrue(resolved.getValue().hasLocalFile());
        repository.shutdown();
    }

    @Test
    public void failedVersionUpdateKeepsOlderInstalledAssetResolvable() throws Exception {
        AnimationLocalStorage storage = storage();
        byte[] versionOneBytes = VALID_JSON.getBytes(StandardCharsets.UTF_8);
        AnimationAsset versionOne = remoteAsset("characters.update", 1, versionOneBytes.length);
        AnimationAsset versionTwo = remoteAsset("characters.update", 2, versionOneBytes.length);
        storage.writeCatalog(catalog(versionOne));
        FakeCatalogSource catalog = FakeCatalogSource.success(catalogJson(versionTwo));
        AtomicInteger versionTwoDownloads = new AtomicInteger();
        AnimationDownloadSource downloads = (asset, temp) -> {
            if (asset.getVersion() == 2) {
                versionTwoDownloads.incrementAndGet();
                return write(temp, "not-json".getBytes(StandardCharsets.UTF_8));
            }
            return write(temp, versionOneBytes);
        };
        DefaultAnimationAssetRepository repository = repository(storage,
                new FakeBundledSource(), catalog, downloads);
        assertTrue(repository.downloadAsset(versionOne.getId()).get().isSuccess());

        assertTrue(repository.refreshCatalog().get().isSuccess());
        assertEquals(AnimationErrorCode.DOWNLOAD_FAILED,
                repository.downloadAsset(versionOne.getId()).get().getErrorCode());
        AnimationResult<ResolvedAnimationAsset> fallback = repository.resolveAsset(
                versionOne.getId()).get();

        assertTrue(fallback.isSuccess());
        assertEquals(1, fallback.getValue().getVersion());
        assertEquals(1, versionTwoDownloads.get());
        assertEquals(1, storage.readInstalledCatalog().getValue()
                .getAsset(versionOne.getId()).getVersion());
        repository.shutdown();
    }

    @Test
    public void failedRefreshPreservesCachedCatalogAndRegistry() throws Exception {
        AnimationLocalStorage storage = storage();
        AnimationAsset current = remoteAsset("scenes.current", 1, VALID_JSON.length());
        storage.writeCatalog(catalog(current));
        FakeCatalogSource catalog = FakeCatalogSource.failure(
                AnimationErrorCode.DOWNLOAD_FAILED, "network unavailable");
        DefaultAnimationAssetRepository repository = repository(storage,
                new FakeBundledSource(), catalog, validDownloadSource(VALID_JSON));
        assertTrue(repository.loadCatalog().get().isSuccess());

        AnimationResult<AnimationCatalog> refresh = repository.refreshCatalog().get();
        AnimationResult<Map<String, String>> metadata = repository.getMetadata(
                current.getId()).get();

        assertEquals(AnimationErrorCode.DOWNLOAD_FAILED, refresh.getErrorCode());
        assertTrue(metadata.isSuccess());
        assertEquals("1", storage.readCatalog().getValue()
                .getAsset(current.getId()).getMetadata().get("version"));
        repository.shutdown();
    }

    @Test
    public void rejectsBundledRemoteCollisionWithoutReplacingCachedCatalog() throws Exception {
        AnimationLocalStorage storage = storage();
        AnimationAsset current = remoteAsset("scenes.current", 1, VALID_JSON.length());
        storage.writeCatalog(catalog(current));
        AnimationAsset collision = remoteAsset("yucca.character.waving", 2, VALID_JSON.length());
        FakeCatalogSource catalog = FakeCatalogSource.success(catalogJson(collision));
        DefaultAnimationAssetRepository repository = repository(storage,
                new FakeBundledSource(), catalog, validDownloadSource(VALID_JSON));
        assertTrue(repository.loadCatalog().get().isSuccess());

        AnimationResult<AnimationCatalog> refresh = repository.refreshCatalog().get();

        assertEquals(AnimationErrorCode.COLLISION, refresh.getErrorCode());
        assertEquals(current.getId(), storage.readCatalog().getValue().getAssets().get(0).getId());
        assertTrue(repository.resolveAsset("yucca.character.waving").get().isFailure());
        repository.shutdown();
    }

    @Test
    public void reportsMissingBundledAssetAndUnknownId() throws Exception {
        DefaultAnimationAssetRepository repository = repository(storage(),
                new FakeBundledSource(), FakeCatalogSource.failure(
                        AnimationErrorCode.MISSING_ASSET, "not configured"),
                validDownloadSource(VALID_JSON));

        AnimationResult<Boolean> bundledAvailable = repository.isAvailable(
                "yucca.character.talking").get();
        AnimationResult<ResolvedAnimationAsset> bundledResolved = repository.resolveAsset(
                "yucca.character.talking").get();
        AnimationResult<ResolvedAnimationAsset> unknown = repository.resolveAsset(
                "unknown.asset").get();

        assertFalse(bundledAvailable.getValue());
        assertEquals(AnimationErrorCode.MISSING_ASSET, bundledResolved.getErrorCode());
        assertEquals(AnimationErrorCode.UNKNOWN_ID, unknown.getErrorCode());
        repository.shutdown();
    }

    private AnimationLocalStorage storage() throws Exception {
        return new AnimationLocalStorage(temporaryFolder.newFolder());
    }

    private static DefaultAnimationAssetRepository repository(
            AnimationLocalStorage storage, FakeBundledSource bundled,
            FakeCatalogSource catalog, AnimationDownloadSource downloadSource) {
        AnimationDownloader downloader = new AnimationDownloader(storage, downloadSource);
        return new DefaultAnimationAssetRepository(storage, bundled,
                AnimationBundledCatalog.create(), catalog, downloader);
    }

    private static AnimationAsset remoteAsset(String id, int version, long size) {
        Map<String, String> metadata = new HashMap<>();
        metadata.put("version", String.valueOf(version));
        metadata.put("category", id.substring(0, id.indexOf('.')));
        return AnimationAsset.downloaded(id, version, AnimationFormat.LOTTIE_JSON,
                "https://cdn.example.test/" + id + "-v" + version + ".json",
                metadata, null, size);
    }

    private static AnimationDownloadSource validDownloadSource(String contents) {
        byte[] bytes = contents.getBytes(StandardCharsets.UTF_8);
        return (asset, file) -> write(file, bytes);
    }

    private static AnimationResult<File> write(File file, byte[] bytes) throws IOException {
        try (FileOutputStream output = new FileOutputStream(file, false)) {
            output.write(bytes);
        }
        return AnimationResult.success(file);
    }

    private static AnimationCatalog catalog(AnimationAsset asset) {
        return new AnimationCatalog(AnimationCatalog.SCHEMA_VERSION,
                java.util.Collections.singletonList(asset));
    }

    private static String catalogJson(AnimationAsset asset) throws Exception {
        JSONObject entry = new JSONObject()
                .put("id", asset.getId())
                .put("version", asset.getVersion())
                .put("format", "lottie-json")
                .put("source", "DOWNLOADED")
                .put("remoteLocation", asset.getRemoteLocation().toString())
                .put("fileSize", asset.getFileSize())
                .put("metadata", new JSONObject(asset.getMetadata()));
        return new JSONObject()
                .put("schemaVersion", 1)
                .put("assets", new JSONArray().put(entry))
                .toString();
    }

    private static String readAll(InputStream input) throws IOException {
        try (input) {
            byte[] bytes = input.readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private static final class FakeBundledSource implements AnimationBundledSource {
        private final Map<String, String> assets = new HashMap<>();

        void put(String path, String contents) {
            assets.put(path, contents);
        }

        @Override
        public AnimationResult<InputStream> open(String assetPath) {
            String contents = assets.get(assetPath);
            if (contents == null) {
                return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                        "Missing bundled asset: " + assetPath);
            }
            return AnimationResult.success(new ByteArrayInputStream(
                    contents.getBytes(StandardCharsets.UTF_8)));
        }

        @Override
        public AnimationResult<String> readAllText(String assetPath) {
            String contents = assets.get(assetPath);
            return contents == null
                    ? AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Missing bundled asset: " + assetPath)
                    : AnimationResult.success(contents);
        }
    }

    private static final class FakeCatalogSource implements AnimationCatalogSource {
        private final AtomicInteger fetchCount = new AtomicInteger();
        private AnimationResult<String> result;

        private FakeCatalogSource(AnimationResult<String> result) {
            this.result = result;
        }

        static FakeCatalogSource success(String catalog) {
            return new FakeCatalogSource(AnimationResult.success(catalog));
        }

        static FakeCatalogSource failure(AnimationErrorCode code, String message) {
            return new FakeCatalogSource(AnimationResult.failure(code, message));
        }

        @Override
        public AnimationResult<String> fetch() {
            fetchCount.incrementAndGet();
            return result;
        }
    }
}
