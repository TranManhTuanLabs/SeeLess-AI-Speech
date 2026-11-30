#!/usr/bin/env bash
# SeeLess AI Speech — environment check (read-only; does not install packages)
set -euo pipefail

echo "=== SeeLess AI Speech — build environment check ==="
echo

ok=0
warn=0
fail=0

check() {
  local name="$1"
  shift
  if "$@"; then
    echo "[OK]   $name"
    ok=$((ok+1))
  else
    echo "[FAIL] $name"
    fail=$((fail+1))
  fi
}

warn_check() {
  local name="$1"
  shift
  if "$@"; then
    echo "[OK]   $name"
    ok=$((ok+1))
  else
    echo "[WARN] $name"
    warn=$((warn+1))
  fi
}

echo "-- Java / JDK --"
if command -v java >/dev/null 2>&1; then
  java -version 2>&1 | head -3
  ver=$(java -version 2>&1 | head -1)
  echo "$ver" | grep -Eq 'version "(17|21)\.' && echo "[OK]   JDK 17 or 21 detected" || echo "[WARN] Prefer JDK 17 (Temurin) or 21"
else
  echo "[FAIL] java not found on PATH"
  fail=$((fail+1))
fi
echo

echo "-- Gradle Wrapper --"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID="$ROOT/android"
if [[ -x "$ANDROID/gradlew" ]]; then
  echo "[OK]   gradlew present and executable"
  (cd "$ANDROID" && ./gradlew --version 2>/dev/null | head -8) || echo "[WARN] gradlew --version failed (network may be needed once)"
else
  echo "[FAIL] android/gradlew missing — restore SOURCE checkpoint that includes wrapper"
  fail=$((fail+1))
fi
[[ -f "$ANDROID/gradlew.bat" ]] && echo "[OK]   gradlew.bat present" || echo "[WARN] gradlew.bat missing"
[[ -f "$ANDROID/gradle/wrapper/gradle-wrapper.jar" ]] && echo "[OK]   gradle-wrapper.jar present" || echo "[FAIL] gradle-wrapper.jar missing"
[[ -f "$ANDROID/gradle/wrapper/gradle-wrapper.properties" ]] && echo "[OK]   gradle-wrapper.properties present" || echo "[FAIL] properties missing"
grep -q "gradle-8.9" "$ANDROID/gradle/wrapper/gradle-wrapper.properties" 2>/dev/null && echo "[OK]   Wrapper targets Gradle 8.9" || echo "[WARN] Unexpected Gradle distribution"
echo

echo "-- Android SDK --"
if [[ -n "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]]; then
  SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
  echo "[OK]   ANDROID_HOME/SDK_ROOT=$SDK"
  [[ -d "$SDK/platforms/android-35" ]] && echo "[OK]   platforms;android-35" || echo "[WARN] platforms;android-35 not found"
  ls -d "$SDK/build-tools"/3* >/dev/null 2>&1 && echo "[OK]   build-tools present" || echo "[WARN] build-tools missing"
else
  echo "[WARN] ANDROID_HOME / ANDROID_SDK_ROOT not set (Android Studio usually injects this)"
  warn=$((warn+1))
fi
echo

echo "-- adb --"
if command -v adb >/dev/null 2>&1; then
  echo "[OK]   adb: $(command -v adb)"
else
  echo "[WARN] adb not on PATH (needed for device install, not for assembleDebug)"
  warn=$((warn+1))
fi
echo

echo "-- Architecture --"
uname -m
uname -s
echo

echo "-- Summary --"
echo "OK=$ok WARN=$warn FAIL=$fail"
if [[ "$fail" -gt 0 ]]; then
  echo "Environment incomplete for build. See BUILD.md"
  exit 1
fi
echo "Ready to try: cd android && ./gradlew :app:assembleDebug"
exit 0
