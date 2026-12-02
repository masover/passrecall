# PassRecall — Google Play Store Listing Assets

## App Name (30 chars max)
`PassRecall`

## Short Description (73 / 80 chars)
```text
Memorize complex passwords offline with zero-knowledge spaced repetition.
```

## Full Description (~1,745 / 4,000 chars)
```text
PassRecall helps you memorize long, complex passwords and passphrases using rapid spaced repetition with memory hysteresis—without ever asking for, storing, or seeing your passwords.

Unlike a password manager or flashcard app that stores secrets, PassRecall is strictly zero-knowledge. You add only a target label, its character length, and an optional personal hint. When a reminder arrives, you test your recall in your own head (or on paper or an external prompt) and report how many characters you remembered.

How Memory Hysteresis Works:
PassRecall adapts each target's schedule to how your recall actually behaves:
- Full Recall: Advances along an expanding spaced-repetition curve (2m, 10m, 30m, 2h, 6h, 12h, 1d, 3d, 7d, 14d, 30d, and doubling beyond).
- Gained Characters: Gently shortens the next interval to cement newly learned characters.
- Maintained Partial Recall: Gradually increases spacing (capped at 1 hour) while you stabilize partial progress.
- Lost Characters: Proportionally steps back the interval so you rebuild weak spots right away.
- Penalty-Free Snooze: Defer a reminder for 1 hour directly from the notification or review screen when you're in an inconvenient place.

Built for Privacy & Minimal Data:
- Never asks for passwords, PINs, hashes, or plaintext characters.
- Completely Offline: Requests no internet permission, includes no ads or analytics SDKs, and sends nothing to any server. Unless you export a backup or use Android system backups, your data never leaves your device.
- Portable Local Backups: Optionally, you can export and restore human-readable .passrecall.json backups.
```

## Graphics Ready to Upload
- **App Icon (`512x512`, 32-bit PNG, ~282 KB)**: `store-listing/app_icon_512x512.png`
- **Feature Graphic (`1024x500`, 24-bit RGB PNG, ~523 KB)**: `store-listing/feature_graphic_1024x500.png`

## Phone Screenshots (Capture from Streaming Emulator or Device)
Play Console requires **2–8 phone screenshots** (9:16 portrait or 16:9, JPEG or 24-bit PNG without alpha, each side between 320 px and 3,840 px). Recommended screens:
1. **Zero-Knowledge Onboarding** (tap the info `(i)` icon in the top bar).
2. **Active Dashboard** (add 2–3 targets using the built-in presets to show due/upcoming cards and countdowns).
3. **Practice Recall Dialog** (tap **Practice Recall** on a due card to show the character-count slider and feedback).
4. **Backup & Restore Sheet** (scroll to the bottom and tap **Backup & Restore**).

## Release Notes (352 / 500 chars)
```text
<en-US>
Initial release of PassRecall!
- Zero-knowledge password recall training (passwords are never requested or stored).
- Adaptive spaced repetition with memory hysteresis and 1-hour penalty-free snooze.
- Exact local reminder notifications with device reboot recovery.
- Optional .passrecall.json local backup and restore via system Share and file picker.
</en-US>
```

