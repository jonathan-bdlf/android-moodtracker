# Moodtracker

**A simple, free, ad-free mood tracker for Android.**
Log how you feel each day, look at your stats and a beautiful colour calendar. If you want, see your sleep, steps and exercise next to your mood. That's it.

No ads, no account, no tracking: the app does not even have the Internet permission.

<p align="center">
  <img src="docs/screenshots/today.png" width="200" alt="Today: mood, note, sleep, steps and exercise">
  <img src="docs/screenshots/calendar.png" width="200" alt="Calendar coloured by mood">
  <img src="docs/screenshots/stats.png" width="200" alt="Statistics">
  <img src="docs/screenshots/year.png" width="200" alt="Year in pixels">
</p>

## Features

- **Five moods**: very bad, bad, meh, good, very good, plus an optional note for the day.
- **Calendar** coloured by mood; tap any past day to fill it in or edit it. The week can start on Monday or Sunday.
- **Statistics**: days logged, average mood, current and best streak, breakdown, and a "year in pixels".
- **Health data** (optional, off by default): sleep, steps and exercise from Health Connect next to your mood, on the days you have logged. Turn it on in **Settings > Health**. If your phone and a watch app both count your steps, the higher count is shown.
- **Daily reminder** at the time you choose, only if the day is not logged yet.
- **Home-screen widget**: log today's mood in one tap.
- **App lock** with fingerprint, face or your phone PIN.
- **Backups**: Android's automatic Google backup, plus manual JSON export / restore (to Google Drive or anywhere).
- **English and French**, following the per-app language setting on Android 13+.
- **Material You** colours from your wallpaper, with a One UI inspired layout.

<p align="center">
  <img src="docs/screenshots/health.png" width="200" alt="A past day with its sleep, steps and exercise">
  <img src="docs/screenshots/settings.png" width="200" alt="Settings: daily reminder and health data">
  <img src="docs/screenshots/widget.png" width="200" alt="Home-screen widget">
</p>

## Install

Download the APK from the [Releases](https://github.com/jonathan-bdlf/android-moodtracker/releases) page and open it on your phone.

On Samsung phones, **Auto Blocker** prevents installing apps from outside the official stores: turn it off temporarily (**Settings > Security and privacy > Auto Blocker**), install the app, then turn it back on.

## Privacy

- Everything stays on your phone, in the app's private storage.
- No Internet permission, no analytics, no ads, no account.
- Health data is read-only and only if you turn it on: it is shown on screen, never stored, exported or backed up.
- Data only leaves the device through Android's own Google backup (end-to-end encrypted on Android 9+ with a screen lock) or a file you export yourself. Exported files are plain JSON: keep them somewhere private.

## Build

Requirements: Android Studio (it ships the JDK and the Android SDK). Keep the project on a local disk.

```bash
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. By default it is signed with your local debug key, which is fine for your own devices. Before distributing it, sign it with your own key by creating an untracked `keystore.properties` at the project root:

```properties
storeFile=C:/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Minimum Android version: 8.0 (API 26). Built with Kotlin, Jetpack Compose and Material 3, Room, DataStore, Jetpack Glance, AndroidX Biometric and Health Connect (Android 9+; built in since Android 14, a separate app before).

## Tests

```bash
./gradlew testDebugUnitTest          # 37 JVM tests
./gradlew connectedDebugAndroidTest  # 54 tests on a device or emulator
```

They cover statistics and streaks, reminder scheduling (including daylight saving changes), dates in both languages, the database, the backup format (invalid, oversized or crafted files), the Compose UI, reading Health Connect (Android 14+), language switching and a full Today, Calendar and Stats flow.

## Contributing

Issues and pull requests are welcome. Please keep the promise of the app: simple, free, no ads, no tracking. New strings go in both `values/strings.xml` (English) and `values-fr/strings.xml` (French); a test checks that they match.

## License

Moodtracker is free software, released under the [GNU General Public License v3.0](LICENSE).

Icons are [Material Symbols](https://fonts.google.com/icons) by Google, under the Apache License 2.0.
