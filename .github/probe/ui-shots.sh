#!/bin/bash
# Installs Olive on the emulator, plays a song, and records what the system shows.
set -x
OUT=probe-out; mkdir -p $OUT
PKG=com.waleve.player
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
tap_text() {  # tap the first UI node whose text or content-desc contains $1
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml $OUT/ui-$2.xml >/dev/null 2>&1
  python3 - "$1" "$OUT/ui-$2.xml" "$3" <<'PY' > /tmp/xy
import re, sys, xml.etree.ElementTree as ET
want, path = sys.argv[1].lower(), sys.argv[2]
last = len(sys.argv) > 3 and sys.argv[3] == "last"
best = None
for n in ET.parse(path).iter("node"):
    t = (n.get("text") or "") + " " + (n.get("content-desc") or "")
    exact = len(sys.argv) > 3 and sys.argv[3] == "exact"
    if (exact and want == (n.get("text") or "").strip().lower()) or (not exact and want in t.lower()):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        best = ((x1 + x2) // 2, (y1 + y2) // 2)
        if not last: break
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
adb push OliveTest.mp3 /data/local/tmp/OliveTest.mp3
adb shell cp /data/local/tmp/OliveTest.mp3 /storage/emulated/0/Music/OliveTest.mp3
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
# Home's "Songs" chip lists the songs; fall back to the Library tab (just right of centre)
tap_text "Songs" b exact; sleep 4
read W H <<< "$(adb shell wm size | grep -o '[0-9]*x[0-9]*' | tail -1 | tr x ' ')"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml $OUT/ui-c.xml >/dev/null 2>&1
if ! grep -q 'text="Someday"' $OUT/ui-c.xml; then adb shell input tap $((W*57/100)) $((H*895/1000)); echo "tapped library tab"; fi
sleep 4; shot 02-library

tap_text "Someday" d; sleep 8; shot 03-playing
# open Now Playing from the mini player (the last "Probe Artist" on screen)
tap_text "Probe Artist" e last; sleep 6; shot 04-nowplaying
sleep 4; shot 05-nowplaying-later
# lyrics view, then the more menu
tap_text "Lyrics" f last; sleep 5; shot 06-lyrics
tap_text "Hide lyrics" g last; sleep 3
tap_text "More options" h last; sleep 2; shot 07-more
adb shell input keyevent 4; sleep 2
# pause: the controls in the paused state
tap_text "Pause" i last; sleep 3; shot 08-paused
adb logcat -d -v time > $OUT/logcat.txt
grep -E "FATAL|AndroidRuntime|waleve" $OUT/logcat.txt | tail -80 > $OUT/logcat-filtered.txt
echo "===== CRASHES ====="; grep -A20 "FATAL EXCEPTION" $OUT/logcat.txt | head -60
echo done
