# Agent notes — BinkOS

## After each change: build and push

When you finish an app code/resource change the user can try on device, immediately:

```bash
source scripts/.env.local && ./scripts/build.sh && ./scripts/push-device.sh
```

- Default is **release** (`app.binkos`). Use `debug` only if the user asks.
- If `KEYSTORE_*` is missing from `scripts/.env.local`, restore the local release keystore exports before building (unsigned APKs fail install).
- Done when `adb install` reports Success (or you report the install error).
