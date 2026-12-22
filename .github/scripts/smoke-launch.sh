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
# Exercise both native entry paths through actual UI controls.
tap_text() {
  adb shell uiautomator dump /sdcard/window.xml >/dev/null
  adb pull /sdcard/window.xml window.xml >/dev/null
  read -r x y < <(python3 - "$1" <<'UI'
import sys, re, xml.etree.ElementTree as ET
for n in ET.parse("window.xml").iter("node"):
    if sys.argv[1] == n.attrib.get("text",""):
        a,b,c,d=map(int,re.findall(r"\d+",n.attrib["bounds"]))
        print((a+c)//2,(b+d)//2)
        break
else:
    raise SystemExit("Button not visible: "+sys.argv[1])
UI
)
  adb shell input tap "$x" "$y"
  sleep 3
}
tap_text "+ Yapay zekâ ile ürün ekle"
adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity).*com\.webstan\.evdetasarruf/\.AiProductActivity'
adb shell uiautomator dump /sdcard/ai.xml >/dev/null
adb pull /sdcard/ai.xml ai.xml >/dev/null
grep -F 'Model henüz kurulu değil' ai.xml
adb shell input keyevent 4
sleep 2
tap_text "+ Fotoğrafla ürün ekle"
adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity).*com\.webstan\.evdetasarruf/\.PhotoProductActivity'
adb logcat -d -s AndroidRuntime:E > crash.txt
if grep -F "Process: $PACKAGE" crash.txt; then
  cat crash.txt
  exit 1
fi
echo "Android 16 startup, local AI setup, and classic photo-entry tests passed."
