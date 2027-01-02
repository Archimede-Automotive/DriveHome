#!/usr/bin/env bash
set -euo pipefail
apk="$1"
pkg=com.archimede.drivehome
evidence="visual-evidence/${VISUAL_ATTEMPT:-single}"
mkdir -p "$evidence"
rm -f "$evidence/transport-lost" "$evidence/complete"
serial="${ANDROID_SERIAL:-emulator-5554}"
phase=setup
adb_limit() {
  local limit="$1"; shift
  timeout --kill-after=5s "$limit" adb -s "$serial" "$@"
}
adb() { adb_limit 35s "$@"; }
on_exit() {
  local rc=$?
  trap - EXIT
  if [[ "$rc" == 0 ]]; then return; fi
  set +e
  echo "::error::Visual test failed at phase=$phase rc=$rc"
  local state
  state=$(adb_limit 8s get-state 2>&1)
  printf 'ADB state: %s\n' "$state"
  # A failed assertion is never an infrastructure retry. Only a genuinely
  # unavailable ADB transport before geometric assertions permits one fresh AVD.
  if [[ "$phase" != geometry && "$phase" != application_anr && "$state" != device ]]; then
    printf '%s\n' "$state" > "$evidence/transport-lost"
  fi
  timeout 8s adb devices -l || true
  free -m || true
  ps -eo pid,comm,rss --sort=-rss | head -n 12 || true
  if [[ -r /sys/fs/cgroup/memory.events ]]; then cat /sys/fs/cgroup/memory.events; fi
  timeout 8s sudo -n dmesg 2>/dev/null | grep -Ei 'oom|out of memory|killed process|segfault|qemu|emulator' | tail -n 20 || true
  if [[ "$state" == device ]]; then
    adb_limit 10s shell dumpsys activity activities > "$evidence/failure-activities.txt" 2>&1 || true
    adb_limit 10s shell dumpsys window windows > "$evidence/failure-windows.txt" 2>&1 || true
    adb_limit 10s logcat -d -t 200 -s AndroidRuntime ActivityManager > "$evidence/failure-runtime.txt" 2>&1 || true
  fi
  exit "$rc"
}
trap on_exit EXIT
# Boot completion alone does not establish that package/window services are ready.
boot_ready=0
for attempt in 1 2 3 4 5 6; do
  if [[ "$(adb_limit 8s shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == 1 ]] &&
     adb_limit 8s shell cmd package list packages android >/dev/null 2>&1; then
    boot_ready=1; break
  fi
  sleep 3
done
[[ "$boot_ready" == 1 ]]
adb_limit 120s install -r "$apk"
adb shell input keyevent 82
# This is a disposable CI emulator. Make DriveHome the Home activity before
# changing the display configuration, so the stock launcher cannot cover it.
adb shell cmd package set-home-activity --user 0 "$pkg/.MainActivity"
adb shell am force-stop --user 0 com.google.android.apps.nexuslauncher
adb shell am force-stop --user 0 com.android.launcher3
## Avoid launching the app before the test viewport and fixture preferences are set.
adb shell settings put system accelerometer_rotation 0
adb shell settings put system font_scale 1.0
# Disposable emulator only: complete the standard first-use fullscreen onboarding.
adb shell settings --user 0 put secure immersive_mode_confirmations confirmed
[[ "$(adb shell settings --user 0 get secure immersive_mode_confirmations | tr -d '\r')" == confirmed ]]
adb shell cmd locale set-app-locales "$pkg" --user 0 --locales it-IT || true
# Real launchable system app as a local favorite and external audio shortcut.
# No fabricated media session, no account, no location, no changes to signing checks.
component=$(adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER com.android.settings | tr -d '\r' | tail -n 1)
[[ "$component" == com.android.settings/* ]]
# Android ComponentName.flattenToString uses the full class name.
if [[ "$component" == com.android.settings/.* ]]; then component="com.android.settings/com.android.settings${component#com.android.settings/}"; fi
[[ "$component" =~ ^com\.android\.settings/[A-Za-z0-9_.$]+$ ]]
capture() {
  local mode="$1" size="$2" orientation="$3" density="$4" label="$5"
  adb shell am force-stop "$pkg"
  adb shell wm size "$size"
  adb shell wm density "$density"
  adb shell settings put system user_rotation "$orientation"
  printf '<map><string name="theme">%s</string><string name="selected_audio_package">org.oxycblt.auxio</string><set name="public_audio_approvals"><string>org.oxycblt.auxio|%s</string></set><set name="favorites"><string>%s</string></set><boolean name="road_limit_diagnostics" value="true"/></map>' "$mode" "$CI_AUDIO_SIGNER" "$component" | adb shell "run-as $pkg sh -c 'mkdir -p shared_prefs && cat > shared_prefs/drivehome.xml'"
  phase=acquisition
  local hide=false
  if [[ "$label" == nwd-portrait ]]; then hide=true; fi
  # HOME can be started by wm before run-as has written this profile's preferences.
  adb shell am start -S -W -n "$pkg/.MainActivity" --ez qa_hide_system_bars "$hide"
  local settled_pid=""
  if [[ "$label" != nwd-* ]]; then
    # Wait for the actual post-attribution layout, before any geometry sample.
    # Never select a sample based on its geometry or repeat a failed assertion.
    local ready=0 tick
    for tick in {1..30}; do
      settled_pid=$(adb_limit 8s shell pidof "$pkg" | tr -d '\r') || settled_pid=""
      if [[ "$settled_pid" =~ ^[0-9]+$ ]]; then
        adb_limit 10s logcat -d --pid="$settled_pid" -s DriveHomeLayout:I > "$evidence/$label-ready.txt"
        if grep -Fq 'legacyHomeAfterCredit=true' "$evidence/$label-ready.txt"; then
          echo "Post-attribution layout ready for $label (pid=$settled_pid)"
          ready=1
          break
        fi
      fi
      sleep 1
    done
    [[ "$ready" == 1 ]] || { echo "::error::Missing post-attribution frame for $label"; return 1; }
  fi
  local xml="$evidence/$label.xml"
  local acquired=0
  for attempt in 1 2 3 4 5 6; do
    sleep 5
    adb shell pidof "$pkg" >/dev/null
    [[ "$(adb_limit 8s get-state)" == device ]]
    adb shell rm -f /sdcard/drivehome-ui.xml
    rm -f "$xml"
    if adb_limit 35s shell timeout 25 uiautomator dump /sdcard/drivehome-ui.xml > "$evidence/$label-dump.log" 2>&1 &&
       adb pull /sdcard/drivehome-ui.xml "$xml" >/dev/null 2>&1 &&
       test -s "$xml"; then
      # Acquisition must belong to our actual app. Never accept a system
      # dialog or a launcher screenshot as evidence, and never retry geometry.
      if python3 -c 'import sys,xml.etree.ElementTree as E; nodes=list(E.parse(sys.argv[1]).getroot().iter("node")); sys.exit(0 if nodes and nodes[0].get("package") == sys.argv[2] else 1)' "$xml" "$pkg"; then
        acquired=1
        break
      fi
      cp "$xml" "$evidence/$label-foreign-window.xml"
      python3 - "$xml" <<'PY'
import sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).getroot().iter("node"))
print("Foreign UI nodes:",[(n.get("package"),n.get("resource-id"),n.get("text"),n.get("bounds")) for n in nodes],flush=True)
PY
      # Never accept a foreign window as evidence. Recognize only the standard
      # fullscreen onboarding, and acknowledge its actual button if still shown.
      if [[ "$hide" == true ]]; then
        local confirm_coords
        if confirm_coords=$(python3 - "$xml" <<'PY'
import re,sys,xml.etree.ElementTree as E
nodes=list(E.parse(sys.argv[1]).getroot().iter("node"))
system={"android","com.android.systemui"}
if not nodes or nodes[0].get("package") not in system:sys.exit(1)
text=" ".join(n.get("text","") for n in nodes).casefold()
known=any(n.get("resource-id","").endswith(":id/immersive_mode_cling") for n in nodes) or ("viewing full screen" in text and "swipe" in text) or ("schermo intero" in text and "scorri" in text)
if not known:sys.exit(1)
buttons=[n for n in nodes if n.get("package") in system and n.get("resource-id") in ("android:id/ok","com.android.systemui:id/ok") and n.get("clickable")=="true"]
if len(buttons)!=1:sys.exit(1)
b=tuple(map(int,re.findall(r"-?\d+",buttons[0].get("bounds",""))))
if len(b)!=4 or b[2]<=b[0] or b[3]<=b[1]:sys.exit(1)
print((b[0]+b[2])//2,(b[1]+b[3])//2)
PY
); then
          echo "Acknowledging recognized Android fullscreen tutorial (emulator only)"
          adb shell input tap $confirm_coords
          sleep 2
          continue
        fi
      fi
      echo "Foreign window captured; checking for stock launcher ANR"
      # Only dismiss the exact known stock-launcher failure, not DriveHome ANRs.
      if grep -Fq "Pixel Launcher isn" "$xml" && grep -Fq 'resource-id="android:id/aerr_close"' "$xml"; then
        adb shell am force-stop --user 0 com.google.android.apps.nexuslauncher
      elif grep -Fq 'resource-id="android:id/aerr_close"' "$xml"; then
        echo "::error::Unexpected ANR window; not an accepted visual result"
        phase=application_anr
        return 1
      fi
      adb shell am start -W -n "$pkg/.MainActivity" --ez qa_hide_system_bars "$hide"
    fi
    echo "DriveHome UI tree not ready ($label, attempt $attempt/6)"
  done
  adb exec-out screencap -p > "$evidence/$label.png"
  test -s "$evidence/$label.png"
  if [[ "$acquired" != 1 ]]; then
    adb shell dumpsys activity activities > "$evidence/$label-activities.txt"
    adb shell dumpsys window windows > "$evidence/$label-windows.txt"
    adb logcat -d -s AndroidRuntime ActivityManager > "$evidence/$label-runtime.txt"
    grep -E 'mCurrentFocus|mFocusedApp|ImmersiveModeConfirmation|immersive' "$evidence/$label-windows.txt" | head -n 40 || true
    echo "::error::Unable to acquire a fresh DriveHome UI tree"
    exit 1
  fi
  phase=geometry
  local range_file="$evidence/$label-scroll.txt"
  local app_pid
  app_pid=$(adb_limit 8s shell pidof "$pkg" | tr -d '\r')
  [[ "$app_pid" =~ ^[0-9]+$ ]]
  if [[ -n "$settled_pid" && "$app_pid" != "$settled_pid" ]]; then
    echo "::error::Home process changed during capture of $label"
    return 1
  fi
  if [[ "$orientation" == 0 ]]; then
    adb_limit 10s logcat -d --pid="$app_pid" -s DriveHomeLayout:I > "$range_file"
  fi
  adb shell dumpsys window windows > "$evidence/$label-windows.txt"
  if [[ "$label" == nwd-* ]]; then
    # Require actual inset visibility from the debug app, not an assumed launch mode.
    local bars_expected=true
    if [[ "$hide" == true ]]; then bars_expected=false; fi
    local actual_bars
    actual_bars=$(grep -F "qaBars hide=" "$range_file" | tail -n 1)
    printf "%s\n" "$actual_bars"
    [[ "$actual_bars" == *"qaBars hide=$hide status=$bars_expected nav=$bars_expected"* ]]
  fi
  python3 scripts/check_premium_bounds.py "$xml" "$density" "$orientation" "$range_file" "$label"
  if [[ "$label" == nwd-* ]]; then
    capture_popup "$label" "$app_pid"
  fi
  phase=between_profiles
}
# Fresh, app-owned accessibility evidence for every interaction; no fake door events.
dump_popup_ui() {
  adb shell rm -f /sdcard/drivehome-popup-ui.xml
  rm -f "$evidence/popup-current.xml"
  adb shell uiautomator dump /sdcard/drivehome-popup-ui.xml >/dev/null
  adb pull /sdcard/drivehome-popup-ui.xml "$evidence/popup-current.xml" >/dev/null
  test -s "$evidence/popup-current.xml"
}
popup_control() {
  local tag="$1" kind="$2"
  python3 - "$evidence/popup-current.xml" "$pkg" "$tag" "$kind" <<'PY'
import re,sys,xml.etree.ElementTree as ET
path,pkg,tag,kind=sys.argv[1:]
nodes=list(ET.parse(path).getroot().iter("node"))
assert nodes and nodes[0].get("package")==pkg, "Unexpected popup test window"
matches=[n for n in nodes if n.get("package")==pkg and n.get("resource-id","").rsplit("/",1)[-1]==tag]
assert len(matches)<=1, ("duplicate control",tag)
if not matches: sys.exit(0)
n=matches[0]
if n.get("enabled")!="true" or n.get("clickable")!="true": sys.exit(0)
x,y,X,Y=map(int,re.findall(r"-?\d+",n.get("bounds","")))
# Ignore clipped slivers of a lazy list item; bring the actual control into view.
if X-x<24 or Y-y<24: sys.exit(0)
if kind=="switch":
    # The dock is fixed over the scrolling settings area. Do not tap a switch
    # whose accessibility bounds reach that boundary; first scroll it clear.
    dock=[d for d in nodes if d.get("resource-id","").rsplit("/",1)[-1]=="dock_0"]
    if dock:
        dock_top=int(re.findall(r"-?\d+",dock[0].get("bounds",""))[1])
        if Y>=dock_top-8: sys.exit(0)
    assert n.get("checkable")=="true" and n.get("checked") in ("true","false"), ("missing switch state",tag,n.attrib)
    print(n.get("checked"),(x+X)//2,(y+Y)//2)
else:
    print((x+X)//2,(y+Y)//2)
PY
}
tap_tag() {
  local tag="$1" coords
  dump_popup_ui
  coords=$(popup_control "$tag" button)
  [[ -n "$coords" ]] || { echo "::error::Popup test control missing: $tag"; return 1; }
  adb shell input tap $coords
  sleep 1
}
ensure_switch_on() {
  local tag="$1" max_scroll="$2" attempt state x y result
  for ((attempt=0;attempt<=max_scroll;attempt++)); do
    dump_popup_ui
    result=$(popup_control "$tag" switch)
    if [[ -n "$result" ]]; then
      read -r state x y <<< "$result"
      if [[ "$state" == true ]]; then
        echo "Verified actual checked switch: $tag"
        return 0
      fi
      # Tap only a switch observed OFF; verify the UI actually changed before
      # moving to the next door. Never blindly toggle or assume a tap worked.
      echo "Activating observed OFF switch row: $tag at $x,$y"
      adb shell input tap "$x" "$y"
      sleep 1
      for check in 1 2 3; do
        dump_popup_ui
        result=$(popup_control "$tag" switch)
        if [[ "$result" == true\ * ]]; then
          echo "Verified actual checked switch: $tag"
          return 0
        fi
        sleep 1
      done
      cp "$evidence/popup-current.xml" "$evidence/popup-failed-$tag.xml"
      adb exec-out screencap -p > "$evidence/popup-failed-$tag.png"
      echo "::error::Switch did not become checked: $tag (observed: $result)"
      return 1
    fi
    if ((attempt<max_scroll)); then
      adb shell input swipe 380 620 380 440 450
      sleep 1
    fi
  done
  echo "::error::Popup simulation switch not visible: $tag"
  return 1
}
capture_popup() {
  local label="$1" app_pid="$2"
  tap_tag dock_2
  ensure_switch_on v6_door_simulation 30
  for door in FRONT_LEFT FRONT_RIGHT REAR_LEFT REAR_RIGHT HATCH; do
    ensure_switch_on "v6_door_$door" 12
  done
  tap_tag dock_0
  sleep 2
  adb exec-out screencap -p > "$evidence/$label-popup.png"
  test -s "$evidence/$label-popup.png"
  adb_limit 10s logcat -d --pid="$app_pid" -s DriveHomePopup:I > "$evidence/$label-popup-size.txt"
  cat "$evidence/$label-popup-size.txt"
  python3 - "$evidence/$label-popup-size.txt" <<'PY'
import re,sys,pathlib
sizes=re.findall(r"imagePx=(\d+)x(\d+) openings=5",pathlib.Path(sys.argv[1]).read_text())
assert sizes, "No actual five-opening popup size"
w,h=map(int,sizes[-1])
assert 320<=w<=432 and 290<=h<=396 and abs(w/h-475/435)<.03, (w,h)
print("Actual five-opening artwork:",w,h)
PY
  adb shell dumpsys window windows > "$evidence/$label-popup-windows.txt"
}

# Existing five profiles plus the physical freeform viewport surrogate.
capture DARK 1080x2340 0 480 dark-360
capture LIGHT 1080x2340 0 440 light-393
capture DARK 1080x1920 1 320 dark-landscape
capture DARK 768x1024 0 160 nwd-portrait
capture LIGHT 768x904 0 160 nwd-compact
capture DARK 768x816 0 160 nwd-freeform
adb shell wm size reset
adb shell wm density reset
# This sentinel is written only after all six actual UI checks succeeded.
printf "%s\n" "dark-360 light-393 dark-landscape nwd-portrait nwd-compact nwd-freeform" > "$evidence/complete"
