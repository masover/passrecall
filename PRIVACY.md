# Privacy Policy for PassRecall

**Effective Date:** December 1, 2026  
**Developer Contact:** David Masover (dave@forkbox.net)

PassRecall is designed from the ground up as an offline, zero-knowledge memory training utility.
As such, **it collects no data.** The rest of this policy repeats this claim in more precise language.

## 1. Zero-Knowledge Guarantee
PassRecall **never asks for, collects, hashes, logs, transmits, or stores your passwords, passphrases, PINs, or individual characters**. All recall testing happens entirely in your own head or offline outside the app; you only report how many characters you remembered.

## 2. Information Stored Locally on Your Device
All data you enter or generate in PassRecall is stored solely in private app storage on your device:
- **Password targets:** A target label you choose (for example, `"Primary Email"`), total character length (automatically cleared to `0` once you complete 10 consecutive full recalls), and any optional hint text you enter.
- **Training & schedule metadata:** Spaced-repetition stage, reminder intervals, due timestamps, and notification state.
- **Recent review logs:** Character recall counts and outcomes from recent sessions (automatically pruned beyond 7 days or the 20 most recent entries).
- **App preferences:** Local flags such as whether onboarding has been completed and the last local database maintenance timestamp.

## 3. Data Collection, Networking, Ads, and Analytics
- **No internet access:** PassRecall does not request the `INTERNET` permission and cannot transmit data to external servers.
- **No developer servers:** We do not operate any backend servers or receive any copy of your data.
- **No ads or tracking:** PassRecall contains no advertisements, no third-party analytics or crash-reporting SDKs, and does not access or use the Android Advertising ID.

## 4. Backups and Data Sharing
- **Manual Backup & Restore:** When you explicitly use **Backup & Restore**, PassRecall generates or reads a `.passrecall.json` file containing the same data stored in part 2 above (excluding app preferences). Exporting uses Android's system file picker or Share sheet so only the destination you choose receives the file.
- **Android System Backup:** PassRecall allows standard Android OS device backup (`allowBackup="true"`). If you have Android device backup enabled in your system settings, Android may back up your app database to your personal Google account according to Google's Android backup controls. The developer of PassRecall has no access to these backups.

## 5. Permissions Used
PassRecall requests only the minimum Android permissions needed for local practice reminders:
- **Notifications (`POST_NOTIFICATIONS`):** Optional permission (Android 13+) to display spaced-repetition review reminders.
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`):** Used to deliver review reminders at scheduled intervals.
- **Run at Startup (`RECEIVE_BOOT_COMPLETED`):** Used to reschedule pending local reminder alarms after your device restarts.

## 6. Deleting Your Data
You have complete control over your data at all times. You can delete individual targets inside the app, overwrite existing data by restoring another backup, clear app storage in Android Settings, or uninstall PassRecall to permanently erase all local data.

## 7. Children's Privacy
PassRecall does not collect personal information from anyone, including children under 13.

## 8. Changes to This Policy
If this Privacy Policy is updated in a future version of PassRecall, the revised policy and effective date will be posted here.
