# Debug signing (local)

Debug APKs are signed with a **project debug keystore** that is **not** stored in git.

## Local setup

1. Obtain the shared FeatherOne debug keystore file through a private channel (not chat logs).
2. Place it at `keystore/featherone-debug.jks`.
3. Copy `keystore.properties.example` to `keystore.properties` at the **repo root** and fill in values:

```properties
storeFile=keystore/featherone-debug.jks
storePassword=***
keyAlias=featherone_debug
keyPassword=***
```

4. `keystore.properties` and `*.jks` are gitignored.

## CI

GitHub Actions restores the same keystore from repository secrets:

- `DEBUG_KEYSTORE_BASE64`
- `DEBUG_KEYSTORE_PASSWORD`
- `DEBUG_KEY_ALIAS`
- `DEBUG_KEY_PASSWORD`

## Release

Release/Play signing must use a **separate** keystore. Never reuse this debug key for production.
