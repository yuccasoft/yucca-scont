#!/usr/bin/env bash

set -e

PROJECT_DIR="$(pwd)"
PACKAGE_PATH="com/yuccasoft/yuccascont"

echo "Initializing Yucca Scont Android project..."

# Java source directories
mkdir -p "app/src/main/java/${PACKAGE_PATH}/core"
mkdir -p "app/src/main/java/${PACKAGE_PATH}/data"
mkdir -p "app/src/main/java/${PACKAGE_PATH}/domain"
mkdir -p "app/src/main/java/${PACKAGE_PATH}/ui"

# Android resources
mkdir -p app/src/main/res/layout
mkdir -p app/src/main/res/drawable

for density in mdpi hdpi xhdpi xxhdpi xxxhdpi; do
    mkdir -p "app/src/main/res/mipmap-${density}"
done

mkdir -p app/src/main/res/values

# settings.gradle
cat > settings.gradle <<'EOF'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = 'yucca-scont'

include ':app'
EOF

# Root build.gradle
cat > build.gradle <<'EOF'
plugins {
    id 'com.android.application' version '9.5.0' apply false
}
EOF

# App build.gradle
cat > app/build.gradle <<'EOF'
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.yuccasoft.yuccascont'
    compileSdk 36

    defaultConfig {
        applicationId 'com.yuccasoft.yuccascont'

        minSdk 23
        targetSdk 35

        versionCode 1
        versionName '1.0'
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
EOF

# gradle.properties
cat > gradle.properties <<'EOF'
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true

android.useAndroidX=true
EOF

# AndroidManifest.xml
cat > app/src/main/AndroidManifest.xml <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/AppTheme">

        <activity
            android:name=".MainActivity"
            android:exported="true">

            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>

        </activity>

    </application>

</manifest>
EOF

# MainActivity.java
cat > "app/src/main/java/${PACKAGE_PATH}/MainActivity.java" <<'EOF'
package com.yuccasoft.yuccascont;

import android.app.Activity;
import android.os.Bundle;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
    }
}
EOF

# activity_main.xml
cat > app/src/main/res/layout/activity_main.xml <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:padding="24dp">

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="@string/app_name"
        android:textSize="28sp"
        android:textStyle="bold" />

    <TextView
        android:id="@+id/tv_description"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginTop="16dp"
        android:text="@string/welcome_message"
        android:textSize="16sp" />

</LinearLayout>
EOF

# colors.xml
cat > app/src/main/res/values/colors.xml <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="primary">#1565C0</color>
    <color name="primary_dark">#0D47A1</color>
    <color name="accent">#FF9800</color>
    <color name="white">#FFFFFF</color>
    <color name="black">#000000</color>
</resources>
EOF

# strings.xml
cat > app/src/main/res/values/strings.xml <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Yucca Scont</string>
    <string name="welcome_message">Welcome to Yucca Scont</string>
</resources>
EOF

# themes.xml
cat > app/src/main/res/values/themes.xml <<'EOF'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="AppTheme" parent="@android:style/Theme.Material.Light.NoActionBar">
        <item name="android:fontFamily">sans</item>
        <item name="android:colorAccent">@color/accent</item>
        <item name="android:statusBarColor">@color/primary_dark</item>
        <item name="android:navigationBarColor">@color/black</item>
    </style>
</resources>
EOF

# .gitignore
cat > .gitignore <<'EOF'
.gradle/
build/
app/build/

local.properties
*.iml
.idea/
.vscode/

.DS_Store
Thumbs.db
EOF

echo "Project files created."

# Generate Gradle Wrapper
gradle wrapper \
    --gradle-version 9.9.1 \
    --distribution-type bin

echo "Gradle Wrapper generated."

echo
echo "Yucca Scont project initialized successfully!"
echo "Project: ${PROJECT_DIR}"
