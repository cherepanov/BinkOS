#!/usr/bin/env bash
# Build Bink OS APK. Default: release (prod).
# Usage: scripts/build.sh [release|debug]
# Optional: SEED_TEST_CONTACTS=0 to omit bundled dialer test contacts (BuildConfig.SEED_TEST_CONTACTS).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib.sh"

VARIANT="${1:-release}"
case "$VARIANT" in
  debug|release) ;;
  -h|--help)
    echo "Usage: $0 [release|debug]   # default: release"
    exit 0
    ;;
  *)
    die "unknown variant '$VARIANT' (use release|debug)"
    ;;
esac

load_env
require_java17
[[ -d "${ANDROID_HOME:-}" ]] || die "ANDROID_HOME not set; run scripts/setup-env.sh"

ROOT="$(repo_root)"
cd "$ROOT"

TASK=":app:assembleDebug"
[[ "$VARIANT" == "release" ]] && TASK=":app:assembleRelease"

echo "Building $VARIANT ($TASK)…"
echo "  JAVA_HOME=${JAVA_HOME:-}"
echo "  ANDROID_HOME=$ANDROID_HOME"
./gradlew --console=plain "$TASK"

APK="$(apk_path_for "$VARIANT")"
echo
echo "APK: $APK"
ls -lh "$APK"
