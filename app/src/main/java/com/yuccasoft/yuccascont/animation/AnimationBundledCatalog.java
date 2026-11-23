package com.yuccasoft.yuccascont.animation;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

public final class AnimationBundledCatalog {
    private static final Map<String, String> METADATA = Collections.singletonMap(
            AnimationLocalStorage.CATEGORY_KEY, "characters");

    private AnimationBundledCatalog() {
    }

    public static AnimationCatalog create() {
        return new AnimationCatalog(AnimationCatalog.SCHEMA_VERSION, Arrays.asList(
                AnimationAsset.bundled(
                    "yucca.character.waving", 
                    1,
                    AnimationFormat.LOTTIE_JSON,
                    "animations/characters/yucca/waving.json", 
                    METADATA, 
                    null, 
                    0
                ),
                AnimationAsset.bundled(
                    "yucca.character.talking", 
                    1,
                    AnimationFormat.LOTTIE_JSON,
                    "animations/characters/yucca/talking.json", 
                    METADATA, 
                    null, 
                    0
                ),
                AnimationAsset.bundled(
                    "yucca.character.yay", 
                    1,
                    AnimationFormat.LOTTIE_JSON,
                    "animations/characters/yucca/yay.json", 
                    METADATA, 
                    null, 
                    0
                )
        ));
    }
}
