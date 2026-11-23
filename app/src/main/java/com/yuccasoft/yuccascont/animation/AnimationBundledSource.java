package com.yuccasoft.yuccascont.animation;

import java.io.InputStream;

public interface AnimationBundledSource {
    AnimationResult<InputStream> open(String assetPath);

    AnimationResult<String> readAllText(String assetPath);
}
