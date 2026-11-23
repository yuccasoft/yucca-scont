package com.yuccasoft.yuccascont.animation;

import android.content.Context;

import java.net.URI;
import java.util.Objects;

import okhttp3.OkHttpClient;

public final class AndroidAnimationRepositoryFactory {
    private AndroidAnimationRepositoryFactory() {
    }

    public static AnimationAssetRepository create(Context context) {
        return create(context, new OkHttpClient());
    }

    public static AnimationAssetRepository create(Context context, OkHttpClient client) {
        Context applicationContext = Objects.requireNonNull(context, "context")
                .getApplicationContext();
        Objects.requireNonNull(client, "client");
        AnimationAssetConfiguration configuration =
                new AnimationAssetConfiguration(applicationContext);
        AnimationResult<URI> configuredUrl = configuration.getCatalogUrl();
        URI catalogUrl = configuredUrl.isSuccess() ? configuredUrl.getValue() : null;
        AnimationLocalStorage storage = AnimationLocalStorage.forAndroid(applicationContext);
        AnimationDownloadSource downloadSource = new OkHttpAnimationDownloadSource(client);
        return new DefaultAnimationAssetRepository(storage,
                new AndroidAnimationBundledSource(applicationContext),
                AnimationBundledCatalog.create(),
                new OkHttpAnimationCatalogSource(client, catalogUrl),
                new AnimationDownloader(storage, downloadSource));
    }
}
