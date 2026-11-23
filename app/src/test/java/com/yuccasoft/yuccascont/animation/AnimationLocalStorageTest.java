package com.yuccasoft.yuccascont.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class AnimationLocalStorageTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void usesCategoryStableIdAndVersionWithoutRemoteUrlInPath() throws Exception {
        AnimationLocalStorage storage = new AnimationLocalStorage(temporaryFolder.newFolder("root"));
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put("category", "effects");
        AnimationAsset asset = AnimationAsset.downloaded("presentation.confetti", 3,
                AnimationFormat.LOTTIE_JSON, "https://cdn.example.test/secret/token.json",
                metadata, null, 2);

        File installed = storage.getInstalledFile(asset);

        assertTrue(installed.getPath().endsWith(
                File.separator + "effects" + File.separator + "presentation.confetti-v3.json"));
        assertFalse(installed.getPath().contains("cdn.example.test"));
        assertEquals(3, asset.getVersion());
    }

    @Test
    public void unknownCategoryUsesOtherAndInstallIsPrivateAndVersioned() throws Exception {
        AnimationLocalStorage storage = new AnimationLocalStorage(temporaryFolder.newFolder("root"));
        AnimationAsset asset = AnimationAsset.downloaded("scene.arrival", 1,
                AnimationFormat.LOTTIE_JSON, "https://cdn.example.test/arrival.json",
                Collections.singletonMap("category", "../unsafe"), null, 1);
        AnimationResult<File> tempResult = storage.createTempFile(asset);
        write(tempResult.getValue(), new byte[] {1});

        AnimationResult<File> installed = storage.installValidated(asset, tempResult.getValue());

        assertTrue(installed.isSuccess());
        assertEquals("other", installed.getValue().getParentFile().getName());
        assertTrue(installed.getValue().isFile());
        assertFalse(tempResult.getValue().exists());
        assertTrue(installed.getValue().canRead());
        assertTrue(installed.getValue().canWrite());
        assertFalse(installed.getValue().canExecute());
    }

    @Test
    public void preservingOlderVersionAndRefusingSameVersionReplacement() throws Exception {
        AnimationLocalStorage storage = new AnimationLocalStorage(temporaryFolder.newFolder("root"));
        AnimationAsset versionOne = asset("saved", 1, 1);
        AnimationAsset versionTwo = asset("saved", 2, 1);

        AnimationResult<File> firstTemp = storage.createTempFile(versionOne);
        write(firstTemp.getValue(), new byte[] {1});
        File first = storage.installValidated(versionOne, firstTemp.getValue()).getValue();
        AnimationResult<File> secondTemp = storage.createTempFile(versionTwo);
        write(secondTemp.getValue(), new byte[] {2});
        File second = storage.installValidated(versionTwo, secondTemp.getValue()).getValue();

        assertTrue(first.isFile());
        assertTrue(second.isFile());
        assertNotEquals(first.getPath(), second.getPath());

        AnimationResult<File> replacementTemp = storage.createTempFile(versionTwo);
        write(replacementTemp.getValue(), new byte[] {3});
        AnimationResult<File> replacement = storage.installValidated(versionTwo,
                replacementTemp.getValue());
        assertTrue(replacement.isFailure());
        assertEquals(2, readByte(second));
        assertTrue(replacementTemp.getValue().isFile());
    }

    @Test
    public void readsAndWritesCatalogRoundTrip() throws Exception {
        AnimationLocalStorage storage = new AnimationLocalStorage(temporaryFolder.newFolder("root"));
        AnimationAsset asset = AnimationAsset.downloaded("presentation.remote", 4,
                AnimationFormat.LOTTIE_JSON, "https://cdn.example.test/remote.json",
                Collections.singletonMap("category", "scenes"), null, 8);
        AnimationCatalog catalog = new AnimationCatalog(1, Collections.singletonList(asset));

        assertTrue(storage.writeCatalog(catalog).isSuccess());
        AnimationResult<AnimationCatalog> read = storage.readCatalog();

        assertTrue(read.isSuccess());
        assertSame(AnimationFormat.LOTTIE_JSON, read.getValue().getAsset("presentation.remote")
                .getFormat());
        assertEquals("scenes", read.getValue().getAsset("presentation.remote")
                .getMetadata().get("category"));
    }

    private static AnimationAsset asset(String id, int version, long size) {
        return AnimationAsset.downloaded(id, version, AnimationFormat.LOTTIE_JSON,
                "https://cdn.example.test/" + id + ".json", Collections.emptyMap(), null, size);
    }

    private static void write(File file, byte[] bytes) throws Exception {
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(bytes);
        }
    }

    private static int readByte(File file) throws Exception {
        return java.nio.file.Files.readAllBytes(file.toPath())[0];
    }
}
