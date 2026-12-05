# Warranty Vault - Offline Receipt Expiry Reminders

Receipts fade, warranty cards get boxed away, and people miss the return window before they remember where the paperwork went. This offline Android app stores item purchases, receipt references, return deadlines, and warranty terms in private SharedPreferences, then schedules local expiry reminders without any account or network access. Month-end purchase dates clamp correctly, so a January 31 purchase never rolls into the wrong month.

**Stack:** App Dev - Android Studio  
**Edition:** Public  
**Maintainer:** Alpha Insiders

## Features
- Offline receipt reference and warranty vault using private SharedPreferences JSON
- Return-window countdown, expiring-soon states, and local AlarmManager notifications
- Month-end clamping with leap-year handling plus plain JUnit rule tests
- Sorted expiry list with long-press removal and reminder cancellation

## Quick start
```bash
Open the project in Android Studio (AGP 8.5, JDK 17), run "./gradlew testDebugUnitTest" for rule tests, and "./gradlew assembleDebug" to install the APK. Enter an item, YYYY-MM-DD purchase date, warranty months, return window, and receipt note, then tap Save and schedule reminder.
```

## Project layout
- `CHANGELOG.md`
- `LICENSE`
- `README.md`
- `VERSION`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/example/warrantyvault/MainActivity.kt`
- `app/src/main/java/com/example/warrantyvault/ReminderReceiver.kt`
- `app/src/main/java/com/example/warrantyvault/Warranty.kt`
- `app/src/main/java/com/example/warrantyvault/WarrantyStore.kt`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/test/java/com/example/warrantyvault/WarrantyRulesTest.kt`
- `build.gradle.kts`
- `docs/DEVLOG.md`
- `settings.gradle.kts`

## Versioning
This repository follows a versioned commit timeline: each commit in the history records a concrete milestone, starting from 0.1.0 up to v1.0.0. See `CHANGELOG.md` for the full release timeline.

## License
MIT © 2026 Alpha Insiders
