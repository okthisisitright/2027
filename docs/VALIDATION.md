# Validation

For version 1.1, see the [visual refinement and current Android captures](VISUAL-REFINEMENT.md).

## Version 1.0

The APK built successfully with Android SDK 35 and the pinned Gradle and Kotlin versions. All four JVM tests passed and Android lint reported zero errors. The test suite covers leap-year calendars, period boundaries, checkpoint retirement, receipt matching, photo backfill and editing, persistence across database reopen, backup replacement, invalid backups, reward redemption, voucher consumption, and pending transfer deduplication. The APK declares no internet permission.

Four instrumented tests passed on Android 9 (API 28) and Android 15 (API 35). Android 15 also passed the screenshot scenario through all five tabs, a mood edit, a saved stamp, a monthly report, the voucher view, and Yearbook. The gallery uses fictional sample entries generated on the test device. Empty Today comes from the first comparison build because the final first-launch capture caught the loading screen.

[Android emulator workflow](https://github.com/okthisisitright/2027/actions/runs/47417982467) · [Earlier comparison run](https://github.com/okthisisitright/2027/actions/runs/47415711038)

## Visual coverage

| Screen | References checked | Captures |
| --- | --- | --- |
| Today | 07 and 09 | [Empty Today](screenshots/today-empty.png) · [Today](screenshots/today.png) |
| Archive | 02 and 03 | [Month](screenshots/archive.png) · [Stamp](screenshots/stamp.png) · [Year collection](screenshots/year-collection.png) |
| Mood and monthly report | 04, 06 and 10 | [Mood jar](screenshots/mood.png) · [Monthly report](screenshots/monthly-report.png) |
| Growth | 05 and 09 | [Growth](screenshots/growth.png) |
| Rewards | 08 | [Shop](screenshots/rewards.png) · [Voucher](screenshots/voucher.png) |
| Yearbook | 01 and 02 | [Chapters](screenshots/yearbook.png) · [Annual review](screenshots/year-review.png) |

## Product choices and open verification

Today and Archive follow the device date. Yearbook opens to 2027 before that year starts. Calendar grids start on Sunday to match the provided references. Weekly goal and reward periods start on Monday. Stamp photos are saved at up to 2,200 pixels on their longest side. Credits earned from a first completion stay in the ledger if the checkmark is edited.

The installable build is debug-signed. Sustained frame rate and haptic feel on physical phones still need device testing. Relis simulation was exercised, and live handoff requires a compatible signed Relis build. The activity boundary supports an optional biometric gate.

## APK integrity

The release APK matches the binary tested on Android 15. Its SHA-256 is `abca8bf7cde1117a8a3d6fb4f9bdfc474db56f02695d628de16351dec9f5acd2`.
