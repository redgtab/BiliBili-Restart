#!/bin/bash
set -e
SDK=/opt/android-sdk
BT=$SDK/build-tools/36.0.0
PLATFORM=$SDK/platforms/android-34/android.jar
cd "$(dirname "$0")"
OUT=build
rm -rf $OUT
mkdir -p $OUT/gen $OUT/classes $OUT/dex

$BT/aapt2 compile --dir app/src/main/res -o $OUT/res.zip
$BT/aapt2 link -o $OUT/base.apk -I $PLATFORM \
  --manifest app/src/main/AndroidManifest.xml \
  -R $OUT/res.zip --java $OUT/gen \
  --min-sdk-version 27 --target-sdk-version 34 \
  --version-code 1 --version-name 1.0.0 --auto-add-overlay

find app/src/main/java $OUT/gen -name "*.java" > $OUT/sources.txt
javac -source 8 -target 8 -encoding UTF-8 -nowarn -bootclasspath $PLATFORM \
  -d $OUT/classes @$OUT/sources.txt

$BT/d8 --min-api 27 --lib $PLATFORM --output $OUT/dex $(find $OUT/classes -name "*.class")

cp $OUT/base.apk $OUT/unsigned.apk
cd $OUT && zip -q -j unsigned.apk dex/classes.dex && cd ..

if [ ! -f debug.keystore ]; then
  keytool -genkeypair -v -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

$BT/zipalign -f 4 $OUT/unsigned.apk $OUT/aligned.apk
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias androiddebugkey --out BiliRebuild-1.0.0.apk $OUT/aligned.apk
$BT/apksigner verify --print-certs BiliRebuild-1.0.0.apk | head -3
ls -lh BiliRebuild-1.0.0.apk
