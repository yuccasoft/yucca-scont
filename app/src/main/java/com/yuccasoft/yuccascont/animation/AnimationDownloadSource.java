package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.io.IOException;

public interface AnimationDownloadSource {
    AnimationResult<File> download(AnimationAsset asset, File tempFile) throws IOException;
}
