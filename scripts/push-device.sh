#!/usr/bin/env bash
# Install the latest built APK on a connected device.
# Usage: scripts/push-device.sh [release|debug] [--set-home] [--serial SERIAL]
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib.sh"

VARIANT="release"
SET_HOME=0

while [[ $# -gt 0 ]]; do
  case "$1" in
    debug|release)
      VARIANT="$1"
      shift
      ;;
    --set-home)
      SET_HOME=1
      shift
      ;;
    --serial)
      [[ $# -ge 2 ]] || die "--serial needs a value"
      export SERIAL="$2"
      shift 2
      ;;
    --serial=*)
      export SERIAL="${1#*=}"
      shift
      ;;
    -h|--help)
      cat <<EOF
Usage: $0 [release|debug] [--set-home] [--serial SERIAL]

Installs the newest APK for the variant (default: release).
Environment: SERIAL / ANDROID_SERIAL / ADB
EOF
      exit 0
      ;;
    *)
      die "unknown arg: $1"
      ;;
  esac
done

load_env

APK="$(apk_path_for "$VARIANT")"
PKG="$(package_for "$VARIANT")"
ADB_BIN="$(find_adb)"
SERIAL_RESOLVED="$(find_device_serial)"
COMPONENT="com.github.gezimos.inkos.MainActivity"

echo "Installing $VARIANT → $SERIAL_RESOLVED"
echo "  apk=$APK"
echo "  package=$PKG"

"$ADB_BIN" -s "$SERIAL_RESOLVED" install -r "$APK"

if [[ "$SET_HOME" -eq 1 ]]; then
  echo "Setting default HOME → $PKG/$COMPONENT"
  "$ADB_BIN" -s "$SERIAL_RESOLVED" shell cmd package set-home-activity "$PKG/$COMPONENT" || true
  "$ADB_BIN" -s "$SERIAL_RESOLVED" shell cmd role add-role-holder android.app.role.HOME "$PKG" >/dev/null 2>&1 || true
  "$ADB_BIN" -s "$SERIAL_RESOLVED" shell cmd package set-home-activity "$PKG/$COMPONENT" || true
fi

echo
echo "Installed:"
"$ADB_BIN" -s "$SERIAL_RESOLVED" shell dumpsys package "$PKG" | awk '
  /versionName=/ {vn=$0}
  /versionCode=/ {vc=$0}
  /lastUpdateTime=/ {lu=$0}
  END {
    if (vn) print vn
    if (vc) print vc
    if (lu) print lu
  }'
echo "package=$PKG serial=$SERIAL_RESOLVED"
