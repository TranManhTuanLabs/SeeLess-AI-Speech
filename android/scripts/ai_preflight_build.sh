#!/usr/bin/env bash
# SeeLess AI Speech — PREBUILD validation (no APK packaging)
# Usage (from android/): bash scripts/ai_preflight_build.sh
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -z "${ANDROID_HOME:-}" ] && [ -f local.properties ]; then
  export ANDROID_HOME="$(grep '^sdk.dir=' local.properties | cut -d= -f2-)"
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
fi

GRADLE=(bash ./gradlew --no-daemon)

echo "=== SeeLess PREBUILD ==="
echo "ANDROID_HOME=${ANDROID_HOME:-unset}"
echo "=== 1/3 Overlay Kotlin compile ==="
"${GRADLE[@]}" :overlay:compileDebugKotlin

echo "=== 2/3 Unit tests (core + overlay) ==="
"${GRADLE[@]}" :core:testDebugUnitTest :overlay:testDebugUnitTest

echo "=== 3/3 App Kotlin compile ==="
"${GRADLE[@]}" :app:compileDebugKotlin

echo "=== PREBUILD PASS ==="
