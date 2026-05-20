# Spentry

An offline, free, and open-source Android expense manager. No accounts, no cloud, no ads, no trackers.

## Status

Early development — v0.1.0 (first public release).

## Features

- Multiple accounts and wallets with transfers
- Customizable categories with icons and colors
- Recurring transactions
- Multi-currency with offline FX rates
- Budgets (monthly / weekly per category)
- Charts and reports
- Calendar view
- Search and advanced filters
- Tags and notes
- Savings goals and debt tracking
- Home screen widget
- Local JSON backup / restore, CSV import / export
- Auto-backup to a user-chosen folder (SAF)

## Install

- **GitHub Releases** — download the latest signed APK from the [Releases](https://github.com/ZulluBalti/spentry/releases) page.
- **F-Droid (IzzyOnDroid)** — available via the [IzzyOnDroid repo](https://apt.izzysoft.de/fdroid/).

## Building from source

Requirements: JDK 21, Android SDK 35.

```bash
./gradlew :app:assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/`.

### Building a signed release APK

1. Generate a keystore (one-time, keep the file and passwords safe):

   ```bash
   keytool -genkey -v -keystore spentry-release.jks \
     -keyalg RSA -keysize 4096 -validity 36500 \
     -alias spentry
   ```

2. Add the following keys to `local.properties` (gitignored):

   ```
   RELEASE_STORE_FILE=/absolute/path/to/spentry-release.jks
   RELEASE_STORE_PASSWORD=...
   RELEASE_KEY_ALIAS=spentry
   RELEASE_KEY_PASSWORD=...
   ```

3. Build:

   ```bash
   ./gradlew :app:assembleRelease
   ```

   The signed APK lands in `app/build/outputs/apk/release/`.

## License

MIT — see [LICENSE](LICENSE).
