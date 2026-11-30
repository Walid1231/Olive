#!/bin/bash
# Installs Olive on the emulator, plays a song, and records what the system shows.
set -x
OUT=probe-out; mkdir -p $OUT
PKG=com.waleve.player
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
tap_text() {  # tap the first UI node whose text or content-desc contains $1
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml $OUT/ui-$2.xml >/dev/null 2>&1
  python3 - "$1" "$OUT/ui-$2.xml" <<'PY' > /tmp/xy
import re, sys, xml.etree.ElementTree as ET
want, path = sys.argv[1].lower(), sys.argv[2]
best = None
for n in ET.parse(path).iter("node"):
    t = (n.get("text") or "") + " " + (n.get("content-desc") or "")
    if want in t.lower():
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        best = ((x1 + x2) // 2, (y1 + y2) // 2); break
print(f"{best[0]} {best[1]}" if best else "")
PY
  read X Y < /tmp/xy || true
  if [ -n "$X" ]; then adb shell input tap $X $Y; echo "tapped $1 at $X $Y"; else echo "NOT FOUND: $1"; fi
}
dumpall() {
  adb shell dumpsys notification --noredact > $OUT/notification-$1.txt 2>&1
  adb shell dumpsys media_session > $OUT/media_session-$1.txt 2>&1
  adb shell dumpsys activity services $PKG > $OUT/services-$1.txt 2>&1
  adb shell dumpsys activity processes $PKG | head -80 > $OUT/process-$1.txt 2>&1
}

adb shell getprop ro.build.version.release > $OUT/android.txt
APK=$(ls app/build/outputs/apk/debug/*x86_64*.apk | head -1)
adb install -r -g "$APK" > $OUT/install.txt 2>&1
adb shell appops set $PKG POST_NOTIFICATION allow
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb shell pm grant $PKG android.permission.READ_MEDIA_AUDIO
adb push OliveTest.wav /sdcard/Music/OliveTest.wav
adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file:///sdcard/Music/OliveTest.wav
sleep 5
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity
sleep 12; shot 01-start
# Dismiss anything in the way (update dialog etc.), go to the library, play the test file
tap_text "Later" a; sleep 2
tap_text "Library" b; sleep 4; shot 02-library
tap_text "Rescan" c; sleep 6
tap_text "OliveTest" d; sleep 10; shot 03-playing
dumpall playing
adb shell cmd statusbar expand-notifications; sleep 3; shot 04-shade
adb shell cmd statusbar collapse; sleep 1
adb shell locksettings set-pin 1111; sleep 1
adb shell input keyevent 26; sleep 3; adb shell input keyevent 26; sleep 4; shot 05-lockscreen
dumpall locked
adb logcat -d -v time > $OUT/logcat.txt
grep -i -E "waleve|MediaSessionService|MediaNotification|ForegroundService|MediaDataManager|MediaData|media_session|NotificationService|olive_player|Keyguard.*[Mm]edia" $OUT/logcat.txt > $OUT/logcat-filtered.txt
echo done
