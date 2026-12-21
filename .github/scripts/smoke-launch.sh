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
# Launch the actual new screen via the same button the user sees.
adb shell uiautomator dump /sdcard/window.xml >/dev/null
adb pull /sdcard/window.xml window.xml >/dev/null
read -r x y < <(python3 - <<'UI'
import xml.etree.ElementTree as ET
import re
for n in ET.parse("window.xml").iter("node"):
    if "Fotoğrafla ürün ekle" in n.attrib.get("text",""):
        a,b,c,d=map(int,re.findall(r"\d+",n.attrib["bounds"]))
        print((a+c)//2,(b+d)//2)
        break
else:
    raise SystemExit("Photo add button not visible")
UI
)
adb shell input tap "$x" "$y"
sleep 3
adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity).*com\.webstan\.evdetasarruf/\.PhotoProductActivity'
adb logcat -d -s AndroidRuntime:E > crash.txt
if grep -F "Process: $PACKAGE" crash.txt; then
  cat crash.txt
  exit 1
fi
echo "Android 16 startup and photo-entry screen smoke test passed."
