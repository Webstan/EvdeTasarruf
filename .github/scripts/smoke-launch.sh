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
# Verify the link-first entry path.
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
adb shell uiautomator dump /sdcard/window.xml >/dev/null
adb pull /sdcard/window.xml window.xml >/dev/null
if grep -E 'Yapay zekâ ile ürün ekle|Fotoğrafla ürün ekle' window.xml; then exit 1; fi
tap_text "+ Ürün bağlantısı ekle"
adb shell uiautomator dump /sdcard/link.xml >/dev/null
adb pull /sdcard/link.xml link.xml >/dev/null
grep -F 'Ürün takibe al' link.xml
grep -F 'resource-id="android:id/button1"' link.xml
adb shell input keyevent 4
sleep 1
adb logcat -d -s AndroidRuntime:E > crash.txt
if grep -F "Process: $PACKAGE" crash.txt; then
  cat crash.txt
  exit 1
fi
echo "Android 16 startup, background scheduling and link entry tests passed."
