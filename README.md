# IronLog — Personal Fitness Tracker (Android)

An offline-first, dark-themed Android gym workout tracking application built with **Kotlin, Jetpack Compose, Material 3, Room/SQLite, Hilt, Coroutines/Flow**.

## Highlights

- **100% Offline & Local-First:** All workout history, exercises, sets, multi-stage drop sets, notes, and personal records are stored locally in Room/SQLite (`ironlog_fitness.db`) with exported Room schemas for future migrations.
- **Push → Pull → Leg & Abs Cycle:** Next recommended workout is computed strictly from your last completed workout (never fixed weekdays).
- **Previous Performance Comparison:** Selecting any exercise in a workout immediately displays your previous sets right above the active set logger, with live set-by-set weight/rep deltas, volume changes, and new PR indicators.
- **One-Handed Quick Logging:** Large touch targets, configurable `+ / −` weight increments (`2.5 kg` default), one-tap set addition (auto-suggesting previous session's set), one-tap duplicate set, reorder/delete, and multi-stage Drop Set editor.
- **Special Exercise Support:** Bodyweight exercises distinguish bodyweight reps from optional added weight; dumbbell exercises specify Single Dumbbell vs Combined Dumbbells (default volume = `entered weight × reps`, configurable in Settings); incomplete or no-record entries are never treated as zero.
- **Preloaded Real History:** Seeded on first launch with December 18, 2026 (Pull) and December 20, 2026 (Push).
- **Progress Charts & Personal Records:** Interactive touch charts for Weight, Reps, Training Volume, Estimated 1RM (Epley), and Weekly Workout Frequency with `1M / 3M / 6M / 1Y / All` filters, plus a dedicated PR section.
- **Detailed Primary & Secondary Muscle Anatomy (`v1.1.0`):** Every exercise tracks granular anatomical Primary (`+1.0`) and Secondary (`+0.5`) muscles (e.g., Upper/Mid/Lower Chest, Front/Side/Rear Delts, External Rotators, Lats, Mid Back, Brachialis, Triceps Long vs Lat/Med Head, Quads, Hamstrings, Glutes, Calves, Upper/Lower Abs, Obliques).
- **Realistic Front & Back Muscle Map (`v1.3.0`):** Sculpted cubic-Bezier human anatomy (Front & Back) powered by scientific **fractional effective working sets** (Primary = `1.0` set, Secondary = `0.5` set, warmups & no-record sets excluded) with a 5-step heat scale (`Untouched → Light → Moderate → High → Full volume 12+ sets/wk`), **Week (resets every Monday) / 30D / Untrained** modes, and pixel-exact tap-to-inspect muscle breakdown.
- **Manual In-App Updates (`v1.2.0`):** 100% offline-first (zero background network calls). In **Settings → App Updates**, tap **Check for Updates** to query GitHub Releases (`Yusuf-l/ironlog`), download the latest APK with progress tracking, and install directly over your existing version without losing data (Android 11+ `REQUEST_INSTALL_PACKAGES` + `FileProvider`).
- **Complete Backup/Restore & Multi-Format Exports:**
  - Full JSON Backup & Restore via Android Storage Access Framework (SAF) with explicit conflict preview and merge/replace confirmation (never silently overwrites history).
  - Exports to **CSV**, **Excel (`.xlsx` with 4 worksheets)**, **PDF (Monthly/Yearly/Custom reports)**, and **JSON** with date range selection and native Android Save/Share.

## Compatibility

- **Min SDK:** Android 8.0 (API 26)
- **Tested Target:** Android 11 (API 30) through Android 15 (API 35)
- **Compile / Target SDK:** API 35

## Installing the APK on Android 11

1. Copy the generated APK (`IronLog-v1.2.0.apk` or `app/build/outputs/apk/release/app-release.apk`) to your Android 11 phone (via USB, Telegram Saved Messages, or Drive).
2. If upgrading from `v1.0.0` or `v1.1.0`, **do NOT uninstall the existing app** — simply tap the new APK and choose **Update**. Room `MIGRATION_1_2` upgrades the database in place with zero data loss. (As extra safety, run **Settings → Backup** first.)
3. For future releases after `v1.2.0`, open **Settings → App Updates → Check for Updates** directly inside the app.

## Publishing Future Releases

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Build & verify:
   ```powershell
   .\gradlew.bat testDebugUnitTest --no-parallel
   .\gradlew.bat assembleRelease --no-parallel
   Copy-Item app\build\outputs\apk\release\app-release.apk IronLog-vX.Y.Z.apk
   ```
3. Commit, push, and publish a GitHub Release:
   ```powershell
   git add -A; git commit -m "Release vX.Y.Z"; git push
   gh release create vX.Y.Z IronLog-vX.Y.Z.apk --title "IronLog vX.Y.Z" --notes "Release summary..."
   ```
2. Open the APK file using your phone's Files app.
3. If prompted, allow **"Install unknown apps"** for your Files app.
4. Tap **Install** and open **IronLog**.

## Building from Source

```powershell
$env:JAVA_HOME = 'C:\.android-tooling\jdk\jdk-21.0.13.1+2'
$env:ANDROID_HOME = 'C:\.android-tooling\sdk'
$env:GRADLE_USER_HOME = 'C:\.android-tooling\gradle-home'
.\gradlew.bat testDebugUnitTest assembleRelease
```

Or open the project root folder directly in **Android Studio**.
