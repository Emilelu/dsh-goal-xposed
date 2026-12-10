#!/bin/sh
# 不依赖 Gradle：aapt2 -> javac -> d8 -> zipalign -> apksigner
#   SDK=<android sdk> JAVA_HOME=<jdk> API_JAR=<xposed api-82.jar> ./build.sh
set -e
SDK=${SDK:?set SDK}
JAVA_HOME=${JAVA_HOME:?set JAVA_HOME}
API_JAR=${API_JAR:?set API_JAR}
BT=$SDK/build-tools/34.0.0
PLATFORM=$SDK/platforms/android-34/android.jar
HERE=$(cd "$(dirname "$0")" && pwd)
OUT=$HERE/build
SRC=$HERE/app/src/main

rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex"

"$BT/aapt2" link -I "$PLATFORM" --manifest "$SRC/AndroidManifest.xml" -A "$SRC/assets" -o "$OUT/base.apk"

find "$SRC/java" -name '*.java' > "$OUT/sources.txt"
"$JAVA_HOME/bin/javac" --release 11 -classpath "$PLATFORM:$API_JAR" -d "$OUT/classes" @"$OUT/sources.txt"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --min-api 26 --lib "$PLATFORM" --classpath "$API_JAR" --output "$OUT/dex" $(cat "$OUT/classes.txt")

cp "$OUT/base.apk" "$OUT/unsigned.apk"
cp "$OUT/dex/classes.dex" "$OUT/classes.dex"
(cd "$OUT" && zip -q unsigned.apk classes.dex)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

KS=$OUT/release.keystore
[ -f "$KS" ] || "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KS" -storepass android -keypass android \
  -alias dshgoal -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=DshGoal, O=emilelu, C=CN" >/dev/null 2>&1
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --min-sdk-version 26 --out "$OUT/dsh-goal-xposed.apk" "$OUT/aligned.apk" 2>/dev/null || \
"$JAVA_HOME/bin/java" -jar "$BT/lib/apksigner.jar" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --min-sdk-version 26 --out "$OUT/dsh-goal-xposed.apk" "$OUT/aligned.apk"

echo "OK -> $OUT/dsh-goal-xposed.apk"
ls -la "$OUT/dsh-goal-xposed.apk"
