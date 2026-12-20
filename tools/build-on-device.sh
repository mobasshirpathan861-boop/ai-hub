#!/data/data/com.termux/files/usr/bin/bash
# Run from the project root in Termux after installing/configuring JDK 17 and Android SDK.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java/JDK not found. Install JDK 17 in Termux first."
  exit 2
fi
if ! command -v javac >/dev/null 2>&1; then
  echo "ERROR: javac missing. A full JDK 17 is required."
  exit 2
fi
if [ -z "${ANDROID_HOME:-}" ] && [ -z "${ANDROID_SDK_ROOT:-}" ]; then
  echo "ERROR: ANDROID_HOME or ANDROID_SDK_ROOT is not set."
  echo "Install Android SDK command-line tools and platform/build-tools 35."
  exit 2
fi
export ANDROID_HOME="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"

if [ ! -x ./gradlew ]; then
  echo "ERROR: Gradle launcher missing or not executable."
  exit 2
fi
chmod +x ./gradlew
./gradlew --no-daemon assembleDebug
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$APK" ]; then
  echo "SUCCESS: APK created at: $APK"
else
  echo "Build ended but APK was not found."
  exit 1
fi
