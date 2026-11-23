package com.yuccasoft.yuccascont.animation;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class OkHttpAnimationCatalogSource implements AnimationCatalogSource {
    public static final long DEFAULT_MAX_BYTES = 1024L * 1024L;
    private static final int BUFFER_SIZE = 8192;

    private final OkHttpClient client;
    private final URI catalogUrl;
    private final long maxBytes;

    public OkHttpAnimationCatalogSource(URI catalogUrl) {
        this(new OkHttpClient(), catalogUrl, DEFAULT_MAX_BYTES);
    }

    public OkHttpAnimationCatalogSource(OkHttpClient client, URI catalogUrl) {
        this(client, catalogUrl, DEFAULT_MAX_BYTES);
    }

    public OkHttpAnimationCatalogSource(OkHttpClient client, URI catalogUrl, long maxBytes) {
        this.client = Objects.requireNonNull(client, "client").newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build();
        this.catalogUrl = catalogUrl;
        if (catalogUrl != null && (!"https".equalsIgnoreCase(catalogUrl.getScheme())
                || catalogUrl.getHost() == null)) {
            throw new IllegalArgumentException("catalogUrl must use HTTPS");
        }
        if (maxBytes <= 0) {
            throw new IllegalArgumentException("maxBytes must be greater than zero");
        }
        this.maxBytes = maxBytes;
    }

    @Override
    public AnimationResult<String> fetch() {
        if (catalogUrl == null) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Animation catalog URL is not configured");
        }
        Call call = client.newCall(new Request.Builder().url(catalogUrl.toString()).get().build());
        try (Response response = call.execute()) {
            if (Thread.currentThread().isInterrupted()) {
                call.cancel();
                return cancelled();
            }
            if (!response.isSuccessful()) {
                return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                        "Animation catalog returned HTTP status " + response.code());
            }
            ResponseBody body = response.body();
            if (body == null) {
                return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                        "Animation catalog response body is missing");
            }
            if (body.contentLength() > maxBytes) {
                return AnimationResult.failure(AnimationErrorCode.TOO_LARGE,
                        "Animation catalog exceeds maximum size");
            }
            return AnimationResult.success(readBounded(body));
        } catch (TooLargeIOException exception) {
            return AnimationResult.failure(AnimationErrorCode.TOO_LARGE,
                    "Animation catalog exceeds maximum size");
        } catch (InterruptedIOException | InterruptedException exception) {
            Thread.currentThread().interrupt();
            call.cancel();
            return cancelled();
        } catch (IOException exception) {
            return Thread.currentThread().isInterrupted() ? cancelled()
                    : AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Unable to fetch animation catalog");
        }
    }

    private String readBounded(ResponseBody body) throws IOException, InterruptedException {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        try (InputStream input = body.byteStream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            long total = 0;
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException();
                }
                total += count;
                if (total > maxBytes) {
                    throw new TooLargeIOException();
                }
                output.write(buffer, 0, count);
            }
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    private static AnimationResult<String> cancelled() {
        return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                "Animation catalog refresh was cancelled");
    }

    private static final class TooLargeIOException extends IOException {
    }
}
