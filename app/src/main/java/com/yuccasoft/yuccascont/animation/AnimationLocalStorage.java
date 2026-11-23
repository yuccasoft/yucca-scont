package com.yuccasoft.yuccascont.animation;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class AnimationLocalStorage {
    public static final String CATEGORY_KEY = "category";
    private static final String CATALOG_FILE_NAME = "catalog.json";
    private static final String INSTALLED_CATALOG_FILE_NAME = "installed.json";

    private final File root;

    public AnimationLocalStorage(File root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    public static AnimationLocalStorage forAndroid(Context context) {
        Objects.requireNonNull(context, "context");
        return new AnimationLocalStorage(new File(
                context.getApplicationContext().getNoBackupFilesDir(), "animations"));
    }

    public File getRoot() {
        return root;
    }

    public synchronized AnimationResult<File> ensureStorage() {
        if (!ensurePrivateDirectory(root)) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to create animation storage");
        }
        for (String category : new String[] {"characters", "effects", "scenes", "other"}) {
            if (!ensurePrivateDirectory(new File(root, category))) {
                return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                        "Unable to create animation category directory");
            }
        }
        return AnimationResult.success(root);
    }

    public File getInstalledFile(AnimationAsset asset) {
        Objects.requireNonNull(asset, "asset");
        return new File(new File(root, categoryFor(asset)),
                asset.getId() + "-v" + asset.getVersion() + extensionFor(asset));
    }

    public synchronized AnimationResult<File> createTempFile(AnimationAsset asset) {
        AnimationResult<File> storageResult = ensureStorage();
        if (storageResult.isFailure()) {
            return storageResult;
        }
        File directory = getInstalledFile(asset).getParentFile();
        if (!ensurePrivateDirectory(directory)) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to create animation temp directory");
        }
        try {
            File temp = File.createTempFile(".animation-", ".part", directory);
            makePrivateFile(temp);
            return AnimationResult.success(temp);
        } catch (IOException exception) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to create animation temp file");
        }
    }

    public synchronized AnimationResult<File> installValidated(AnimationAsset asset, File temp) {
        Objects.requireNonNull(asset, "asset");
        Objects.requireNonNull(temp, "temp");
        AnimationResult<File> storageResult = ensureStorage();
        if (storageResult.isFailure()) {
            return storageResult;
        }
        File destination = getInstalledFile(asset);
        File parent = destination.getParentFile();
        if (!ensurePrivateDirectory(parent) || !sameDirectory(temp, destination)) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Animation temp file is not in the destination directory");
        }
        if (!temp.isFile()) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Validated animation temp file is missing");
        }
        if (destination.exists()) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Animation asset version is already installed");
        }
        if (!temp.renameTo(destination)) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to atomically install animation asset");
        }
        makePrivateFile(destination);
        return AnimationResult.success(destination);
    }

    public AnimationResult<AnimationCatalog> readCatalog() {
        return readCatalog(new AnimationCatalogParser());
    }

    public AnimationResult<AnimationCatalog> readCatalog(AnimationCatalogParser parser) {
        return readCatalogFile(new File(root, CATALOG_FILE_NAME), parser,
                "Animation catalog is not installed");
    }

    public AnimationResult<AnimationCatalog> readInstalledCatalog() {
        return readCatalogFile(new File(root, INSTALLED_CATALOG_FILE_NAME),
                new AnimationCatalogParser(), "Animation installed index is not available");
    }

    public AnimationResult<File> writeCatalog(AnimationCatalog catalog) {
        return writeCatalogFile(catalog, new File(root, CATALOG_FILE_NAME));
    }

    public synchronized AnimationResult<File> writeInstalledAsset(AnimationAsset asset) {
        Objects.requireNonNull(asset, "asset");
        if (asset.getSource() != AnimationSource.DOWNLOADED) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Only downloaded assets can be added to the installed index");
        }
        AnimationResult<AnimationCatalog> currentResult = readInstalledCatalog();
        Map<String, AnimationAsset> installed = new LinkedHashMap<>();
        if (currentResult.isSuccess()) {
            for (AnimationAsset current : currentResult.getValue().getAssets()) {
                installed.put(current.getId(), current);
            }
        } else if (currentResult.getErrorCode() != AnimationErrorCode.MISSING_ASSET) {
            return AnimationResult.failure(currentResult.getErrorCode(),
                    currentResult.getErrorMessage());
        }
        AnimationAsset current = installed.get(asset.getId());
        if (current == null || current.getVersion() <= asset.getVersion()) {
            installed.put(asset.getId(), asset);
        }
        AnimationCatalog index = new AnimationCatalog(AnimationCatalog.SCHEMA_VERSION,
                new ArrayList<>(installed.values()));
        return writeCatalogFile(index, new File(root, INSTALLED_CATALOG_FILE_NAME));
    }

    private AnimationResult<AnimationCatalog> readCatalogFile(
            File catalogFile, AnimationCatalogParser parser, String missingMessage) {
        Objects.requireNonNull(parser, "parser");
        if (!catalogFile.isFile()) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET, missingMessage);
        }
        try (InputStream input = new FileInputStream(catalogFile)) {
            long length = catalogFile.length();
            if (length > 5L * 1024L * 1024L) {
                return AnimationResult.failure(AnimationErrorCode.TOO_LARGE,
                        "Animation catalog exceeds maximum size");
            }
            byte[] bytes = readBounded(input, length);
            return parser.parse(new String(bytes, StandardCharsets.UTF_8));
        } catch (IOException exception) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to read animation catalog");
        }
    }

    private AnimationResult<File> writeCatalogFile(AnimationCatalog catalog, File destination) {
        Objects.requireNonNull(catalog, "catalog");
        AnimationResult<File> storageResult = ensureStorage();
        if (storageResult.isFailure()) {
            return storageResult;
        }
        File temp = null;
        try {
            temp = File.createTempFile(".catalog-", ".part", root);
            makePrivateFile(temp);
            writeAll(temp, encodeCatalog(catalog).getBytes(StandardCharsets.UTF_8));
            if (!temp.renameTo(destination)) {
                return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                        "Unable to atomically write animation catalog");
            }
            makePrivateFile(destination);
            return AnimationResult.success(destination);
        } catch (IOException | JSONException exception) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to write animation catalog");
        } finally {
            deleteIfPresent(temp);
        }
    }

    public void deleteTempFile(File temp) {
        deleteIfPresent(temp);
    }

    void deleteInstalledFile(File installed) {
        deleteIfPresent(installed);
    }

    private static String categoryFor(AnimationAsset asset) {
        String configured = asset.getMetadata().get(CATEGORY_KEY);
        String normalized = configured == null ? "" : configured.toLowerCase(Locale.ROOT);
        if (isKnownCategory(normalized)) {
            return normalized;
        }
        int separator = asset.getId().indexOf('.');
        if (separator > 0) {
            String idCategory = asset.getId().substring(0, separator);
            if (isKnownCategory(idCategory)) {
                return idCategory;
            }
        }
        return "other";
    }

    private static boolean isKnownCategory(String category) {
        return "characters".equals(category)
                || "effects".equals(category)
                || "scenes".equals(category);
    }

    private static String extensionFor(AnimationAsset asset) {
        return asset.getFormat() == AnimationFormat.LOTTIE_JSON ? ".json" : ".bin";
    }

    private static String encodeCatalog(AnimationCatalog catalog) throws JSONException {
        JSONArray assets = new JSONArray();
        for (AnimationAsset asset : catalog.getAssets()) {
            JSONObject entry = new JSONObject()
                    .put("id", asset.getId())
                    .put("version", asset.getVersion())
                    .put("format", asset.getFormat().name())
                    .put("source", asset.getSource().name())
                    .put("fileSize", asset.getFileSize())
                    .put("metadata", new JSONObject(asset.getMetadata()));
            if (asset.getSha256() != null) {
                entry.put("sha256", asset.getSha256());
            }
            if (asset.getSource() == AnimationSource.DOWNLOADED) {
                entry.put("remoteLocation", asset.getRemoteLocation().toString());
            } else {
                entry.put("assetPath", asset.getSourceDescriptor().getAssetPath());
            }
            assets.put(entry);
        }
        return new JSONObject()
                .put("schemaVersion", catalog.getSchemaVersion())
                .put("assets", assets)
                .toString();
    }

    private static boolean sameDirectory(File first, File second) {
        try {
            return Objects.equals(first.getCanonicalFile().getParentFile(),
                    second.getCanonicalFile().getParentFile());
        } catch (IOException exception) {
            return false;
        }
    }

    private static byte[] readBounded(InputStream input, long maximum) throws IOException {
        byte[] bytes = new byte[(int) maximum];
        int offset = 0;
        while (offset < bytes.length) {
            int read = input.read(bytes, offset, bytes.length - offset);
            if (read == -1) {
                break;
            }
            offset += read;
        }
        if (offset != bytes.length) {
            byte[] compact = new byte[offset];
            System.arraycopy(bytes, 0, compact, 0, offset);
            return compact;
        }
        return bytes;
    }

    private static void writeAll(File file, byte[] bytes) throws IOException {
        try (OutputStream output = new FileOutputStream(file, false)) {
            output.write(bytes);
            output.flush();
        }
    }

    private static boolean ensurePrivateDirectory(File directory) {
        if ((directory.exists() && directory.isDirectory())
                || (!directory.exists() && (directory.mkdirs() || directory.isDirectory()))) {
            makePrivateDirectory(directory);
            return directory.isDirectory();
        }
        return false;
    }

    private static void makePrivateDirectory(File directory) {
        directory.setReadable(false, false);
        directory.setWritable(false, false);
        directory.setExecutable(false, false);
        directory.setReadable(true, true);
        directory.setWritable(true, true);
        directory.setExecutable(true, true);
    }

    private static void makePrivateFile(File file) {
        file.setReadable(false, false);
        file.setWritable(false, false);
        file.setExecutable(false, false);
        file.setReadable(true, true);
        file.setWritable(true, true);
    }

    private static void deleteIfPresent(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }
}
