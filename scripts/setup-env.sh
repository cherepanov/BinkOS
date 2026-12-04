#!/usr/bin/env bash
# Install a user-local JDK 17 + Android SDK, write local.properties and scripts/.env.local.
# No root required. Idempotent.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck disable=SC1091
source "$SCRIPT_DIR/lib.sh"

ROOT="$(repo_root)"
TOOLS_ROOT="${BINKOS_TOOLS_ROOT:-$HOME/.local/share/binkos}"
JDK_DIR="$TOOLS_ROOT/jdk-17"
SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
CMDLINE_DIR="$SDK_DIR/cmdline-tools/latest"
ENV_FILE="$SCRIPT_DIR/.env.local"

mkdir -p "$TOOLS_ROOT" "$SDK_DIR"

need_cmd() {
  command -v "$1" >/dev/null 2>&1 || die "missing required command: $1"
}

need_cmd curl
need_cmd unzip
need_cmd tar

install_jdk17() {
  if [[ -x "$JDK_DIR/bin/java" ]]; then
    local line major=""
    line="$("$JDK_DIR/bin/java" -version 2>&1 | head -n1)"
    if [[ "$line" =~ \"([0-9]+) ]]; then
      major="${BASH_REMATCH[1]}"
    fi
    if [[ "$major" == "17" ]]; then
      echo "JDK 17 already at $JDK_DIR"
      return
    fi
  fi

  echo "Downloading Temurin JDK 17…"
  local archive tmp extracted
  archive="$TOOLS_ROOT/jdk-17.tgz"
  tmp="$TOOLS_ROOT/jdk-extract"
  rm -rf "$tmp"
  mkdir -p "$tmp"
  # Prefer GitHub release asset (Adoptium API is often blocked); override with JDK17_URL.
  curl -fL --retry 3 --retry-delay 2 \
    "${JDK17_URL:-https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.14%2B7/OpenJDK17U-jdk_x64_linux_hotspot_17.0.14_7.tar.gz}" \
    -o "$archive"
  tar -xzf "$archive" -C "$tmp"
  extracted="$(find "$tmp" -maxdepth 1 -type d -name 'jdk-17*' | head -n1)"
  [[ -n "$extracted" ]] || die "JDK archive did not contain jdk-17*"
  rm -rf "$JDK_DIR"
  mv "$extracted" "$JDK_DIR"
  rm -rf "$tmp" "$archive"
  echo "Installed JDK 17 → $JDK_DIR"
}

install_cmdline_tools() {
  if [[ -x "$CMDLINE_DIR/bin/sdkmanager" ]]; then
    echo "cmdline-tools already at $CMDLINE_DIR"
    return
  fi

  echo "Downloading Android cmdline-tools…"
  local zip tmp
  zip="$TOOLS_ROOT/cmdline-tools.zip"
  tmp="$TOOLS_ROOT/cmdline-extract"
  rm -rf "$tmp"
  mkdir -p "$tmp" "$SDK_DIR/cmdline-tools"
  # Pinned known-good package; override with CMDLINE_TOOLS_URL if Google moves it.
  # Default to Tencent mirror (dl.google.com is often throttled); override with CMDLINE_TOOLS_URL.
  curl -fL --retry 3 --retry-delay 2 \
    "${CMDLINE_TOOLS_URL:-https://mirrors.cloud.tencent.com/AndroidSDK/commandlinetools-linux-13114758_latest.zip}" \
    -o "$zip"
  unzip -q "$zip" -d "$tmp"
  rm -rf "$CMDLINE_DIR"
  mkdir -p "$CMDLINE_DIR"
  # Zip contains a top-level cmdline-tools/ directory.
  mv "$tmp"/cmdline-tools/* "$CMDLINE_DIR/"
  rm -rf "$tmp" "$zip"
  echo "Installed cmdline-tools → $CMDLINE_DIR"
}

accept_licenses() {
  mkdir -p "$SDK_DIR/licenses"
  # Stable license hashes used by Android SDK tooling.
  printf '24333f8a63b6825ea9c5514f83c2829b004d1fee\n' >"$SDK_DIR/licenses/android-sdk-license"
  printf '84831b9409646f7ac5e1aac8745b4b8e7c61e2\n' >"$SDK_DIR/licenses/android-sdk-preview-license"
  printf 'd56f5187479451eabf01fb78a8dc9b8bb0d1f2\n' >"$SDK_DIR/licenses/android-googletv-license" || true
  echo "Wrote SDK license acceptances"
}

# Download a package zip from the Android SDK mirror and unpack into $SDK_DIR.
# sdkmanager hits dl.google.com and is often unusable; mirror is the default path.
install_sdk_zip() {
  local name="$1" url="$2" dest_hint="$3"
  if [[ -e "$SDK_DIR/$dest_hint" ]]; then
    echo "Already present: $dest_hint"
    return
  fi
  local zip tmp
  zip="$TOOLS_ROOT/${name}.zip"
  tmp="$TOOLS_ROOT/${name}-extract"
  echo "Downloading $name…"
  curl -fL --retry 3 --retry-delay 2 "$url" -o "$zip"
  rm -rf "$tmp"
  mkdir -p "$tmp"
  unzip -q "$zip" -d "$tmp"
  # Zips usually expand to platform-tools/, platforms/android-XX/, or android-*/ build-tools layout.
  if [[ -d "$tmp/platform-tools" ]]; then
    rm -rf "$SDK_DIR/platform-tools"
    mv "$tmp/platform-tools" "$SDK_DIR/platform-tools"
  elif [[ -d "$tmp/android-36" ]]; then
    mkdir -p "$SDK_DIR/platforms"
    rm -rf "$SDK_DIR/platforms/android-36"
    mv "$tmp/android-36" "$SDK_DIR/platforms/android-36"
  elif compgen -G "$tmp/android-*" >/dev/null; then
    # build-tools_r35_linux.zip → android-15 / similar; normalize to build-tools/35.0.0
    local extracted
    extracted="$(find "$tmp" -mindepth 1 -maxdepth 1 -type d | head -n1)"
    mkdir -p "$SDK_DIR/build-tools"
    rm -rf "$SDK_DIR/build-tools/35.0.0"
    mv "$extracted" "$SDK_DIR/build-tools/35.0.0"
  else
    die "unexpected layout in $name zip: $(ls -la "$tmp")"
  fi
  rm -rf "$tmp" "$zip"
  echo "Installed $name → $SDK_DIR/$dest_hint"
}

install_sdk_packages() {
  export JAVA_HOME="$JDK_DIR"
  export PATH="$JAVA_HOME/bin:$PATH"
  export ANDROID_HOME="$SDK_DIR"
  export ANDROID_SDK_ROOT="$SDK_DIR"

  local mirror="${ANDROID_SDK_MIRROR:-https://mirrors.cloud.tencent.com/AndroidSDK}"
  accept_licenses
  install_sdk_zip platform-tools \
    "${mirror}/platform-tools_r36.0.0-linux.zip" \
    "platform-tools/adb"
  install_sdk_zip platform-36 \
    "${mirror}/platform-36_r02.zip" \
    "platforms/android-36/android.jar"
  install_sdk_zip build-tools-35 \
    "${mirror}/build-tools_r35_linux.zip" \
    "build-tools/35.0.0/aapt"
}

write_local_properties() {
  local props="$ROOT/local.properties"
  printf 'sdk.dir=%s\n' "$SDK_DIR" >"$props"
  echo "Wrote $props"
}

write_env_local() {
  cat >"$ENV_FILE" <<EOF
# Generated by scripts/setup-env.sh — do not commit.
export JAVA_HOME="$JDK_DIR"
export ANDROID_HOME="$SDK_DIR"
export ANDROID_SDK_ROOT="$SDK_DIR"
export PATH="\$JAVA_HOME/bin:\$ANDROID_HOME/platform-tools:\$ANDROID_HOME/cmdline-tools/latest/bin:\$PATH"
EOF
  echo "Wrote $ENV_FILE"
}

install_jdk17
install_cmdline_tools
install_sdk_packages
write_local_properties
write_env_local

echo
echo "Setup complete."
echo "  JAVA_HOME=$JDK_DIR"
echo "  ANDROID_HOME=$SDK_DIR"
echo "Next: scripts/build.sh && scripts/push-device.sh   # release/prod by default"
