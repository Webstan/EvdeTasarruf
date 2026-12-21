#!/usr/bin/env bash
set -euo pipefail
APK="$1"
PACKAGE=com.webstan.evdetasarruf
adb install -r "$APK"
adb logcat -c
adb shell am start -W -n "$PACKAGE/.MainActivity" | tee launch.txt
grep -q 'Status: ok' launch.txt
sleep 5
adb shell pidof "$PACKAGE" | grep -q '[0-9]'
adb shell dumpsys activity activities | grep -E '((mResumedActivity|topResumedActivity).*)com\.webstan\.evdetasarruf'
# Verify the background job is present, rather than just relying on the crash guard.
adb shell dumpsys jobscheduler > jobs.txt
grep -F "$PACKAGE" jobs.txt | grep -F "/17542:"
adb logcat -d -s AndroidRuntime:E > crash.txt
if grep -F "Process: $PACKAGE" crash.txt; then
  cat crash.txt
  exit 1
fi
echo "Android 14 startup smoke test passed."
