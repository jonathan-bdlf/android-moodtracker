# Moodtracker

Android mood tracker: Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance. See `README.md` for features and setup.

## Working approach

- Read existing files before writing. Do not re-read them unless they changed.
- Skip files over 100 KB unless required.
- Start with the answer or the result, and end once it is complete.
- No emojis or em-dashes.
- Do not guess APIs, versions, flags, commit SHAs or package names. Verify in the code or the docs first.

## Product rules

- Keep the app simple and free: no ads, no account, no tracking.
- Never add the Internet permission.
- Every new string goes in both `values/strings.xml` (English) and `values-fr/strings.xml` (French).

## Code

- Concise, well refactored, no dead code, no duplication. Reuse what exists before adding a helper or a dependency.
- Check edge cases and look for bugs in the full diff before calling a change done.
- Fix the cause of a bug, not the symptom, and add a regression test for it.

## Tests: required for every update

Run the whole suite after every change to the app, not only the tests that seem related:

```bash
./gradlew testDebugUnitTest lintDebug    # JVM tests and lint
./gradlew connectedDebugAndroidTest      # UX and other instrumented tests, on an emulator
./gradlew assembleRelease                # release APK, with R8 shrinking
```

- Add or update tests when behaviour changes. Never delete or weaken a test just to make it pass.
- Report the real results. If something fails or could not be run, say so.
- Run instrumented tests on an emulator only, never on the user's phone: the run uninstalls the app, which erases its data. If several devices are connected, set `ANDROID_SERIAL` to the emulator. Start the emulator with `-read-only -no-snapshot` so the run leaves its saved data untouched.
- If `java` is not found, point `JAVA_HOME` to the `jbr` folder of Android Studio.
- Keep the test counts in `README.md` up to date.

## User data

- Never lose mood entries. Any Room schema change needs a version bump, a migration, a migration test and the exported schema in `app/schemas/`. No destructive migration.
- Backups exported by older versions must remain importable.

## Releases

- **Never publish a GitHub release until the user has personally tested that exact APK on their own phone and said it works.** Passing tests do not replace this.
- Order: all tests pass, build the release APK, give it to the user, wait for their confirmation, then publish that same APK. If the code changes after their test, they must test again.
- Increase `versionCode` and update `versionName` in `app/build.gradle.kts` for every release.
- Sign with the release key from `keystore.properties`. Never distribute a debug-signed APK.
- Never commit `keystore.properties`, `local.properties` or a keystore, and never print their contents.
