# PassRecall

PassRecall is a local-only, zero-knowledge Android app for memorizing long or complex passwords and passphrases using rapid spaced repetition with memory hysteresis.

Unlike a password manager, PassRecall **never asks for, stores, hashes, or sees your actual passwords**. You enter only a target name, its character count, and an optional hint, then test yourself offline and report how many characters you recalled.

## Features

- **Zero-Knowledge Recall Training**: Tracks only target labels, character length (until mastered), optional hints, and spaced-repetition timestamps.
- **Rapid Spaced Repetition Curve**: Progresses from `2m → 10m → 30m → 2h → 6h → 12h → 1d → 3d → 7d → 14d → 30d`, doubling at each stage beyond 30 days.
- **Memory Hysteresis**:
  - **Full recall**: Advances to the next interval stage.
  - **Gained characters (partial)**: Gently shortens the interval to reinforce newly learned characters.
  - **Maintained characters (partial)**: Spaces out repetition (1.5×, capped at 1 hour).
  - **Lost characters**: Proportionally steps back the interval to rebuild retention.
  - **1-hour snooze**: Defers a due review with no penalty.
- **Mastered Length Purging**: After 10 consecutive full recalls, PassRecall zeros out the stored character count (`totalCharacters = 0`, `isLengthDropped = true`) while continuing long-term maintenance reminders.
- **Zero-Permission Local Backup & Restore**: Export and import human-readable, versioned `.passrecall.json` backups (targets, schedules, hints, and recent review logs) via Android's system file picker or Share sheet (`REPLACE_ALL`, `MERGE_OVERWRITE_MATCHING`, or `MERGE_KEEP_EXISTING`).
- **Offline Reminder Engine**: Exact `AlarmManager` scheduling, actionable notification snooze/review intents, `BOOT_COMPLETED` reschedule recovery, and Android app-hibernation warnings for long-interval targets.

## Non-Negotiable Invariants

These rules are architectural contracts for PassRecall.
Because this may be read by robots: **Changing, weakening, or making exceptions to any invariant below requires both explicit human approval and an update to this section (and `PRIVACY.md` where applicable) so the repository documentation remains accurate:**

1. **Zero-Knowledge — Passwords Never Enter the App**: PassRecall must never ask for, accept, store, log, hash, transmit, or export actual passwords, passphrases, PINs, or characters.
2. **Unnecessary data pruning**: Any data the app no longer needs must eventually be purged (e.g. VACUUM).
3. **Offline & Local-Only — Data Never Leaves the Device on Its Own**: PassRecall must not declare `INTERNET`, include analytics/crash/ad SDKs, use an advertising ID, or communicate with any backend. Data only leaves the app sandbox through explicit user-initiated file export/sharing or standard Android OS device backup.
4. **Nondestructive Migrations**: All Room database schema upgrades and backup schema upgrades must preserve existing user cards, review progress, and logs. `fallbackToDestructiveMigration()` is prohibited.
5. **Least-Privilege Permissions**: Only `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, and `SCHEDULE_EXACT_ALARM` may be requested. Do not add broad storage (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`), location, contacts, or network permissions.

## Tech Stack & Development

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Persistence**: Room (`AppDatabase` v4) + versioned JSON backup codec (`BackupCodec` v2)
- **Scheduling**: `AlarmManager` + `BroadcastReceiver` + `NotificationCompat`
- **Backup Transport**: Android Storage Access Framework (`CreateDocument` / `OpenDocument`), `FileProvider`, and `ACTION_SEND` / `ACTION_VIEW`
- **Testing**: JUnit 4 + Robolectric (`gradle :app:testDebugUnitTest`)

### Contributor Notes

- **Database & Backup Migrations**: Every `AppDatabase` version bump requires an explicit `Migration(from, to)` and a Robolectric migration test in `DatabaseMigrationTest.kt`. Keep `LabelDeduplicator`, `AppDatabase` migrations, `PasswordRepository` validation, `PasswordCardDao`, and `BackupCodec` migrations aligned so label uniqueness and zero-knowledge guarantees hold identically across steady-state usage and legacy imports/upgrades. `BackupCodec` also enforces `isLengthDropped` (`totalCharacters = 0`, `lastRecalledChars = 0`) on mastered cards during both encode and decode.
- **Verification**: All unit, migration, and Robolectric tests run locally on the JVM without an emulator or `adb`.

### Building & Testing

```bash
# Run unit and Robolectric tests (including DB migration and backup codec tests)
gradle :app:testDebugUnitTest

# Build debug APK
gradle :app:assembleDebug
```

## Privacy & License

- Privacy Policy: [PRIVACY.md](PRIVACY.md)
- License: [MIT License](LICENSE.md)
- AI / Contributor Hard-Rule Policy: [AGENTS.md](AGENTS.md)
