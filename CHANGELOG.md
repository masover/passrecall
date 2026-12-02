# Changelog

All notable changes to PassRecall are documented in this file.

## [12.0] - 2026-12-02 (Initial Public Release, `versionCode 12`)

- **Zero-Knowledge Password Recall Training**: Track only target labels, character lengths, optional hints, and spaced-repetition schedules—never passwords, PINs, or hashes.
- **Adaptive Spaced Repetition with Memory Hysteresis**: Rapid base schedule (`2m` to `30d`+) that advances on full recall, reinforces gained characters, spaces maintained partials, steps back proportionally on regressions, and supports 1-hour penalty-free snoozing.
- **Mastered Length Purging**: Clears stored character counts to zero after 10 consecutive full recalls while continuing long-term maintenance reminders.
- **Local Notification Reminders**: Exact `AlarmManager` scheduling, notification actions, reboot recovery, and app-hibernation warnings.
- **Zero-Permission Local Backup & Restore**: Export and import versioned `.passrecall.json` backups via Android's system Share sheet or file picker (`Replace all` and `Merge` modes), with automatic v1-to-v2 deduplication migration.
