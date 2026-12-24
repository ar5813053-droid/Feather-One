# FeatherOne debug keystore

`featherone-debug.jks` is a **debug-only** signing key committed so that:

- GitHub Actions and local `assembleDebug` produce the **same** certificate
- Debug APKs can update each other in place

Default store/key password: `android` (debug identity only).

This is **not** a production release key. Do not use it for Play Store uploads.
