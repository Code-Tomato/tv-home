#!/usr/bin/env bash
# Build the TV home screen APK without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Usage: ./build.sh            build out/tvhome.apk
#        ./build.sh install    build, then install on the TV over ADB (ADB Debugging must be on)
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME="${JAVA_HOME:-$HOME/.local/share/jdk17}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-$HOME/.local/share/android-sdk}"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-30/android.jar"
ADB="$HOME/.local/share/android-platform-tools/platform-tools/adb"
TV="${TV:-192.168.0.104:5555}"
KS="keystore/release.jks"

rm -rf out && mkdir -p out/res out/gen out/classes out/dex

"$BT/aapt2" compile --dir res -o out/res/
"$BT/aapt2" link -o out/unsigned.apk -I "$JAR" --manifest AndroidManifest.xml \
    --java out/gen out/res/*.flat
"$JAVA_HOME/bin/javac" -nowarn -source 11 -target 11 -classpath "$JAR" -d out/classes \
    $(find src out/gen -name '*.java')
"$BT/d8" --min-api 28 --lib "$JAR" --output out/dex $(find out/classes -name '*.class')
(cd out/dex && zip -qj ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk

# The signing key must stay the same, or the TV refuses to install updates over the old version.
if [ ! -f "$KS" ]; then
    mkdir -p keystore
    "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KS" -alias tvhome -keyalg RSA -keysize 2048 \
        -validity 36500 -storepass tvhome -keypass tvhome -dname "CN=TV Home" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:tvhome --out out/tvhome.apk out/aligned.apk
echo "built out/tvhome.apk"

if [ "${1:-}" = install ]; then
    "$ADB" connect "$TV" >/dev/null
    "$ADB" -s "$TV" install -r out/tvhome.apk
fi
