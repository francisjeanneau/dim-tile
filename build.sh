#!/bin/sh
# Builds Dim.apk with Ubuntu's aapt / dx / zipalign / apksigner and the API 23 android.jar.
# API 24+ classes (TileService, Tile) come from compile-only stubs that are not dexed.
set -eu
cd "$(dirname "$0")"
AJAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out && mkdir -p out/stubs out/classes

javac -nowarn -source 8 -target 8 -bootclasspath "$AJAR" -d out/stubs \
    $(find stubs -name '*.java') 2>&1 | grep -v -e 'warning: \[options\]' -e '^[0-9]* warning' || true
javac -nowarn -source 8 -target 8 -bootclasspath "$AJAR" -classpath out/stubs -d out/classes \
    $(find src -name '*.java') 2>&1 | grep -v -e 'warning: \[options\]' -e '^[0-9]* warning' || true
test -f out/classes/dev/dimtile/DimTile.class

dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/classes

aapt package -f -M AndroidManifest.xml -S res -I "$AJAR" \
    --min-sdk-version 29 --target-sdk-version 34 \
    --version-code 1 --version-name 1.0 \
    -0 arsc -F out/unsigned.apk
(cd out && aapt add -0 arsc unsigned.apk classes.dex >/dev/null)

zipalign -p -f 4 out/unsigned.apk out/aligned.apk

[ -f dim.keystore ] || keytool -genkeypair -keystore dim.keystore -storepass dimtile -keypass dimtile \
    -alias dim -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Dim Tile" >/dev/null 2>&1
apksigner sign --ks dim.keystore --ks-pass pass:dimtile --ks-key-alias dim \
    --out out/Dim.apk out/aligned.apk
echo built: out/Dim.apk
