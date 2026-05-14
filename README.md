# Spentry

An offline, free, and open-source Android expense manager. No accounts, no cloud, no ads.

## Status

Early development — v1 in progress.

## Features (v1 scope)

- Multiple accounts/wallets with transfers
- Customizable categories with icons & colors
- Recurring transactions
- Multi-currency with offline FX rates
- Budgets (monthly/weekly per category)
- Charts & reports
- Calendar view
- Search & advanced filters
- Tags & notes
- Savings goals & debt tracking
- Home screen widget
- Local JSON backup/restore, CSV import/export
- Auto-backup to a user-chosen folder (SAF)

## Building

Requirements: JDK 21, Android SDK 35.

```bash
./gradlew :app:assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/`.

## License

MIT — see [LICENSE](LICENSE).
