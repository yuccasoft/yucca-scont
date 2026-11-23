package com.yuccasoft.yuccascont.animation;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class AnimationCatalogParser {
    public static final long DEFAULT_MAX_FILE_SIZE = 5L * 1024L * 1024L;

    private final long maxFileSize;

    public AnimationCatalogParser() {
        this(DEFAULT_MAX_FILE_SIZE);
    }

    public AnimationCatalogParser(long maxFileSize) {
        if (maxFileSize < 0) {
            throw new IllegalArgumentException("maxFileSize cannot be negative");
        }
        this.maxFileSize = maxFileSize;
    }

    public AnimationResult<AnimationCatalog> parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                    "Animation catalog JSON is missing");
        }

        final JSONObject root;
        try {
            root = new JSONObject(json);
        } catch (JSONException exception) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                    "Animation catalog JSON is invalid");
        }

        try {
            int schemaVersion = readSchemaVersion(root);
            if (schemaVersion != AnimationCatalog.SCHEMA_VERSION) {
                return AnimationResult.failure(AnimationErrorCode.UNSUPPORTED_FEATURE,
                        "Unsupported animation catalog version: " + schemaVersion);
            }
            JSONArray entries = root.has("animations")
                    ? root.getJSONArray("animations") : root.getJSONArray("assets");
            List<AnimationAsset> assets = new ArrayList<>(entries.length());
            Set<String> ids = new HashSet<>();
            for (int index = 0; index < entries.length(); index++) {
                AnimationResult<AnimationAsset> parsedAsset = parseAsset(entries.getJSONObject(index));
                if (parsedAsset.isFailure()) {
                    return AnimationResult.failure(parsedAsset.getErrorCode(),
                            "Asset at index " + index + ": " + parsedAsset.getErrorMessage());
                }
                AnimationAsset asset = parsedAsset.getValue();
                if (!ids.add(asset.getId())) {
                    return AnimationResult.failure(AnimationErrorCode.COLLISION,
                            "Duplicate animation asset id: " + asset.getId());
                }
                assets.add(asset);
            }
            return AnimationResult.success(new AnimationCatalog(schemaVersion, assets));
        } catch (JSONException | IllegalArgumentException exception) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    safeMessage(exception, "Animation catalog is invalid"));
        }
    }

    private int readSchemaVersion(JSONObject root) throws JSONException {
        if (root.has("schemaVersion")) {
            return root.getInt("schemaVersion");
        }
        return root.getInt("version");
    }

    private AnimationResult<AnimationAsset> parseAsset(JSONObject entry) {
        try {
            String id = entry.getString("id");
            int version = entry.getInt("version");
            String formatName = entry.getString("format");
            AnimationFormat format;
            try {
                format = "lottie-json".equalsIgnoreCase(formatName)
                        ? AnimationFormat.LOTTIE_JSON
                        : AnimationFormat.valueOf(formatName);
            } catch (IllegalArgumentException exception) {
                return AnimationResult.failure(AnimationErrorCode.UNSUPPORTED_FEATURE,
                        "Unsupported animation format: " + formatName);
            }

            AnimationSource source;
            try {
                source = AnimationSource.valueOf(
                        entry.getString("source").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                        "Unsupported animation source");
            }

            long fileSize = readFileSize(entry);
            if (fileSize > maxFileSize) {
                return AnimationResult.failure(AnimationErrorCode.TOO_LARGE,
                        "Animation asset exceeds maximum file size: " + id);
            }
            Map<String, String> metadata = readMetadata(entry);
            String sha256 = optionalString(entry, "sha256");
            if (sha256 != null && !sha256.matches("[0-9a-f]{64}")) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_CHECKSUM,
                        "Animation asset has an invalid SHA-256 checksum: " + id);
            }
            AnimationAsset asset;
            if (source == AnimationSource.BUNDLED) {
                String assetPath = entry.optString("assetPath", null);
                if (assetPath == null || assetPath.trim().isEmpty()) {
                    return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                            "Bundled animation asset path is missing: " + id);
                }
                asset = AnimationAsset.bundled(id, version, format, assetPath, metadata,
                        sha256, fileSize);
            } else {
                String remoteLocation = optionalString(entry, "remoteLocation");
                if (remoteLocation == null) {
                    remoteLocation = optionalString(entry, "url");
                }
                if (remoteLocation == null) {
                    return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                            "Downloaded animation remote location is missing: " + id);
                }
                URI uri = parseRemoteLocation(remoteLocation);
                asset = new AnimationAsset(id, version, format,
                        AnimationSourceDescriptor.downloaded(), metadata, sha256, fileSize, uri);
            }
            return AnimationResult.success(asset);
        } catch (JSONException | IllegalArgumentException exception) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    safeMessage(exception, "Animation asset entry is invalid"));
        }
    }

    private static long readFileSize(JSONObject entry) throws JSONException {
        if (entry.has("fileSize")) {
            return entry.getLong("fileSize");
        }
        if (entry.has("fileSizeBytes")) {
            return entry.getLong("fileSizeBytes");
        }
        return entry.getLong("size");
    }

    private static Map<String, String> readMetadata(JSONObject entry) throws JSONException {
        JSONObject jsonMetadata = entry.optJSONObject("metadata");
        if (jsonMetadata == null) {
            return new LinkedHashMap<>();
        }
        Map<String, String> metadata = new LinkedHashMap<>();
        Iterator<String> keys = jsonMetadata.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            metadata.put(key, jsonMetadata.getString(key));
        }
        return metadata;
    }

    private static String optionalString(JSONObject json, String key) throws JSONException {
        if (!json.has(key) || json.isNull(key)) {
            return null;
        }
        return json.getString(key);
    }

    private static URI parseRemoteLocation(String location) {
        try {
            return new URI(location);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("remoteLocation is not a valid URI", exception);
        }
    }

    private static String safeMessage(Exception exception, String fallback) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty() ? fallback : message;
    }
}
