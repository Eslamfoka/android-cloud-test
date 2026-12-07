#!/usr/bin/env bash
# AV feasibility probe: can this emulator route produce usable screen+audio recordings,
# and can streaming pages play signed-out from this egress?
# Writes everything to out/av/ (uploaded with the run artifact).
set -u
OUT=out/av; mkdir -p "$OUT"
log() { echo "[$(date +%T)] $*" | tee -a "$OUT/probe.log"; }

log "== host audio state =="
(pactl info; echo ---; pactl list short sinks; echo ---; pactl list short sources) > "$OUT/pactl.txt" 2>&1
head -12 "$OUT/pactl.txt" | tee -a "$OUT/probe.log"

log "== device audio state =="
adb shell dumpsys audio > "$OUT/dumpsys-audio.txt" 2>&1
grep -m4 -i 'stream\|device' "$OUT/dumpsys-audio.txt" | tee -a "$OUT/probe.log"

MON=emuaudio.monitor
pactl list short sources | grep -q "$MON" || MON=$(pactl list short sources | awk 'NR==1{print $2}')
log "recording from source: $MON"

log "== adb root + chrome first-run bypass via command-line file =="
adb root >/dev/null 2>&1; sleep 2; adb wait-for-device
adb shell "printf 'chrome --no-first-run --disable-fre --disable-features=FirstRunExperience\n' > /data/local/tmp/chrome-command-line; chmod 644 /data/local/tmp/chrome-command-line" 2>&1 | tee -a "$OUT/probe.log"
adb shell am force-stop com.android.chrome

chrome_accept() {
  for label in "Accept & continue" "Use without an account" "No thanks"; do
    adb shell uiautomator dump /sdcard/c.xml >/dev/null 2>&1
    xy=$(adb exec-out cat /sdcard/c.xml 2>/dev/null | python3 -c "
import re,sys
q='''$label'''.lower();s=sys.stdin.read().replace('&amp;','&')
ms=list(re.finditer(r'<node[^>]*?text=\"([^\"]*)\"[^>]*?bounds=\"\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]\"',s))
for m in ms:
    if m.group(1).lower()==q:
        a=list(map(int,m.groups()[1:]));print((a[0]+a[2])//2,(a[1]+a[3])//2);break
")
    if [ -n "$xy" ]; then log "chrome setup: tapped '$label' at $xy"; adb shell input tap $xy; sleep 3; fi
  done
}

log "== chrome first-run acceptance =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "about:blank" >> "$OUT/probe.log" 2>&1
sleep 6
chrome_accept
# last-resort coordinate tap for the Accept button (668,2273 on Nexus 6 1440x2560)
adb shell uiautomator dump /sdcard/c2.xml >/dev/null 2>&1
if adb exec-out cat /sdcard/c2.xml 2>/dev/null | grep -q 'Welcome to Chrome'; then
  log "chrome setup: welcome still up, coordinate-tapping Accept"
  adb shell input tap 668 2273; sleep 3
fi

log "== start ffmpeg audio capture (110s) =="
ffmpeg -y -f pulse -i "$MON" -t 140 "$OUT/audio.wav" > "$OUT/ffmpeg-audio.log" 2>&1 &
FFPID=$!

log "== start screenrecord (90s cap; screenrecord hard limit is 180s) =="
adb shell screenrecord --time-limit 130 /sdcard/av.mp4 &
SRPID=$!
sleep 3

log "== play sample mp4 with guaranteed audio (W3C sintel trailer) in Chrome =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "https://media.w3.org/2010/05/sintel/trailer.mp4" >> "$OUT/probe.log" 2>&1
sleep 12
for i in 1 2 3 4 5 6 7 8 9 10; do adb shell input keyevent KEYCODE_VOLUME_UP; done
adb shell input tap 720 1100   # play tap on the HTML5 player
sleep 8
adb shell input tap 720 1100
sleep 8
log "== sink-inputs while sample plays (is emulator audio routed to PA?) =="
pactl list short sink-inputs | tee "$OUT/sink-inputs.txt" | tee -a "$OUT/probe.log"
[ -s "$OUT/sink-inputs.txt" ] || echo "(no sink-inputs)" | tee -a "$OUT/probe.log"
adb shell dumpsys audio | grep -iB1 -A3 'music' | head -12 | tee -a "$OUT/probe.log"
sleep 5
adb exec-out screencap -p > "$OUT/midplay.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui_midplay.xml" >/dev/null 2>&1
log "mid-play screenshot taken"

sleep 10
log "== tiktok signed-out playback test =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "https://www.tiktok.com/foryou" >> "$OUT/probe.log" 2>&1
sleep 14
adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1
xy=$(adb exec-out cat /sdcard/t.xml 2>/dev/null | python3 -c "
import re,sys
s=sys.stdin.read().replace('&amp;','&')
ms=list(re.finditer(r'<node[^>]*?text=\"([^\"]*)\"[^>]*?bounds=\"\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]\"',s))
for m in ms:
    if m.group(1).lower() in ('not now','close'):
        a=list(map(int,m.groups()[1:]));print((a[0]+a[2])//2,(a[1]+a[3])//2);break
")
[ -n "$xy" ] && { log "tiktok: dismissed popup at $xy"; adb shell input tap $xy; sleep 3; }
for i in 1 2 3 4 5; do adb shell input keyevent KEYCODE_VOLUME_UP; done
adb shell input tap 720 1200   # tap player: play/unmute
sleep 12
log "== sink-inputs while tiktok plays =="
pactl list short sink-inputs | tee "$OUT/sink-inputs2.txt" | tee -a "$OUT/probe.log"
[ -s "$OUT/sink-inputs2.txt" ] || echo "(no sink-inputs)" | tee -a "$OUT/probe.log"
adb exec-out screencap -p > "$OUT/tiktok.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui_tiktok.xml" >/dev/null 2>&1
log "tiktok screenshot taken"

wait $FFPID 2>/dev/null
wait $SRPID 2>/dev/null
sleep 2
adb pull /sdcard/av.mp4 "$OUT/screen.mp4" >/dev/null 2>&1

log "== audio stats (is it silence?) =="
ffmpeg -i "$OUT/audio.wav" -af astats=metadata=0 -f null - 2> "$OUT/astats.log"
grep -E 'RMS level|Peak level|Flat factor' "$OUT/astats.log" | head -6 | tee -a "$OUT/probe.log"

log "== screen video info =="
ffprobe -v error -show_entries format=duration,size -show_entries stream=codec_name,width,height "$OUT/screen.mp4" > "$OUT/ffprobe-screen.txt" 2>&1 || ffprobe -v error "$OUT/screen.mp4" > "$OUT/ffprobe-screen.txt" 2>&1
cat "$OUT/ffprobe-screen.txt" | tee -a "$OUT/probe.log"

log "== mux screen+audio =="
ffmpeg -y -i "$OUT/screen.mp4" -i "$OUT/audio.wav" -c:v copy -c:a aac -shortest "$OUT/mux.mp4" >> "$OUT/ffmpeg-audio.log" 2>&1 \
  && log "mux ok" || log "mux FAILED"

ls -la "$OUT" | tee -a "$OUT/probe.log"
