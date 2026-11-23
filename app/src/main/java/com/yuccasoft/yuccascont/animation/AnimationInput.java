package com.yuccasoft.yuccascont.animation;

import java.io.IOException;
import java.io.InputStream;

public interface AnimationInput {
    InputStream open() throws IOException;
}
