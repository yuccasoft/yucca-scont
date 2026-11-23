package com.yuccasoft.yuccascont.animation;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public final class AnimationAsset {
    private static final Pattern STABLE_ID_PATTERN =
            Pattern.compile("[a-z0-9]+(?:[.-][a-z0-9]+)*");
    private static final Pattern SHA256_PATTERN = Pattern.compile("[0-9a-f]{64}");

    private final String id;
    private final int version;
    private final AnimationFormat format;
    private final AnimationSourceDescriptor sourceDescriptor;
    private final Map<String, String> metadata;
    private final String sha256;
    private final long fileSize;
    private final URI remoteLocation;

    public AnimationAsset(String id, int version, AnimationFormat format,
                          AnimationSourceDescriptor sourceDescriptor, Map<String, String> metadata,
                          String sha256, long fileSize, URI remoteLocation) {
        this.id = requireStableId(id);
        if (version <= 0) {
            throw new IllegalArgumentException("version must be greater than zero");
        }
        this.version = version;
        this.format = Objects.requireNonNull(format, "format");
        this.sourceDescriptor = Objects.requireNonNull(sourceDescriptor, "sourceDescriptor");
        this.metadata = immutableMetadata(metadata);
        this.sha256 = validateOptionalSha256(sha256);
        if (fileSize < 0) {
            throw new IllegalArgumentException("fileSize cannot be negative");
        }
        this.fileSize = fileSize;
        this.remoteLocation = remoteLocation;
        if (sourceDescriptor.getSource() == AnimationSource.DOWNLOADED) {
            if (remoteLocation == null
                    || !"https".equalsIgnoreCase(remoteLocation.getScheme())
                    || remoteLocation.getHost() == null) {
                throw new IllegalArgumentException("downloaded assets require an HTTPS remoteLocation");
            }
            if (sourceDescriptor.hasAssetPath()) {
                throw new IllegalArgumentException("downloaded assets cannot have a local assetPath");
            }
        } else if (remoteLocation != null) {
            throw new IllegalArgumentException("bundled assets cannot have a remoteLocation");
        }
    }

    public static AnimationAsset bundled(
        String id, 
        int version, 
        AnimationFormat format,
        String assetPath, 
        Map<String, String> metadata,
        String sha256, 
        long fileSize
    ) {
        return new AnimationAsset(
            id, 
            version, 
            format,
            AnimationSourceDescriptor.bundled(assetPath), 
            metadata, 
            sha256, 
            fileSize, 
            null
        );
    }

    public static AnimationAsset downloaded(String id, int version, AnimationFormat format,
                                            String remoteLocation, Map<String, String> metadata,
                                            String sha256, long fileSize) {
        return new AnimationAsset(id, version, format,
                AnimationSourceDescriptor.downloaded(), metadata, sha256, fileSize,
                parseUri(remoteLocation));
    }

    public String getId() {
        return id;
    }

    public int getVersion() {
        return version;
    }

    public AnimationFormat getFormat() {
        return format;
    }

    public AnimationSource getSource() {
        return sourceDescriptor.getSource();
    }

    public AnimationSourceDescriptor getSourceDescriptor() {
        return sourceDescriptor;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public String getSha256() {
        return sha256;
    }

    public long getFileSize() {
        return fileSize;
    }

    public URI getRemoteLocation() {
        return remoteLocation;
    }

    private static String requireStableId(String id) {
        if (id == null || !STABLE_ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("id must contain lowercase dot or hyphen segments");
        }
        return id;
    }

    private static Map<String, String> immutableMetadata(Map<String, String> metadata) {
        if (metadata == null) {
            return Collections.emptyMap();
        }
        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : metadata.entrySet()) {
            copy.put(Objects.requireNonNull(entry.getKey(), "metadata key"),
                    Objects.requireNonNull(entry.getValue(), "metadata value"));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static String validateOptionalSha256(String sha256) {
        if (sha256 == null || sha256.isEmpty()) {
            return null;
        }
        if (!SHA256_PATTERN.matcher(sha256).matches()) {
            throw new IllegalArgumentException("sha256 must be 64 lowercase hexadecimal characters");
        }
        return sha256;
    }

    private static URI parseUri(String location) {
        if (location == null) {
            return null;
        }
        try {
            return new URI(location);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("remoteLocation is not a valid URI", exception);
        }
    }
}
