package com.yuccasoft.yuccascont.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AnimationAssetSystemTest {
    private static final String VALID_ID = "presentation.success-confetti";

    @Test
    public void parsesBundledAndDownloadedCatalogEntries() throws Exception {
        JSONObject bundled = bundledEntry(VALID_ID, "animations/success.json");
        JSONObject downloaded = downloadedEntry("presentation.remote", "https://cdn.example.test/a.json");
        downloaded.put("metadata", new JSONObject().put("channel", "seasonal"));

        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(
                catalog(bundled, downloaded));

        assertTrue(result.isSuccess());
        assertEquals(1, result.getValue().getSchemaVersion());
        assertEquals(2, result.getValue().getAssets().size());
        assertEquals(AnimationSource.BUNDLED,
                result.getValue().getAsset(VALID_ID).getSource());
        assertEquals("seasonal",
                result.getValue().getAsset("presentation.remote").getMetadata().get("channel"));
    }

    @Test
    public void parsesDocumentedPublicDownloadedCatalogShape() throws Exception {
        String json = new JSONObject()
                .put("schemaVersion", 1)
                .put("animations", new JSONArray().put(new JSONObject()
                        .put("id", "yucca.effect.confetti")
                        .put("version", 2)
                        .put("format", "lottie-json")
                        .put("source", "downloaded")
                        .put("url", "https://cdn.example.test/confetti.json")
                        .put("size", 18000)))
                .toString();

        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(json);

        assertTrue(result.isSuccess());
        AnimationAsset asset = result.getValue().getAsset("yucca.effect.confetti");
        assertEquals(AnimationSource.DOWNLOADED, asset.getSource());
        assertEquals(18000L, asset.getFileSize());
    }

    @Test
    public void rejectsInvalidStableId() throws Exception {
        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(
                catalog(bundledEntry("Presentation/Bad", "animations/bad.json")));

        assertEquals(AnimationErrorCode.INVALID_CATALOG, result.getErrorCode());
    }

    @Test
    public void rejectsDuplicateIds() throws Exception {
        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(
                catalog(bundledEntry(VALID_ID, "animations/a.json"),
                        bundledEntry(VALID_ID, "animations/b.json")));

        assertEquals(AnimationErrorCode.COLLISION, result.getErrorCode());
    }

    @Test
    public void requiresHttpsForDownloadedAssets() throws Exception {
        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(
                catalog(downloadedEntry("presentation.remote", "http://cdn.example.test/a.json")));

        assertEquals(AnimationErrorCode.INVALID_CATALOG, result.getErrorCode());
    }

    @Test
    public void rejectsUnsupportedFormat() throws Exception {
        JSONObject entry = bundledEntry(VALID_ID, "animations/a.json").put("format", "DOT_LOTTIE");

        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(catalog(entry));

        assertEquals(AnimationErrorCode.UNSUPPORTED_FEATURE, result.getErrorCode());
    }

    @Test
    public void rejectsConfiguredMaximumFileSize() throws Exception {
        JSONObject entry = bundledEntry(VALID_ID, "animations/a.json").put("fileSize", 11);

        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser(10).parse(catalog(entry));

        assertEquals(AnimationErrorCode.TOO_LARGE, result.getErrorCode());
    }

    @Test
    public void reportsMissingBundledAssetPath() throws Exception {
        JSONObject entry = bundledEntry(VALID_ID, "animations/a.json");
        entry.remove("assetPath");

        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse(catalog(entry));

        assertEquals(AnimationErrorCode.MISSING_ASSET, result.getErrorCode());
    }

    @Test
    public void rejectsMalformedJson() {
        AnimationResult<AnimationCatalog> result = new AnimationCatalogParser().parse("{");

        assertEquals(AnimationErrorCode.INVALID_JSON, result.getErrorCode());
    }

    @Test
    public void registryRejectsCollisionsAndPreservesBundledRegistration() {
        AnimationAsset bundled = AnimationAsset.bundled(VALID_ID, 1,
                AnimationFormat.LOTTIE_JSON, "animations/bundled.json",
                Collections.singletonMap("offline", "true"), null, 100);
        AnimationAssetRegistry registry = new AnimationAssetRegistry();
        registry.register(bundled);
        AnimationAsset downloaded = AnimationAsset.downloaded(VALID_ID, 2,
                AnimationFormat.LOTTIE_JSON, "https://cdn.example.test/a.json",
                Collections.singletonMap("offline", "false"), null, 100);

        AnimationResult<AnimationAsset> collision = registry.register(downloaded);

        assertEquals(AnimationErrorCode.COLLISION, collision.getErrorCode());
        assertSame(bundled, registry.find(VALID_ID).getValue());
        assertEquals("true", registry.find(VALID_ID).getValue().getMetadata().get("offline"));
    }

    @Test
    public void mergeGivesBundledCatalogPrecedenceByRejectingDownloadedConflict() {
        AnimationAsset bundled = AnimationAsset.bundled(VALID_ID, 1,
                AnimationFormat.LOTTIE_JSON, "animations/bundled.json",
                Collections.singletonMap("availableOffline", "true"), null, 100);
        AnimationAsset downloaded = AnimationAsset.downloaded(VALID_ID, 2,
                AnimationFormat.LOTTIE_JSON, "https://cdn.example.test/a.json",
                Collections.emptyMap(), null, 100);

        AnimationResult<AnimationAssetRegistry> result = AnimationAssetRegistry.merge(
                new AnimationCatalog(1, Collections.singletonList(bundled)),
                new AnimationCatalog(1, Collections.singletonList(downloaded)));

        assertEquals(AnimationErrorCode.COLLISION, result.getErrorCode());
    }

    @Test
    public void unknownRegistryIdReturnsTypedMissingResult() {
        AnimationResult<AnimationAsset> result = new AnimationAssetRegistry().find("missing.asset");

        assertEquals(AnimationErrorCode.UNKNOWN_ID, result.getErrorCode());
        assertNull(result.getValue());
    }

    @Test
    public void assetMetadataIsDefensivelyCopied() {
        Map<String, String> metadata = new HashMap<>();
        metadata.put("theme", "night");
        AnimationAsset asset = AnimationAsset.bundled(VALID_ID, 1,
                AnimationFormat.LOTTIE_JSON, "animations/a.json", metadata, null, 0);

        metadata.put("theme", "day");
        assertThrows(UnsupportedOperationException.class,
                () -> asset.getMetadata().put("theme", "other"));
        assertEquals("night", asset.getMetadata().get("theme"));
    }

    @Test
    public void resolvedAssetExposesInputAndOptionalLocalFile() throws IOException {
        AnimationAsset asset = AnimationAsset.bundled(VALID_ID, 1,
                AnimationFormat.LOTTIE_JSON, "animations/a.json",
                Collections.singletonMap("offline", "true"), null, 2);
        ResolvedAnimationAsset resolved = new ResolvedAnimationAsset(
                asset, () -> new ByteArrayInputStream(new byte[] {1, 2}), null);

        assertTrue(resolved.getInput().open().available() == 2);
        assertFalse(resolved.hasLocalFile());
        assertEquals("true", resolved.getMetadata().get("offline"));
    }

    private static JSONObject bundledEntry(String id, String assetPath) throws Exception {
        return baseEntry(id, AnimationSource.BUNDLED).put("assetPath", assetPath);
    }

    private static JSONObject downloadedEntry(String id, String remoteLocation) throws Exception {
        return baseEntry(id, AnimationSource.DOWNLOADED).put("remoteLocation", remoteLocation);
    }

    private static JSONObject baseEntry(String id, AnimationSource source) throws Exception {
        return new JSONObject()
                .put("id", id)
                .put("version", 1)
                .put("format", AnimationFormat.LOTTIE_JSON.name())
                .put("source", source.name())
                .put("fileSize", 0)
                .put("metadata", new JSONObject());
    }

    private static String catalog(JSONObject... assets) throws Exception {
        JSONArray entries = new JSONArray();
        for (JSONObject asset : assets) {
            entries.put(asset);
        }
        return new JSONObject()
                .put("schemaVersion", 1)
                .put("assets", entries)
                .toString();
    }
}
