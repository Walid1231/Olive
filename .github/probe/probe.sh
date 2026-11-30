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
APK=app/build/outputs/apk/debug/Olive.apk
adb install -r -g "$APK" > $OUT/install.txt 2>&1
adb shell appops set $PKG POST_NOTIFICATION allow
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb shell pm grant $PKG android.permission.READ_MEDIA_AUDIO
# Storage is mounted a bit after boot
for i in $(seq 1 40); do adb shell "mkdir -p /sdcard/Music && touch /sdcard/Music/.probe" && break; sleep 3; done
adb push OliveTest.wav /data/local/tmp/OliveTest.wav
adb shell cp /data/local/tmp/OliveTest.wav /storage/emulated/0/Music/OliveTest.wav
adb shell ls -la /storage/emulated/0/Music/
adb shell content call --uri content://media --method scan_volume --arg external_primary
sleep 8
adb shell content query --uri content://media/external/audio/media --projection _data:is_music:duration:title:artist > $OUT/mediastore.txt 2>&1
cat $OUT/mediastore.txt
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity
sleep 12; shot 01-start
# Dismiss anything in the way (update dialog etc.), go to the library, play the test file
tap_text "Later" a; sleep 2
tap_text "Library" b
if grep -q "NOT FOUND" <<< "$(tail -1 /tmp/xy 2>/dev/null; [ -z "$(cat /tmp/xy)" ] && echo NOT FOUND)"; then
  read W H <<< "$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1 | tr x ' ')"
  adb shell input tap $((W/2)) $((H*915/1000)); echo "tapped nav centre"
fi
sleep 4; shot 02-library

tap_text "OliveTest" d; sleep 10; shot 03-playing
dumpall playing
adb shell cmd statusbar expand-notifications; sleep 3; shot 04-shade
adb shell cmd statusbar collapse; sleep 1
adb shell locksettings set-pin 1111; sleep 1
adb shell input keyevent 26; sleep 3; adb shell input keyevent 26; sleep 4; shot 05-lockscreen
dumpall locked
adb logcat -d -v time > $OUT/logcat.txt
grep -i -E "waleve|MediaSessionService|MediaNotification|ForegroundService|MediaDataManager|MediaData|media_session|NotificationService|olive_player|Keyguard.*[Mm]edia" $OUT/logcat.txt > $OUT/logcat-filtered.txt
# Key facts straight into the job log too
echo "===== NOTIFICATIONS (olive) ====="; grep -n -A40 "pkg=com.waleve.player" $OUT/notification-playing.txt | head -120
echo "===== MEDIA SESSION (olive) ====="; grep -n -B2 -A30 "com.waleve.player" $OUT/media_session-playing.txt | head -100
echo "===== SERVICES ====="; head -60 $OUT/services-playing.txt
echo "===== LOGCAT ====="; tail -150 $OUT/logcat-filtered.txt
echo done
