#!/bin/sh
# Builds out/Dim.apk with aapt (v1), dx (dalvik-exchange), zipalign and apksigner.
# ANDROID_JAR must point to an API 34 android.jar (Android SDK: platforms/android-34/android.jar).
set -eu
cd "$(dirname "$0")"
AJAR=${ANDROID_JAR:-$HOME/Android/Sdk/platforms/android-34/android.jar}
VERSION_CODE=2
VERSION_NAME=1.1
[ -f "$AJAR" ] || { echo "android.jar not found: $AJAR (set ANDROID_JAR)" >&2; exit 1; }
rm -rf out && mkdir -p out/gen out/classes

aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -I "$AJAR" \
    --min-sdk-version 29 --target-sdk-version 34 \
    --version-code $VERSION_CODE --version-name $VERSION_NAME \
    -0 arsc -F out/unsigned.apk

javac -nowarn -proc:none -source 8 -target 8 -bootclasspath "$AJAR" -d out/classes \
    $(find src out/gen -name '*.java') 2>&1 | grep -v -e 'warning: \[options\]' -e '^[0-9]* warning' || true
test -f out/classes/dev/dimtile/CaffeineTile.class

dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/classes
(cd out && aapt add -0 arsc unsigned.apk classes.dex >/dev/null)

zipalign -p -f 4 out/unsigned.apk out/aligned.apk

[ -f dim.keystore ] || keytool -genkeypair -keystore dim.keystore -storepass dimtile -keypass dimtile \
    -alias dim -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Dim Tile" >/dev/null 2>&1
apksigner sign --ks dim.keystore --ks-pass pass:dimtile --ks-key-alias dim \
    --out out/Dim.apk out/aligned.apk
echo built: out/Dim.apk
