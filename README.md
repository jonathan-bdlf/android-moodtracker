# Moodtracker

**A simple, free, ad-free mood tracker for Android.**
Log how you feel each day, look at your stats and a beautiful colour calendar. That's it.

No ads, no account, no tracking: the app does not even have the Internet permission.

<p align="center">
  <img src="docs/screenshots/today.png" width="200" alt="Today: pick a mood and write a note">
  <img src="docs/screenshots/calendar.png" width="200" alt="Calendar coloured by mood">
  <img src="docs/screenshots/stats.png" width="200" alt="Statistics">
  <img src="docs/screenshots/year.png" width="200" alt="Year in pixels">
</p>

## Features

- **Five moods**: very bad, bad, meh, good, very good, plus an optional note for the day.
- **Calendar** coloured by mood; tap any past day to fill it in or edit it. The week can start on Monday or Sunday.
- **Statistics**: days logged, average mood, current and best streak, breakdown, and a "year in pixels".
- **Daily reminder** at the time you choose, only if the day is not logged yet.
- **Home-screen widget**: log today's mood in one tap.
- **App lock** with fingerprint, face or your phone PIN.
- **Backups**: Android's automatic Google backup, plus manual JSON export / restore (to Google Drive or anywhere).
- **English and French**, following the per-app language setting on Android 13+.
- **Material You** colours from your wallpaper, with a One UI inspired layout.

<p align="center">
  <img src="docs/screenshots/widget.png" width="200" alt="Home-screen widget">
</p>

## Install

Download the APK from the [Releases](https://github.com/jonathan-bdlf/android-moodtracker/releases) page and open it on your phone.

On Samsung phones, **Auto Blocker** prevents installing apps from outside the official stores: turn it off temporarily (**Settings > Security and privacy > Auto Blocker**), install the app, then turn it back on.

## Privacy

- Everything stays on your phone, in the app's private storage.
- No Internet permission, no analytics, no ads, no account.
- Data only leaves the device through Android's own Google backup (end-to-end encrypted on Android 9+ with a screen lock) or a file you export yourself. Exported files are plain JSON: keep them somewhere private.

## Reminder not showing up?

Some phones (Samsung One UI in particular) freeze or stop apps in the background when their battery mode is "Optimized", which can swallow the evening reminder. In the app, **Settings** shows when the next reminder is due and, if the app is battery-optimized, a shortcut to its battery settings: choose **Unrestricted** for Moodtracker.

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

Minimum Android version: 8.0 (API 26). Built with Kotlin, Jetpack Compose and Material 3, Room, DataStore, Jetpack Glance and AndroidX Biometric.

## Tests

```bash
./gradlew testDebugUnitTest          # 28 JVM tests
./gradlew connectedDebugAndroidTest  # 37 tests on a device or emulator
```

They cover statistics and streaks, reminder scheduling (including daylight saving changes), dates in both languages, the database, the backup format (invalid, oversized or crafted files), the Compose UI, language switching and a full Today, Calendar and Stats flow.

## Contributing

Issues and pull requests are welcome. Please keep the promise of the app: simple, free, no ads, no tracking. New strings go in both `values/strings.xml` (English) and `values-fr/strings.xml` (French); a test checks that they match.

## License

Moodtracker is free software, released under the [GNU General Public License v3.0](LICENSE).

Icons are [Material Symbols](https://fonts.google.com/icons) by Google, under the Apache License 2.0.
