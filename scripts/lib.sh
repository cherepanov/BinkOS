#!/usr/bin/env bash
# Shared helpers for scripts/{setup-env,build,push-device}.sh
# Source this file; do not execute it directly.
set -euo pipefail

_scripts_dir() {
  cd "$(dirname "${BASH_SOURCE[0]}")" && pwd
}

repo_root() {
  cd "$(_scripts_dir)/.." && pwd
}

die() {
  echo "error: $*" >&2
  exit 1
}

load_env() {
  local env_file
  env_file="$(_scripts_dir)/.env.local"
  if [[ -f "$env_file" ]]; then
    # shellcheck disable=SC1090
    source "$env_file"
  fi
  export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
  if [[ -n "${JAVA_HOME:-}" ]]; then
    export PATH="$JAVA_HOME/bin:$PATH"
  fi
  export PATH="$ANDROID_HOME/platform-tools:$PATH"
}

require_java17() {
  local line major
  command -v java >/dev/null 2>&1 || die "java not found; run scripts/setup-env.sh"
  line="$(java -version 2>&1 | head -n1)"
  if [[ "$line" =~ \"([0-9]+)(\.([0-9]+))? ]]; then
    major="${BASH_REMATCH[1]}"
    if [[ "$major" == "1" ]]; then
      major="${BASH_REMATCH[3]}"
    fi
  else
    die "cannot parse java -version: $line"
  fi
  [[ "$major" == "17" ]] || die "need JDK 17 (found $major); run scripts/setup-env.sh"
}

find_adb() {
  if [[ -n "${ADB:-}" && -x "$ADB" ]]; then
    printf '%s\n' "$ADB"
    return
  fi
  if command -v adb >/dev/null 2>&1; then
    command -v adb
    return
  fi
  if [[ -x "${ANDROID_HOME:-}/platform-tools/adb" ]]; then
    printf '%s\n' "$ANDROID_HOME/platform-tools/adb"
    return
  fi
  die "adb not found; install platform-tools or set ADB=/path/to/adb"
}

# Prints one online device serial. Honors SERIAL / ANDROID_SERIAL.
find_device_serial() {
  local adb wanted
  local -a devices=()
  adb="$(find_adb)"
  wanted="${SERIAL:-${ANDROID_SERIAL:-}}"
  mapfile -t devices < <("$adb" devices | awk 'NR>1 && $2=="device" {print $1}')
  if [[ -n "$wanted" ]]; then
    local d
    for d in "${devices[@]:-}"; do
      [[ "$d" == "$wanted" ]] && { printf '%s\n' "$d"; return; }
    done
    die "device $wanted not online"
  fi
  if [[ ${#devices[@]} -eq 0 ]]; then
    die "no adb device online"
  fi
  if [[ ${#devices[@]} -ne 1 ]]; then
    die "expected exactly one device, found ${#devices[@]} (${devices[*]}); set SERIAL=<serial>"
  fi
  printf '%s\n' "${devices[0]}"
}

apk_path_for() {
  local variant="$1" root apk
  root="$(repo_root)"
  case "$variant" in
    debug)
      apk="$(ls -1t "$root"/app/build/outputs/apk/debug/*.apk 2>/dev/null | head -n1 || true)"
      ;;
    release)
      apk="$(ls -1t "$root"/app/build/outputs/apk/release/*.apk 2>/dev/null | head -n1 || true)"
      ;;
    *)
      die "unknown variant '$variant' (use debug|release)"
      ;;
  esac
  [[ -n "$apk" && -f "$apk" ]] || die "no $variant apk; run scripts/build.sh $variant first"
  printf '%s\n' "$apk"
}

package_for() {
  case "$1" in
    debug) printf 'app.binkos.debug\n' ;;
    release) printf 'app.binkos\n' ;;
    *) die "unknown variant '$1'" ;;
  esac
}
