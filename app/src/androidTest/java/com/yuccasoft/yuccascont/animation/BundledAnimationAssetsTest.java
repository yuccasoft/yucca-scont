package com.yuccasoft.yuccascont.animation;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.airbnb.lottie.LottieComposition;
import com.airbnb.lottie.LottieCompositionFactory;
import com.airbnb.lottie.LottieResult;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

@RunWith(AndroidJUnit4.class)
public class BundledAnimationAssetsTest {
    @Test
    public void bundledCatalogAnimationsArePresentAndParseable() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AnimationAssetRepository repository = AndroidAnimationRepositoryFactory.create(context);
        try {
            assertAssetParses(repository, "yucca.character.waving");
            assertAssetParses(repository, "yucca.character.talking");
        } finally {
            repository.shutdown();
        }
    }

    private static void assertAssetParses(AnimationAssetRepository repository, String id)
            throws Exception {
        AnimationResult<ResolvedAnimationAsset> resolved = repository.preload(id)
                .get(10, TimeUnit.SECONDS);
        assertTrue(resolved.getErrorMessage(), resolved.isSuccess());
        assertNotNull(resolved.getValue());
        try (InputStream input = resolved.getValue().getInput().open()) {
            LottieResult<LottieComposition> parsed =
                    LottieCompositionFactory.fromJsonInputStreamSync(input, id);
            assertTrue(parsed.getException() == null);
            assertNotNull(parsed.getValue());
        }
    }
}
