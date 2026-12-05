# 2027

2027 is a private Android archive for daily photo stamps, mood jars, goals, and reflections. Your device holds the archive, images, reward ledger, and pending Relis transfers. [Download the Android APK](https://github.com/okthisisitright/2027/releases).

## Build

Use JDK 17 or newer, Android SDK 35, and the bundled Gradle wrapper. Install on Android 9 or newer.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :nexus:test
./gradlew :app:connectedDebugAndroidTest
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Use your own stable signing key for a long-term release. Keep the package name and signing key consistent between releases so Android can update the app in place.

The 1.0 and 1.1 APKs use different debug signing certificates. To move an existing 1.0 archive, use Settings → Export backup before removing 1.0, then install 1.1 and restore the ZIP in Settings.

## Daily use

- **Today** opens the daily stamp, mood, recurring checkpoints and optional reflection.
- **Archive** browses any month, a continuous field of dates for each year, and standout days. Pick an earlier date to backfill it.
- **Growth** tracks yearly, quarterly, monthly, and weekly goals. Checkpoints repeat within the goal's period. The first completion earns two credits per checkpoint and date. Editing a checkmark changes attendance while keeping that earning recorded. An achieved goal earns 15 credits.
- **Rewards** turns custom rewards into vouchers. Relis packs use the local transfer queue. Settings controls the earning thresholds and currency name.
- **Yearbook** keeps chapters, the complete date field, photos, reflections, mood counts, milestones and voucher history for the selected year.

## Data and privacy

SQLite keeps the archive, credit ledger and outbox in the app sandbox. A stamp stores a display image up to 2,200 pixels on its longest side and a separate thumbnail. Select photos through Android’s system picker. The app saves its own image copy and uses app-private files. Settings can create or restore a versioned ZIP using the system document picker. A restore replaces the archive after confirmation. The ZIP contains photos and private entries in readable form, so keep it in a trusted location.

`ArchiveViewModel` is the activity’s state and action boundary. An optional biometric gate can wrap `ArchiveRoot` at the activity boundary before any private UI is composed. This build relies on the device unlock and app sandbox.

- [Reference coverage](docs/REFERENCE-COVERAGE.md)
- [Design system](DESIGN.md)
- [Visual refinement and new references](docs/VISUAL-REFINEMENT.md)
- [Artwork and licenses](docs/ASSETS.md)
- [Relis integration contract](docs/NEXUS-BRIDGE.md)
- [Validation and screenshots](docs/VALIDATION.md)
- [Implementation checklist](docs/IMPLEMENTATION-CHECKLIST.md)
