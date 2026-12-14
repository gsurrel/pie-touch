#!/usr/bin/env bash
# Gradle-free build, in the spirit of F-Droid's command-line builds.
# Needs (Debian/Ubuntu): aapt apksigner zipalign dalvik-exchange
#                        proguard-cli openjdk-17+ (javac, keytool), plus:
#   KOTLINC   path to kotlinc (2.0.x)
#   ANDROID_JAR  an android.jar with resources (API 28+, used for compiling and resource linking)
set -euo pipefail
: "${KOTLINC:?set KOTLINC}"; : "${ANDROID_JAR:?set ANDROID_JAR}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; SRC="$ROOT/app/src/main"; B="$ROOT/build-manual"
STDLIB="$(dirname "$KOTLINC")/../lib/kotlin-stdlib.jar"
rm -rf "$B" && mkdir -p "$B"/{gen,out}
sed 's#<manifest xmlns:android="http://schemas.android.com/apk/res/android">#<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.surrel.pie">#' \
  "$SRC/AndroidManifest.xml" > "$B/AndroidManifest.xml"
aapt package -f -M "$B/AndroidManifest.xml" -S "$SRC/res" -I "$ANDROID_JAR" -J "$B/gen" -F "$B/base.apk" \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 1 --version-name 0.1.0
"$KOTLINC" -jvm-target 1.8 -Xlambdas=class -Xsam-conversions=class -Xstring-concat=inline \
  -cp "$ANDROID_JAR" -d "$B/out" "$SRC"/java/org/surrel/pie/*.kt "$B/gen/R.java"
javac -source 8 -target 8 -cp "$ANDROID_JAR:$B/out" -d "$B/out" "$B/gen/R.java"
(cd "$B/out" && jar cf ../app.jar .)
python3 - "$STDLIB" "$B/stdlib.jar" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1]) as zi, zipfile.ZipFile(sys.argv[2], 'w', zipfile.ZIP_DEFLATED) as zo:
    for i in zi.infolist():
        if i.filename.startswith('META-INF/versions') or i.filename.endswith('module-info.class'): continue
        zo.writestr(i, zi.read(i.filename))
PY
cat > "$B/pg.pro" <<PRO
-injars $B/app.jar
-injars $B/stdlib.jar
-outjars $B/shrunk.jar
-libraryjars $ANDROID_JAR
-dontobfuscate
-dontoptimize
-dontwarn **
-ignorewarnings
-keep class org.surrel.pie.PieService { *; }
-keep class org.surrel.pie.MainActivity { *; }
PRO
proguard @"$B/pg.pro" >/dev/null
dalvik-exchange --dex --min-sdk-version=26 --output="$B/classes.dex" "$B/shrunk.jar"
cp "$B/base.apk" "$B/unsigned.apk"; (cd "$B" && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 "$B/unsigned.apk" "$B/aligned.apk"
KS="${PIE_KEYSTORE:-$ROOT/debug.keystore}"   # kept across builds so updates install over each other
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
  -alias androiddebugkey -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 -validity 10000
apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --min-sdk-version 26 --out "$B/org.surrel.pie-debug.apk" "$B/aligned.apk"
echo "Built $B/org.surrel.pie-debug.apk"
