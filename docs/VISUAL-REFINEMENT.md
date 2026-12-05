# 2027 visual refinement

Baseline · v1.0.0, commit 606438a. The released captures in `docs/screenshots` show the comparison build.

## Audit

The same near-black surface, lime selection, rectangle, and compact monospace label recur across the ritual, collection, reports, and progress. That repetition flattens the difference between a memory and an administrative control. Today repeats its date across multiple small labels. The Archive stacks a decorative header, controls and a boxed grid as separate modules. Stamp detail treats the print as a form attachment. The green tint and opaque center of the existing jar make the stones look pasted over it. Growth relies on panels of equal weight. Rewards leads with a generic balance card below a banner. Yearbook's cover reads as another photo tile. The small lime mark in the header and launcher do little to connect these views.

## Visual reference coverage

| New reference | What to carry into 2027 |
| --- | --- |
| 01 · Three warm planner screens | Compositions with different weights, soft large radii, color held in purposeful fields, pastel plus deep-toned contrast and a spacious calendar. Use the asymmetry in Today and make the calendar a single collection surface. |
| 02 · Three pastel mental-wellness screens | A soft background gradient with tactile art crossing between layers, white reading space, and deliberately offset type and objects. Use those relationships in the mood experience, monthly opener, and stamp handling. |
| 03 · Peach and white activity screen | A central material object, a curved transition into the reading area, high-contrast real metrics, lightweight list rows, and a floating pale tab dock. Apply its hierarchy in Today, Growth, and navigation. |

The product's archives, goals and privacy model define the interactions. The new images guide composition, lighting, contrast and movement.

## Before implementation

- [x] Compare the released Android captures to all three new references.
- [x] Build a cool off-white and periwinkle shell. Use dark navy ink for copy, deep indigo for primary actions, and small apricot and rose accents tied to reward and paper. Establish a custom icy archive mark and numeral wordmark.
- [x] Recompose Today around the actual date and a layered print. Float a glass mood object beside a concise entry action. Make checkpoints a readable grouped list.
- [x] Turn Archive into one deep-toned collection spread. Give each dated print a physical frame, a precise label, and a placement transition.
- [x] Make the jar a short glass vessel with readable front reflections and stones layered inside. Separate entry controls from monthly reading material. Give monthly reports a paper-like lead and organized charts.
- [x] Create distinct forms for Growth, Rewards and Yearbook. Pair one primary progress metric with a quiet plot, balance and action with a photographed shop counter, and an annual volume with stacked tinted leaves.
- [x] Use small press springs, directional period changes, shared stamp motion, a settling stone, and a voucher reveal. Preserve Android and in-app reduced motion.
- [x] Run Android tests and compare new captures to the baseline. Verify launcher branding, no-data states, and all existing routes.

## Android verification

Four JVM tests and Android lint passed. Four instrumented tests passed on each of Android 9 and 15. The Android 15 visual scenario used animations and exercised stamp saving and return to Archive, a mood edit, a voucher redemption, the collectible shop, Yearbook, and Settings. The captures use fictional entries on a test device. The visual review also caught an icon margin that became too small at large render sizes. The adaptive icon now uses proportional insets. [Device run](https://github.com/okthisisitright/2027/actions/runs/47473443843)

The palette check measured 13.71:1 for navy text on Snow, 6.10:1 for secondary slate text on Snow, 7.39:1 for white on the primary indigo, and 9.59:1 for calendar labels inside the dark collection. The new glass image has a transparent center. Plus Jakarta Sans includes tabular figures in all four bundled weights.

## Gallery

[Before and after](screenshots-v1.1/comparison.webp) · [Adaptive icon](screenshots-v1.1/launcher.png)

| Area | Android captures |
| --- | --- |
| Today | [First run](screenshots-v1.1/today-empty.png) · [Saved stamp and mood](screenshots-v1.1/today.png) |
| Archive | [Monthly spread](screenshots-v1.1/archive.png) · [Stamp editor](screenshots-v1.1/stamp.png) |
| Mood and reports | [Glass jar](screenshots-v1.1/mood.png) · [Mood calendar](screenshots-v1.1/mood-calendar.png) · [Monthly report](screenshots-v1.1/monthly-report.png) |
| Growth | [Completion and weekly activity](screenshots-v1.1/growth.png) |
| Rewards | [Shop](screenshots-v1.1/rewards.png) · [Voucher reveal](screenshots-v1.1/voucher-reveal.png) · [Vouchers](screenshots-v1.1/voucher.png) · [Relis packs](screenshots-v1.1/relis.png) |
| Yearbook | [Volume and chapters](screenshots-v1.1/yearbook.png) · [Year collection](screenshots-v1.1/year-collection.png) · [Annual review](screenshots-v1.1/year-review.png) |
| Settings | [Preferences](screenshots-v1.1/settings.png) |

Physical-device frame rate and haptic feel remain open. The debug-signed APK uses a different signing certificate from version 1.0. Export and restore a ZIP to migrate an existing archive.
