#!/bin/bash
# Private live capture test: media stays on the ephemeral runner; only logs, frames, stats and transcript text leave.
set -u
OUT="${OUT_DIR:-av-results}"
mkdir -p "$OUT"
OUT="$(cd "$OUT" && pwd)"
CAP=/tmp/livecap
mkdir -p "$CAP"
LIVE_URL="${LIVE_URL:?missing}"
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

log "target live: ${LIVE_URL:0:50}"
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

log "== test A: LivePlayer WebView (unmuted autoplay) =="
adb shell am start -n com.nourtube.liveplayer/.MainActivity --es url "$LIVE_URL" >> "$OUT/probe.log" 2>&1
sleep 25
adb exec-out screencap -p > "$OUT/A_player_early.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml "$OUT/ui_A.xml" >/dev/null 2>&1
grep -oiE '(log in|sign up|unmute|mute|offline|replay|ended)' "$OUT/ui_A.xml" | sort | uniq -c | sort -rn | head -8 | sed 's/^/[A-keywords] /' | tee -a "$OUT/probe.log"
sleep 50
adb exec-out screencap -p > "$OUT/A_player_late.png"

log "== test B: Chrome =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "$LIVE_URL" >> "$OUT/probe.log" 2>&1
sleep 25
adb exec-out screencap -p > "$OUT/B_chrome_early.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
adb pull /sdcard/ui.xml "$OUT/ui_B.xml" >/dev/null 2>&1
grep -oiE '(log in|sign up|unmute|mute|offline|replay|ended)' "$OUT/ui_B.xml" | sort | uniq -c | sort -rn | head -8 | sed 's/^/[B-keywords] /' | tee -a "$OUT/probe.log"
find_and_tap "tap to unmute" || find_and_tap "unmute" || true
for i in 1 2 3 4 5 6 7 8 9 10; do adb shell input keyevent KEYCODE_VOLUME_UP; done
sleep 50
adb exec-out screencap -p > "$OUT/B_chrome_late.png"

log "== stop recorder, pull media to runner-local $CAP (never uploaded) =="
adb shell am startservice -n com.nourtube.avrecorder/.RecService -a com.nourtube.avrecorder.STOP >> "$OUT/probe.log" 2>&1
sleep 3
adb shell cat /data/data/com.nourtube.avrecorder/files/status.txt | tee "$OUT/status.txt" | tee -a "$OUT/probe.log"
adb pull /data/data/com.nourtube.avrecorder/files/rec.mp4 "$CAP/rec.mp4" >/dev/null 2>&1
adb pull /data/data/com.nourtube.avrecorder/files/audio.pcm "$CAP/audio.pcm" >/dev/null 2>&1
ls -la "$CAP" | tee -a "$OUT/probe.log"

log "== per-window audio stats (text only) =="
ffmpeg -y -f s16le -ar 44100 -ac 1 -i "$CAP/audio.pcm" "$CAP/audio.wav" >> "$OUT/ffmpeg.log" 2>&1
ffmpeg -nostdin -y -ss 20 -to 80 -i "$CAP/audio.wav" -af astats=measure_overall=Peak_level+RMS_level:measure_perchannel=none -f null - 2>&1 | grep -E 'Peak level|RMS level' | sed 's/^/[A-liveplayer] /' | tee -a "$OUT/astats.log"
ffmpeg -nostdin -y -ss 95 -to 155 -i "$CAP/audio.wav" -af astats=measure_overall=Peak_level+RMS_level:measure_perchannel=none -f null - 2>&1 | grep -E 'Peak level|RMS level' | sed 's/^/[B-chrome] /' | tee -a "$OUT/astats.log"

log "== on-runner transcription (whisper.cpp, media never leaves runner) =="
cd /tmp
git clone --depth 1 https://github.com/ggerganov/whisper.cpp >> "$OLDPWD/$OUT/ffmpeg.log" 2>&1 || log "whisper clone FAILED"
if [ -d /tmp/whisper.cpp ]; then
  cd /tmp/whisper.cpp
  ( cmake -B build >> "$OLDPWD/$OUT/ffmpeg.log" 2>&1 && cmake --build build -j2 --config Release --target whisper-cli >> "$OLDPWD/$OUT/ffmpeg.log" 2>&1 ) || log "whisper build FAILED"
  bash ./models/download-ggml-model.sh base >> "$OLDPWD/$OUT/ffmpeg.log" 2>&1 || log "model download FAILED"
  ffmpeg -y -i "$CAP/audio.wav" -ar 16000 -ac 1 "$CAP/audio16k.wav" >> "$OLDPWD/$OUT/ffmpeg.log" 2>&1
  if [ -f /tmp/whisper.cpp/build/bin/whisper-cli ] && [ -f /tmp/whisper.cpp/models/ggml-base.bin ]; then
    /tmp/whisper.cpp/build/bin/whisper-cli -m /tmp/whisper.cpp/models/ggml-base.bin -f "$CAP/audio16k.wav" -l auto -otxt -of "$OLDPWD/$OUT/transcript" >> "$OLDPWD/$OUT/ffmpeg.log" 2>&1 && echo "transcribe ok" | tee -a "$OLDPWD/$OUT/probe.log"
  else
    log "whisper-cli or model missing, transcription skipped"
  fi
  cd "$OLDPWD"
fi

log "== purge media from runner =="
rm -f "$CAP"/rec.mp4 "$CAP"/audio.pcm "$CAP"/audio.wav "$CAP"/audio16k.wav
ls -la "$CAP" | tee -a "$OUT/probe.log"
log "done"
