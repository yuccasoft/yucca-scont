package com.yuccasoft.yuccascont.feature.contribute.event.model;

import java.util.UUID;

public final class EventAttachment {
    public enum UploadStatus {
        PENDING,
        UPLOADED,
        FAILED
    }

    private final String id;
    private final String contentUri;
    private final String fileName;
    private final String mimeType;
    private final long sizeBytes;
    private final UploadStatus uploadStatus;
    private final String remoteReference;

    public EventAttachment(String id, String contentUri, String fileName, String mimeType,
                           long sizeBytes, UploadStatus uploadStatus, String remoteReference) {
        this.id = id;
        this.contentUri = contentUri;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.uploadStatus = uploadStatus;
        this.remoteReference = remoteReference;
    }

    public static EventAttachment pending(String contentUri, String fileName, String mimeType,
                                          long sizeBytes) {
        return new EventAttachment(UUID.randomUUID().toString(), contentUri, fileName, mimeType,
                sizeBytes, UploadStatus.PENDING, null);
    }

    public EventAttachment withUpload(String reference) {
        return new EventAttachment(id, contentUri, fileName, mimeType, sizeBytes,
                UploadStatus.UPLOADED, reference);
    }

    public EventAttachment withUploadFailure() {
        return new EventAttachment(id, contentUri, fileName, mimeType, sizeBytes,
                UploadStatus.FAILED, null);
    }

    public String getId() {
        return id;
    }

    public String getContentUri() {
        return contentUri;
    }

    public String getFileName() {
        return fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public UploadStatus getUploadStatus() {
        return uploadStatus;
    }

    public String getRemoteReference() {
        return remoteReference;
    }
}