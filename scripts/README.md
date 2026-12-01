# scripts/ — local Linux build & install

| Script | Purpose |
|---|---|
| `setup-env.sh` | User-local JDK 17 + Android SDK (no root). Writes `local.properties` and `scripts/.env.local`. |
| `build.sh` | `./gradlew :app:assembleRelease` by default (`debug` if asked). |
| `push-device.sh` | `adb install -r` the newest APK (release by default). |

## Quick start

```bash
./scripts/setup-env.sh
./scripts/build.sh          # release / prod
./scripts/push-device.sh     # app.binkos
# debug only when needed:
./scripts/build.sh debug && ./scripts/push-device.sh debug
# optional: make it the default launcher
./scripts/push-device.sh --set-home
```

## Notes

- Default variant is **release** (`app.binkos`). Pass `debug` for `app.binkos.debug`.
- Device: exactly one `adb` device, or set `SERIAL=…` / `--serial …`.
- SDK packages default to the Tencent AndroidSDK mirror (`ANDROID_SDK_MIRROR`, `CMDLINE_TOOLS_URL`, `JDK17_URL` override).
- `scripts/.env.local` is gitignored; re-run `setup-env.sh` on a new machine.
