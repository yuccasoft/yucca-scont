package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.util.Objects;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class OkHttpAnimationDownloadSource implements AnimationDownloadSource {
    public static final long DEFAULT_MAX_BYTES = 5L * 1024L * 1024L;
    private static final int BUFFER_SIZE = 8192;

    private final OkHttpClient client;
    private final long maxBytes;

    public OkHttpAnimationDownloadSource() {
        this(new OkHttpClient());
    }

    public OkHttpAnimationDownloadSource(OkHttpClient client) {
        this(client, DEFAULT_MAX_BYTES);
    }

    public OkHttpAnimationDownloadSource(OkHttpClient client, long maxBytes) {
        this.client = Objects.requireNonNull(client, "client").newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build();
        if (maxBytes <= 0) {
            throw new IllegalArgumentException("maxBytes must be greater than zero");
        }
        this.maxBytes = maxBytes;
    }

    @Override
    public AnimationResult<File> download(AnimationAsset asset, File tempFile) {
        Objects.requireNonNull(asset, "asset");
        Objects.requireNonNull(tempFile, "tempFile");
        if (asset.getSource() != AnimationSource.DOWNLOADED
                || asset.getRemoteLocation() == null) {
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Downloaded animation remote is required");
        }
        if (!"https".equalsIgnoreCase(asset.getRemoteLocation().getScheme())) {
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Animation download requires HTTPS");
        }

        Request request = new Request.Builder().url(asset.getRemoteLocation().toString()).get().build();
        Call call = client.newCall(request);
        try (Response response = call.execute()) {
            if (Thread.currentThread().isInterrupted()) {
                call.cancel();
                return failureAndDelete(tempFile, AnimationErrorCode.CANCELLED,
                        "Animation download was cancelled");
            }
            if (!response.isSuccessful()) {
                return failureAndDelete(tempFile, AnimationErrorCode.DOWNLOAD_FAILED,
                        "Animation download returned HTTP status " + response.code());
            }
            ResponseBody body = response.body();
            if (body == null) {
                return failureAndDelete(tempFile, AnimationErrorCode.DOWNLOAD_FAILED,
                        "Animation download body is missing");
            }
            long contentLength = body.contentLength();
            if (contentLength > maxBytes) {
                return failureAndDelete(tempFile, AnimationErrorCode.TOO_LARGE,
                        "Animation download exceeds maximum size");
            }
            writeResponse(body, tempFile);
            if (tempFile.length() > maxBytes) {
                return failureAndDelete(tempFile, AnimationErrorCode.TOO_LARGE,
                        "Animation download exceeds maximum size");
            }
            return AnimationResult.success(tempFile);
        } catch (TooLargeIOException exception) {
            return failureAndDelete(tempFile, AnimationErrorCode.TOO_LARGE,
                    "Animation download exceeds maximum size");
        } catch (InterruptedIOException | InterruptedException exception) {
            Thread.currentThread().interrupt();
            call.cancel();
            return failureAndDelete(tempFile, AnimationErrorCode.CANCELLED,
                    "Animation download was cancelled");
        } catch (IOException exception) {
            if (Thread.currentThread().isInterrupted()) {
                return failureAndDelete(tempFile, AnimationErrorCode.CANCELLED,
                        "Animation download was cancelled");
            }
            return failureAndDelete(tempFile, AnimationErrorCode.DOWNLOAD_FAILED,
                    "Animation download failed");
        }
    }

    private void writeResponse(ResponseBody body, File tempFile)
            throws IOException, InterruptedException {
        try (InputStream input = body.byteStream();
             OutputStream output = new FileOutputStream(tempFile, false)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            long bytesRead = 0;
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                bytesRead += count;
                if (bytesRead > maxBytes) {
                    throw new TooLargeIOException();
                }
                output.write(buffer, 0, count);
            }
            output.flush();
        }
    }

    private static AnimationResult<File> failureAndDelete(
            File tempFile, AnimationErrorCode errorCode, String message) {
        if (tempFile.exists()) {
            tempFile.delete();
        }
        return AnimationResult.failure(errorCode, message);
    }

    private static final class TooLargeIOException extends IOException {
    }
}
