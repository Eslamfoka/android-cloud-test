#!/bin/bash
# Live URL test: does a specific TikTok live play signed-out from this egress, and can we capture its audio?
set -u
OUT="${OUT_DIR:-av-results}"
mkdir -p "$OUT"
LIVE_URL="${LIVE_URL:-https://www.tiktok.com/live}"
log() { echo "[$(date +%H:%M:%S)] $*" | tee -a "$OUT/probe.log"; }
find_and_tap() {
  local label="$1"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local coords
  coords=$(python3 - "$label" <<'PY'
import re, sys, html
label = sys.argv[1].lower()
xml = open('/tmp/ui.xml', encoding='utf-8', errors='ignore').read()
for m in re.finditer(r'<node[^>]*>', xml):
    tag = m.group(0)
    text = html.unescape(re.search(r'text="([^"]*)"', tag).group(1)) if re.search(r'text="([^"]*)"', tag) else ''
    desc = html.unescape(re.search(r'content-desc="([^"]*)"', tag).group(1)) if re.search(r'content-desc="([^"]*)"', tag) else ''
    if label in text.lower() or label in desc.lower():
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if b:
            x1,y1,x2,y2 = map(int, b.groups())
            print(f"{(x1+x2)//2} {(y1+y2)//2}")
            break
PY
)
  if [ -n "$coords" ]; then
    log "tap '$label' at $coords"
    adb shell input tap $coords
    return 0
  fi
  log "MISS '$label'"
  return 1
}

log "live url: ${LIVE_URL:0:40}..."
log "== adb root + chrome first-run bypass =="
adb root >/dev/null 2>&1; sleep 2
printf 'chrome --no-first-run --disable-fre' > /tmp/cc.txt
adb push /tmp/cc.txt /data/local/tmp/chrome-command-line >/dev/null 2>&1
adb shell am force-stop com.android.chrome
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "about:blank" >> "$OUT/probe.log" 2>&1
sleep 6
find_and_tap "accept & continue" || true
find_and_tap "no thanks" || true

log "== grant mic permission, launch recorder, consent =="
adb shell pm grant com.nourtube.avrecorder android.permission.RECORD_AUDIO >/dev/null 2>&1
adb shell am start -n com.nourtube.avrecorder/.MainActivity >> "$OUT/probe.log" 2>&1
sleep 5
find_and_tap "start now" || true
sleep 3
adb shell cat /data/data/com.nourtube.avrecorder/files/status.txt | tee -a "$OUT/probe.log" || true

log "== test A: live URL in Chrome =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "$LIVE_URL" >> "$OUT/probe.log" 2>&1
sleep 20
adb exec-out screencap -p > "$OUT/live_chrome1.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml "$OUT/ui_live_chrome.xml" >/dev/null 2>&1
grep -oiE '(log in|sign up|mute|unmute|live[^"]{0,30}|offline|replay)' "$OUT/ui_live_chrome.xml" | sort | uniq -c | sort -rn | head -15 | tee -a "$OUT/probe.log"
find_and_tap "tap to unmute" || find_and_tap "unmute" || true
for i in 1 2 3 4 5 6 7 8 9 10; do adb shell input keyevent KEYCODE_VOLUME_UP; done
sleep 40
adb exec-out screencap -p > "$OUT/live_chrome2.png"

log "== test B: live URL in LivePlayer (WebView, unmuted autoplay) =="
adb shell am start -n com.nourtube.liveplayer/.MainActivity --es url "$LIVE_URL" >> "$OUT/probe.log" 2>&1
sleep 25
adb exec-out screencap -p > "$OUT/live_player1.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml "$OUT/ui_live_player.xml" >/dev/null 2>&1
sleep 35
adb exec-out screencap -p > "$OUT/live_player2.png"

log "== stop recorder, pull files =="
adb shell am startservice -n com.nourtube.avrecorder/.RecService -a com.nourtube.avrecorder.STOP >> "$OUT/probe.log" 2>&1
sleep 3
adb shell cat /data/data/com.nourtube.avrecorder/files/status.txt | tee -a "$OUT/probe.log"
adb pull /data/data/com.nourtube.avrecorder/files/rec.mp4 "$OUT/rec.mp4" >/dev/null 2>&1
adb pull /data/data/com.nourtube.avrecorder/files/audio.pcm "$OUT/audio.pcm" >/dev/null 2>&1
adb pull /data/data/com.nourtube.avrecorder/files/status.txt "$OUT/status.txt" >/dev/null 2>&1

log "== audio decode + per-window stats =="
ffmpeg -y -f s16le -ar 44100 -ac 1 -i "$OUT/audio.pcm" "$OUT/audio.wav" >> "$OUT/ffmpeg.log" 2>&1
ffmpeg -nostdin -y -ss 25 -to 65 -i "$OUT/audio.wav" -af astats=measure_overall=Peak_level+RMS_level:measure_perchannel=none -f null - 2>&1 | grep -E 'Peak level|RMS level' | sed 's/^/[chrome-window] /' | tee -a "$OUT/astats.log"
ffmpeg -nostdin -y -ss 85 -to 140 -i "$OUT/audio.wav" -af astats=measure_overall=Peak_level+RMS_level:measure_perchannel=none -f null - 2>&1 | grep -E 'Peak level|RMS level' | sed 's/^/[liveplayer-window] /' | tee -a "$OUT/astats.log"

log "== mux + sample clip =="
ffmpeg -y -i "$OUT/rec.mp4" -i "$OUT/audio.wav" -c:v copy -c:a aac -b:a 128k -shortest "$OUT/mux.mp4" >> "$OUT/ffmpeg.log" 2>&1 && echo "mux ok" | tee -a "$OUT/probe.log"
log "done"
