#!/usr/bin/env bash
# Interprets the agent's action script (actions.txt), one command per line. Output goes to out/.
# Commands: launch | wait N | shot NAME | tap X Y | swipe X1 Y1 X2 Y2 | text WORDS | key NAME
#           record SECONDS NAME | shell CMD... | back | home | ui NAME (dump the view tree as text)
set -u
PKG="$1"; mkdir -p out
log() { echo "[$(date +%T)] $*" | tee -a out/steps.log; }
while IFS= read -r line <&3 || [ -n "$line" ]; do
  line="${line%%#*}"; set -- $line; [ $# -eq 0 ] && continue
  cmd="$1"; shift
  log "> $cmd $*"
  case "$cmd" in
    launch) adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 ;;
    wait) sleep "$1" ;;
    shot) adb exec-out screencap -p > "out/$1.png" ;;
    tap) adb shell input tap "$1" "$2" ;;
    swipe) adb shell input swipe "$1" "$2" "$3" "$4" 300 ;;
    text) adb shell input text "$(echo "$*" | sed 's/ /%s/g')" ;;
    key) adb shell input keyevent "$1" ;;
    back) adb shell input keyevent KEYCODE_BACK ;;
    home) adb shell input keyevent KEYCODE_HOME ;;
    record) adb shell screenrecord --time-limit "$1" /sdcard/rec.mp4; adb pull /sdcard/rec.mp4 "out/$2.mp4" >/dev/null 2>&1 ;;
    ui) adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "out/$1.xml" >/dev/null 2>&1 ;;
    taptext) adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1; adb pull /sdcard/t.xml /tmp/t.xml >/dev/null 2>&1
      xy=$(python3 - "$*" <<'PY'
import re,sys
q=sys.argv[1].lower();s=open('/tmp/t.xml',encoding='utf8').read()
ms=list(re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s))
for exact in (True,False):
    hit=None
    for m in ms:
        t,d=m.group(1).lower(),m.group(2).lower()
        if (q==t or q==d) if exact else (q in t or q in d):
            hit=m;break
    if hit:
        a=list(map(int,hit.groups()[2:]));print((a[0]+a[2])//2,(a[1]+a[3])//2);break
PY
)
      if [ -n "$xy" ]; then log "  taptext hit"; adb shell input tap $xy; else log "  taptext MISS: $*"; fi ;;
    tapfirst) adb shell uiautomator dump /sdcard/t.xml >/dev/null 2>&1; adb pull /sdcard/t.xml /tmp/t.xml >/dev/null 2>&1
      xy=$(python3 - "$*" <<'PY'
import re,sys
q=sys.argv[1].lower();s=open('/tmp/t.xml',encoding='utf8').read()
ms=list(re.finditer(r'<node[^>]*?class="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s))
for m in ms:
    if q in m.group(1).lower():
        a=list(map(int,m.groups()[1:]));print((a[0]+a[2])//2,(a[1]+a[3])//2);break
PY
)
      if [ -n "$xy" ]; then log "  tapfirst hit"; adb shell input tap $xy; else log "  tapfirst MISS: $*"; fi ;;
    rotate) adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation "$1" ;;
    typeuser) adb shell input text "$(printf '%s' "${IPTV_USER:-}" | sed 's/ /%s/g')" ;;
    typepass) adb shell input text "$(printf '%s' "${IPTV_PASS:-}" | sed 's/ /%s/g')" ;;
    typeurl) adb shell input text "$(printf '%s' "${PORTAL_URL:-}" | sed 's/ /%s/g')" ;;
    pullall) mkdir -p out/files; for f in $(adb shell "find /sdcard/Download /sdcard/Movies /sdcard/Music /sdcard/Android/data/com.nourtube.app.nourtube2/files -type f \( -name '*.mp4' -o -name '*.m4a' -o -name '*.mp3' -o -name '*.webm' -o -name '*.mkv' -o -name '*.opus' \) 2>/dev/null" | tr -d '\r'); do adb pull "$f" out/files/ >/dev/null 2>&1; echo "pulled $f" >> out/shell.log; done ;;
    install) mkdir -p /tmp/dl; gh release download "$1" -p "$2" -R Eslamfoka/android-cloud-test -D /tmp/dl --clobber >> out/shell.log 2>&1; adb install -r "/tmp/dl/$2" >> out/shell.log 2>&1 ;;
    shell) adb shell "$@" >> out/shell.log 2>&1 ;;
    *) log "unknown command: $cmd" ;;
  esac
done 3< actions.txt
adb logcat -d > out/logcat.txt
# scrub secrets from every output file (text and xml), never leave credentials in artifacts
for sec in "${IPTV_USER:-}" "${IPTV_PASS:-}" "${PORTAL_URL:-}" "${PORTAL_URL#*://}"; do
  [ -n "$sec" ] && grep -rlaF -- "$sec" out 2>/dev/null | while read -r f; do python3 - "$f" "$sec" <<'PY'
import sys
p,s=sys.argv[1],sys.argv[2].encode()
d=open(p,'rb').read().replace(s,b'***')
open(p,'wb').write(d)
PY
  done
done
if grep -q "FATAL EXCEPTION" out/logcat.txt; then echo "crash: FATAL EXCEPTION found" | tee -a out/steps.log; grep -A12 "FATAL EXCEPTION" out/logcat.txt | head -40 > out/crash.txt; fi
