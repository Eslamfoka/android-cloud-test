#!/usr/bin/env bash
# AV validation round 6: recorder app (MediaProjection + AudioPlaybackCapture) vs
# tiktok.com playback with Chrome first-run properly bypassed; TikTok LIVE check;
# YouTube live URL via NourTube2's own paste-link player (same-wall question).
set -u
OUT=out/av; mkdir -p "$OUT"
log() { echo "[$(date +%T)] $*" | tee -a "$OUT/probe.log"; }
PKG=com.nourtube.avrecorder

find_and_tap() { # $1 = case-insensitive substring
  adb shell uiautomator dump /sdcard/f.xml >/dev/null 2>&1
  xy=$(adb exec-out cat /sdcard/f.xml 2>/dev/null | python3 -c "
import re,sys
q='''$1'''.lower();s=sys.stdin.read().replace('&amp;','&')
ms=list(re.finditer(r'<node[^>]*?text=\"([^\"]*)\"[^>]*?bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',s))
for m in ms:
    if q in m.group(1).lower():
        a=list(map(int,m.groups()[1:]));print((a[0]+a[2])//2,(a[1]+a[3])//2);break
")
  if [ -n "$xy" ]; then log "tap '$1' at $xy"; adb shell input tap $xy; return 0; fi
  log "MISS '$1'"; return 1
}

log "== adb root + chrome first-run bypass =="
adb root >/dev/null 2>&1; sleep 2; adb wait-for-device
adb shell "printf 'chrome --no-first-run --disable-fre --disable-features=FirstRunExperience\n' > /data/local/tmp/chrome-command-line; chmod 644 /data/local/tmp/chrome-command-line" 2>&1 | tee -a "$OUT/probe.log"
adb shell am force-stop com.android.chrome
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "about:blank" >> "$OUT/probe.log" 2>&1
sleep 6
find_and_tap "accept & continue" || true
find_and_tap "no thanks" || true
adb shell uiautomator dump /sdcard/c2.xml >/dev/null 2>&1
if adb exec-out cat /sdcard/c2.xml 2>/dev/null | grep -q 'Welcome to Chrome'; then
  log "chrome welcome still up, coordinate-tapping Accept"
  adb shell input tap 668 2273; sleep 3
fi

log "== grant mic permission, launch recorder, consent =="
adb shell pm grant $PKG android.permission.RECORD_AUDIO 2>&1 | tee -a "$OUT/probe.log"
adb shell am start -n $PKG/.MainActivity >> "$OUT/probe.log" 2>&1
sleep 5
find_and_tap "start now" || { adb shell input tap 1080 1400; log "consent fallback tap"; }
sleep 3
adb root >/dev/null 2>&1; sleep 2; adb wait-for-device
adb shell cat /data/data/$PKG/files/status.txt 2>&1 | tee -a "$OUT/probe.log"

log "== cross-app tone test (toneplayer, separate uid) =="
adb shell am start -n com.nourtube.toneplayer/.MainActivity >> "$OUT/probe.log" 2>&1
sleep 48
adb exec-out screencap -p > "$OUT/crossapp_tone.png"
adb shell dumpsys audio | grep -iE 'stream music|device|muted' | head -6 | tee -a "$OUT/probe.log"

log "== in-app AudioTrack tone (deterministic playback test) =="
adb shell am startservice -n com.nourtube.avrecorder/.RecService -a com.nourtube.avrecorder.TONE --ei secs 25 >> "$OUT/probe.log" 2>&1
sleep 27
adb shell cat /data/data/com.nourtube.avrecorder/files/status.txt | tee -a "$OUT/probe.log"

log "== controlled tone via Chrome HTML page (host HTTP 10.0.2.2) =="
mkdir -p /tmp/tone
ffmpeg -y -f lavfi -i "sine=frequency=880:duration=60" -b:a 128k /tmp/tone/tone.mp3 >> "$OUT/ffmpeg.log" 2>&1
printf '%s' '<!doctype html><html><body style="margin:0"><button id="b" style="width:100vw;height:100vh;font-size:80px" onclick="var a=new Audio('"'"'tone.mp3'"'"');a.play();document.getElementById('"'"'b'"'"').innerText='"'"'PLAYING'"'"'">PLAY</button></body></html>' > /tmp/tone/tone.html
( cd /tmp/tone && python3 -m http.server 8765 >/dev/null 2>&1 & )
sleep 2
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "http://10.0.2.2:8765/tone.html" >> "$OUT/probe.log" 2>&1
sleep 8
for i in 1 2 3 4 5 6 7 8 9 10; do adb shell input keyevent KEYCODE_VOLUME_UP; done
adb shell input tap 540 960
sleep 18
adb exec-out screencap -p > "$OUT/tone_play.png"
adb shell dumpsys media_session | grep -iE 'package=|state=|active=' | head -12 | tee -a "$OUT/probe.log"
pkill -f "http.server 8765" || true

log "== tiktok signed-out playback =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "https://www.tiktok.com/foryou" >> "$OUT/probe.log" 2>&1
sleep 16
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui_tiktok_pre.xml" >/dev/null 2>&1
find_and_tap "not now" || true
for i in 1 2 3 4 5 6; do adb shell input keyevent KEYCODE_VOLUME_UP; done
adb exec-out screencap -p > "$OUT/tiktok_pre.png"
adb shell input tap 720 1200
sleep 5
adb exec-out screencap -p > "$OUT/tiktok_post.png"
adb shell dumpsys media_session 2>/dev/null | head -15 | tee -a "$OUT/probe.log"
adb shell dumpsys audio | grep -iE 'muted|current' | head -6 | tee -a "$OUT/probe.log"

log "== recording 40s of tiktok =="
find_and_tap "unmute" || true
sleep 40

log "== tiktok LIVE signed-out test =="
adb shell am start -a android.intent.action.VIEW -p com.android.chrome -d "https://www.tiktok.com/live" >> "$OUT/probe.log" 2>&1
sleep 14
adb exec-out screencap -p > "$OUT/tiktok_live.png"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/ui_tiktok_live.xml" >/dev/null 2>&1

log "== stop recorder, pull files =="
adb shell am startservice -n $PKG/.RecService -a $PKG.STOP >> "$OUT/probe.log" 2>&1
sleep 4
adb root >/dev/null 2>&1; sleep 2
adb pull /data/data/$PKG/files/status.txt "$OUT/status.txt" >/dev/null 2>&1
adb pull /data/data/$PKG/files/rec.mp4 "$OUT/rec.mp4" >/dev/null 2>&1
adb pull /data/data/$PKG/files/audio.pcm "$OUT/audio.pcm" >/dev/null 2>&1
cat "$OUT/status.txt" 2>/dev/null | tee -a "$OUT/probe.log"

log "== audio decode + stats (proof of non-silence) =="
ffmpeg -y -t 60 -i "$OUT/audio.wav" -af astats=measure_overall=Peak_level+RMS_level:measure_perchannel=none -f null - 2>&1 | grep -E "Peak level|RMS level" | sed "s/^/[first60s] /" | tee -a "$OUT/astats.log"
ffmpeg -y -t 40 -i "$OUT/audio.wav" -af astats=measure_overall=Peak_level+RMS_level:measure_perchannel=none -f null - 2>&1 | grep -E "Peak level|RMS level" | sed "s/^/[first40s] /" | tee -a "$OUT/astats.log"
if [ -s "$OUT/audio.pcm" ]; then
  ffmpeg -y -f s16le -ar 44100 -ac 2 -i "$OUT/audio.pcm" "$OUT/audio.wav" > "$OUT/ffmpeg.log" 2>&1
  ffmpeg -i "$OUT/audio.wav" -af astats=metadata=0 -f null - 2> "$OUT/astats.log"
  grep -E 'RMS level dB|Peak level dB' "$OUT/astats.log" | head -4 | tee -a "$OUT/probe.log"
else
  log "NO audio.pcm captured"
fi

log "== mux + sample clip =="
if [ -s "$OUT/rec.mp4" ] && [ -s "$OUT/audio.wav" ]; then
  ffmpeg -y -i "$OUT/rec.mp4" -i "$OUT/audio.wav" -c:v copy -c:a aac -shortest "$OUT/mux.mp4" >> "$OUT/ffmpeg.log" 2>&1 && log "mux ok" || log "mux FAILED"
  ffmpeg -y -ss 00:00:35 -t 25 -i "$OUT/mux.mp4" -c:v libx264 -b:v 1500k -c:a aac -b:a 96k "$OUT/sample.mp4" >> "$OUT/ffmpeg.log" 2>&1 && log "sample ok" || log "sample FAILED"
  ffprobe -v error -show_entries format=duration,size "$OUT/mux.mp4" 2>&1 | tee -a "$OUT/probe.log"
fi
ls -la "$OUT" | tee -a "$OUT/probe.log"
