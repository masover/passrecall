# Changelog

All notable changes to PassRecall are documented in this file.
You'll likely see changes recorded here before the version is live on the Play Store.

## [16.0] - 2026-12-04 (`versionCode 16`)

- **High-Contrast Mode**: Added an offline-persisted High-Contrast Mode that automatically follows your device's light or dark appearance (pure white/black surfaces, stronger 1.5dp borders, high-contrast accents, and adaptive system bar icons) for e-paper and high-visibility displays.
- **Accessible High-Contrast Toggles**: Added clearly labeled High-Contrast Mode controls at the top of the welcome screen (*"Follows device light/dark mode"*) and in the main top bar, styled with high contrast in both default dark mode and High-Contrast Mode so e-reader users can easily find and toggle them.

## [15.0] - 2026-12-03 (`versionCode 15`)

- **Upcoming Reviews & Target Details Sheet**: Tapping an upcoming target now opens the Target Details & Edit sheet with a live countdown/due status, labeled **Review Early** / **Review Now**, and **Delete Target** controls; the inline **Review Early** button in the list is visually muted to distinguish early practice from due items.
- **Delete Confirmation**: Added a confirmation dialog before deleting any target from either due cards or the Target Details & Edit sheet.
- **Clearer Review Prompts & Early-Review State**: Clearly labels normal scheduled sessions as **Review · Due Now**, shows an **Early Review** header and live countdown banner only when reviewing early (automatically hiding the banner and switching to **Due Now** if the target's due time arrives while open), replaces "Zero-Knowledge Mode" phrasing with persistent prompts (*"How many characters do you remember?"* and *"Do you still remember this password?"*), and changes the initial `0/0` recall state to a muted neutral style instead of green.
- **UI Responsiveness Optimization**: Replaced the root 1-second recomposition loop and per-row timers with event-driven due-time scheduling, locally scoped countdown updates, cached notification channel checks, stable list keys, and cleaner focus/keyboard sheet transitions.

## [14.0] - 2026-12-03 (`versionCode 14`)

- **Edge-to-Edge Fullscreen Display**: Lists now scroll cleanly behind the transparent navigation bar, while the top bar, lists, and floating buttons respect system bars and display cutouts in both portrait and landscape.
- **Keyboard & Small-Screen Sheet Scrolling**: Added `adjustResize` window handling and scrollable, keyboard-aware layouts (`imePadding`) to the target editor and recall assessment sheets—and horizontal cutout clearance across all modal sheets—so inputs and buttons stay accessible on smaller screens or when the keyboard is open.

## [13.0] - 2026-12-03 (`versionCode 13`)

- **Release Optimization & Shrinking**: Enabled R8 code optimization and resource shrinking for release builds with embedded deobfuscation mapping in the App Bundle.

## [12.0] - 2026-12-02 (Initial Public Release, `versionCode 12`)

- **Zero-Knowledge Password Recall Training**: Track only target labels, character lengths, optional hints, and spaced-repetition schedules—never passwords, PINs, or hashes.
- **Adaptive Spaced Repetition with Memory Hysteresis**: Rapid base schedule (`2m` to `30d`+) that advances on full recall, reinforces gained characters, spaces maintained partials, steps back proportionally on regressions, and supports 1-hour penalty-free snoozing.
- **Mastered Length Purging**: Clears stored character counts to zero after 10 consecutive full recalls while continuing long-term maintenance reminders.
- **Local Notification Reminders**: Exact `AlarmManager` scheduling, notification actions, reboot recovery, and app-hibernation warnings.
- **Zero-Permission Local Backup & Restore**: Export and import versioned `.passrecall.json` backups via Android's system Share sheet or file picker (`Replace all` and `Merge` modes), with automatic v1-to-v2 deduplication migration.
