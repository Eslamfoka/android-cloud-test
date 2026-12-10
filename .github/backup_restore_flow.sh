set -x
trap 'adb logcat -d > logcat.txt 2>/dev/null; cp /tmp/ui.xml ui_last.xml 2>/dev/null; true' EXIT
PKG=com.nourtube.app.nourtube2
Q=zzbackup42
mkdir -p shots

dump() { for _d in 1 2 3 4; do adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 && return 0; sleep 2; done; return 1; }
tap() { dump && coords=$(python3 .github/tap_local.py "$1" "$2") && echo "TAP $1 $2 -> $coords" && adb shell input tap $coords && sleep 2; }
has() { dump && python3 .github/tap_local.py "$1" "$2" >/dev/null; }
shot() { adb exec-out screencap -p > "shots/$1.png"; }
fail() { echo "TEST-FAIL: $1"; exit 1; }
launch_app() {
  adb shell am force-stop com.android.chrome
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
  sleep 12
  adb shell am force-stop com.android.chrome
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
}
pass_intro() {
  if has exact "Get started"; then tap exact "Get started"; sleep 6; fi
  if has exact "Skip"; then tap exact "Skip"; sleep 8; fi
}
back_home() {
  for attempt in 1 2 3 4 5; do
    if has exact "Nour"; then return 0; fi
    adb shell input keyevent KEYCODE_BACK
    sleep 2
  done
  has exact "Nour"
}
expand_sheet() {
  for _e in 1 2 3; do
    if has exact "$1"; then return 0; fi
    adb shell input swipe 720 1700 720 700
    sleep 2
  done
  has exact "$1"
}
tap_avatar() {
  if tap exact "G"; then return 0; fi
  if tap exact "N"; then return 0; fi
  dump || return 1
  coords=$(python3 - <<'PY'
import re, xml.etree.ElementTree as ET
doc = ET.parse('/tmp/ui.xml')
pts = {}
for n in doc.iter('node'):
    d = n.get('content-desc') or ''
    if d in ('Search', 'Notifications'):
        m = re.findall(r'-?\d+', n.get('bounds'))
        x1, y1, x2, y2 = map(int, m[:4])
        pts[d] = ((x1 + x2) // 2, (y1 + y2) // 2)
if 'Search' in pts and 'Notifications' in pts:
    dx = pts['Search'][0] - pts['Notifications'][0]
    print(f"{pts['Search'][0] + dx} {pts['Search'][1]}")
PY
  )
  [ -n "$coords" ] && echo "TAP avatar fallback -> $coords" && adb shell input tap $coords && sleep 2
}

adb wait-for-device

echo "=== 1. install real build-1080 (arm64, ARM-translated) ==="
adb install app1080.apk || fail "1080 install"
adb shell pm list packages | grep -i nourtube
adb shell dumpsys package $PKG | grep -E "versionCode|versionName" | head -2

launch_app
sleep 20
shot 01_1080_welcome
pass_intro
shot 02_1080_home

echo "=== 2. seed throwaway data: submit a unique search ==="
tap exact "Search" || fail "search icon 1080"
sleep 4
tap class EditText || echo "no EditText node, typing anyway"
adb shell input text "$Q"
sleep 2
shot 03a_1080_typed
has contains "$Q" || fail "query was not typed into the search field"
adb shell input keyevent 66
sleep 12
shot 03_1080_after_submit
back_home || fail "could not get back home after submit"
tap exact "Search" || fail "reopen search 1080"
sleep 4
shot 04_1080_recent_row
has contains "$Q" || fail "search was not recorded in 1080 history"
back_home || fail "back home after history check"

echo "=== 3. Backup my data on 1080 ==="
tap_avatar || fail "open account sheet 1080"
sleep 3
shot 05_1080_sheet
expand_sheet "Backup my data"
tap exact "Backup my data" || fail "backup row 1080"
sleep 10
shot 06_1080_backup_snackbar
adb shell ls /sdcard/Download/ | tr -d '\r' | tee downloads_1080.txt
ZIP=$(grep '^NourTube-backup-.*\.zip$' downloads_1080.txt | head -1)
[ -n "$ZIP" ] || fail "no backup zip in Downloads after Backup my data"
adb pull "/sdcard/Download/$ZIP" backup.zip || fail "pull backup zip"
unzip -l backup.zip | tee zip_listing.txt
grep -q 'library\.preferences_pb' zip_listing.txt || fail "library datastore missing from backup"
if grep -q 'iptv_credentials' zip_listing.txt; then fail "IPTV credentials leaked into backup"; else echo "OK: credentials excluded"; fi

echo "=== 4. uninstall 1080, backup must survive ==="
adb uninstall $PKG || fail "uninstall 1080"
sleep 3
adb shell ls /sdcard/Download/ | tr -d '\r' | tee downloads_after_uninstall.txt
grep -q "$ZIP" downloads_after_uninstall.txt || fail "backup zip did NOT survive uninstall"
echo "OK: $ZIP survived uninstall"

echo "=== 5. install RC, prove fresh state ==="
adb install rc.apk || fail "RC install"
adb shell pm list packages | grep -i nourtube
adb shell dumpsys package $PKG | grep -E "versionCode|versionName" | head -2
launch_app
sleep 15
shot 07_rc_fresh
pass_intro
tap exact "Search" || fail "search icon RC"
sleep 4
shot 08_rc_search_before_restore
if has contains "$Q"; then fail "RC fresh install already had the 1080 query (test invalid)"; else echo "OK: fresh RC has no history"; fi
back_home || fail "back home on RC"

echo "=== 6. Restore from backup on RC ==="
tap_avatar || fail "open account sheet RC"
sleep 3
shot 09_rc_sheet
expand_sheet "Restore from backup"
tap exact "Restore from backup" || fail "restore row RC"
sleep 6
shot 10_picker
if ! tap tcontains "NourTube-backup-"; then
  echo "not in Recent, trying Downloads root"
  tap exact "Show roots" || tap contains "Show roots" || true
  sleep 3
  shot 10b_picker_roots
  tap exact "Downloads" || true
  sleep 3
  shot 10c_picker_downloads
  tap tcontains "NourTube-backup-" || fail "backup zip not found in picker"
fi
for attempt in 1 2 3 4 5; do
  sleep 4
  if has exact "RECENT FILES"; then
    echo "picker still open after attempt $attempt, escalating"
    case $attempt in
      1) tap tcontains "NourTube-backup-" || true ;;
      2) adb shell input tap 205 815 ;;  # row's left icon
      3) adb shell input keyevent 20; sleep 1; adb shell input keyevent 23 ;;  # dpad down + center
      4) adb shell input keyevent 23 ;;  # dpad center again
      5) tap tcontains "NourTube-backup-" || true ;;
    esac
  else
    echo "picker closed after attempt $attempt"
    break
  fi
done
if has exact "RECENT FILES"; then fail "picker would not confirm the file pick"; fi
sleep 8
shot 11_after_restore
if has contains "Restored"; then echo "OK: restore snackbar visible"; else echo "WARN: restore snackbar not captured"; fi
launch_app
sleep 15
pass_intro
shot 12_rc_home_after_restore

echo "=== 7. assert the 1080 data is back ==="
tap exact "Search" || fail "search icon after restore"
sleep 4
shot 13_rc_history_restored
has contains "$Q" || fail "history did NOT come back after restore"
echo "TEST-PASS: $Q present after restore - backup/restore carried data across uninstall"
