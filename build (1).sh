#!/bin/bash
set -e
mkdir -p proj/app/src/main/java/com/glassfy/funk proj/app/src/main/assets out
cp Glassfy.html proj/app/src/main/assets/
cp MainActivity.java MusicService.java proj/app/src/main/java/com/glassfy/funk/
cp AndroidManifest.xml proj/app/src/main/
mkdir -p proj/app/src/main/res/mipmap-xxxhdpi
cp icon.png proj/app/src/main/res/mipmap-xxxhdpi/ic_launcher.png
cd proj
cat > settings.gradle <<'X'
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "Funk"
include ':app'
X
cat > build.gradle <<'X'
plugins { id 'com.android.application' version '8.5.2' apply false }
X
printf 'android.useAndroidX=true\norg.gradle.jvmargs=-Xmx2g\n' > gradle.properties
cat > app/build.gradle <<'X'
plugins { id 'com.android.application' }
android {
    namespace 'com.glassfy.funk'
    compileSdk 34
    defaultConfig { applicationId 'com.glassfy.funk'; minSdk 26; targetSdk 34; versionCode 2; versionName '1.2' }
    buildTypes { release { minifyEnabled false } }
    compileOptions { sourceCompatibility JavaVersion.VERSION_17; targetCompatibility JavaVersion.VERSION_17 }
}
dependencies { implementation 'androidx.webkit:webkit:1.11.0' }
X
gradle assembleDebug --no-daemon
cp app/build/outputs/apk/debug/app-debug.apk ../out/app-debug.apk
