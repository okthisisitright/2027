#!/bin/bash
set -eu
mkdir -p qa-results
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell wm size 432x960
adb shell wm density 180
runner=com.archive2027.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class com.archive2027.StorageTest,com.archive2027.NavigationTest "$runner" | tee qa-results/device-tests.txt
grep -q '^OK (4 tests)' qa-results/device-tests.txt
if [ "$1" != 35 ]; then exit 0; fi
adb shell am instrument -w -e capture true -e class com.archive2027.ScreenshotTest "$runner" | tee qa-results/screenshots-test.txt
for name in today-empty today mood mood-calendar archive stamp monthly-report growth rewards voucher voucher-reveal relis yearbook year-collection year-review settings launcher; do
  adb exec-out run-as com.archive2027 cat "files/qa-screens/$name.png" > "qa-results/$name.png" || true
done
grep -q '^OK (4 tests)' qa-results/device-tests.txt
grep -q '^OK (1 test)' qa-results/screenshots-test.txt
