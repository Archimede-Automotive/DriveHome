#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
apk="$1"
pkg=com.archimede.drivehome
adb install -r "$apk"
adb shell input keyevent 82
# This is a disposable CI emulator. Make DriveHome the Home activity before
# changing the display configuration, so the stock launcher cannot cover it.
adb shell cmd package set-home-activity --user 0 "$pkg/.MainActivity"
adb shell am force-stop --user 0 com.google.android.apps.nexuslauncher
adb shell am force-stop --user 0 com.android.launcher3
adb shell input keyevent KEYCODE_HOME
adb shell settings put system accelerometer_rotation 0
adb shell settings put system font_scale 1.0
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
  printf '<map><string name="theme">%s</string><string name="oem_fm_component">%s</string><set name="favorites"><string>%s</string></set><boolean name="road_limit_diagnostics" value="true"/></map>' "$mode" "$component" "$component" | adb shell "run-as $pkg sh -c 'mkdir -p shared_prefs && cat > shared_prefs/drivehome.xml'"
  adb shell am start -W -n "$pkg/.MainActivity"
  local xml="visual-evidence/$label.xml"
  local acquired=0
  for attempt in 1 2 3 4 5 6; do
    sleep 5
    adb shell pidof "$pkg" >/dev/null
    adb shell rm -f /sdcard/drivehome-ui.xml
    rm -f "$xml"
    if adb shell uiautomator dump /sdcard/drivehome-ui.xml >/dev/null 2>&1 &&
       adb pull /sdcard/drivehome-ui.xml "$xml" >/dev/null 2>&1 &&
       test -s "$xml"; then
      # Acquisition must belong to our actual app. Never accept a system
      # dialog or a launcher screenshot as evidence, and never retry geometry.
      if python3 -c 'import sys,xml.etree.ElementTree as E; nodes=list(E.parse(sys.argv[1]).getroot().iter("node")); sys.exit(0 if nodes and nodes[0].get("package") == sys.argv[2] else 1)' "$xml" "$pkg"; then
        acquired=1
        break
      fi
      cp "$xml" "visual-evidence/$label-foreign-window.xml"
      echo "Foreign window captured; checking for stock launcher ANR"
      # Only dismiss the exact known stock-launcher failure, not DriveHome ANRs.
      if grep -Fq "Pixel Launcher isn" "$xml" && grep -Fq 'resource-id="android:id/aerr_close"' "$xml"; then
        adb shell am force-stop --user 0 com.google.android.apps.nexuslauncher
      fi
      adb shell am start -W -n "$pkg/.MainActivity"
    fi
    echo "DriveHome UI tree not ready ($label, attempt $attempt/6)"
  done
  adb exec-out screencap -p > "visual-evidence/$label.png"
  test -s "visual-evidence/$label.png"
  if [[ "$acquired" != 1 ]]; then
    adb shell dumpsys activity activities > "visual-evidence/$label-activities.txt"
    adb shell dumpsys window windows > "visual-evidence/$label-windows.txt"
    adb logcat -d -s AndroidRuntime ActivityManager > "visual-evidence/$label-runtime.txt"
    echo "::error::Unable to acquire a fresh DriveHome UI tree"
    exit 1
  fi
  python3 scripts/check_cockpit_bounds.py "$xml" "$density" "$orientation"
}
# ~360dp and ~393dp phone widths; true portrait 19.5:9 plus landscape.
capture DARK 1080x2340 0 480 dark-360
capture LIGHT 1080x2340 0 440 light-393
capture DARK 1080x1920 1 320 dark-landscape
adb shell wm size reset
adb shell wm density reset
