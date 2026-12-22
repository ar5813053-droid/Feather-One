# FeatherOne

**FeatherTech** — Phase 1 offline Android multitool

A premium, lightweight, Flipper-inspired Android multitool with a retro hardware-inspired interface.

- **Package:** `com.feathertech.featherone`
- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Architecture:** Modular, offline-first
- **Min SDK:** 26 · **Target SDK:** 34

## Features (Phase 1)

- Device / Battery / Storage / RAM / CPU / Display information
- Sensor list
- Network, Wi-Fi, Bluetooth status
- Local notes (offline)
- Retro terminal with built-in commands (no shell execution)
- Light / Dark / System theme
- Settings persistence (DataStore)

## Build APK (GitHub Actions)

1. Go to the **Actions** tab on this repository.
2. Select **Build FeatherOne APK**.
3. Click **Run workflow**.
4. When finished, download the artifact **FeatherOne-Debug-APK**.
5. Install the APK on your Android phone (enable "Install unknown apps" for the browser/file manager).

Local build (if you have a PC):

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Design

Retro LCD-style UI inspired by the FeatherCore HTML prototype:

- Background `#E8E8E0` · LCD `#D4D8C4` · Accent `#FF8A00`
- Monospace typography, sharp borders, no Material 3 dashboard look

## License

MIT — see [LICENSE](LICENSE)
