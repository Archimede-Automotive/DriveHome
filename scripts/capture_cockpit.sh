#!/usr/bin/env bash
set -euo pipefail
mkdir -p visual-evidence
apk="$1"
pkg=com.archimede.drivehome
adb install -r "$apk"
adb shell input keyevent 82
adb shell settings put system accelerometer_rotation 0
adb shell cmd locale set-app-locales "$pkg" --user 0 --locales it-IT || true
capture() {
  local mode="$1" size="$2" orientation="$3"
  adb shell am force-stop "$pkg"
  adb shell wm size "$size"
  adb shell wm density 300
  adb shell settings put system user_rotation "$orientation"
  printf '<map><string name="theme">%s</string></map>' "$mode" | adb shell "run-as $pkg sh -c 'mkdir -p shared_prefs && cat > shared_prefs/drivehome.xml'"
  adb shell am start -W -n "$pkg/.MainActivity"
  # A cold emulator can report a null accessibility root before the UI is ready.
  # Retry only acquisition; all semantic assertions below remain mandatory.
  local xml="visual-evidence/${mode}-${orientation}.xml"
  local acquired=0
  for attempt in 1 2 3 4 5 6; do
    sleep 5
    adb shell pidof "$pkg" >/dev/null
    adb shell rm -f /sdcard/drivehome-ui.xml
    rm -f "$xml"
    if adb shell uiautomator dump /sdcard/drivehome-ui.xml >/dev/null 2>&1 &&
       adb pull /sdcard/drivehome-ui.xml "$xml" >/dev/null 2>&1 &&
       test -s "$xml"; then
      acquired=1
      break
    fi
    echo "UI tree not ready ($mode/$orientation, attempt $attempt/6)"
  done
  if [[ "$acquired" != 1 ]]; then
    adb exec-out screencap -p > "visual-evidence/${mode}-${orientation}-acquisition-failed.png" || true
    echo "::error::Unable to acquire a fresh UI tree after six attempts"
    exit 1
  fi
  python3 - "visual-evidence/${mode}-${orientation}.xml" <<'PY'
import sys
import xml.etree.ElementTree as ET
root = ET.parse(sys.argv[1]).getroot()
nodes = list(root.iter("node"))
assert any("DriveHome" in n.get("text", "") for n in nodes), "Home missing"
submit = [n for n in nodes if n.get("content-desc", "") in ("Open navigator", "Apri navigatore")]
assert len(submit) == 1, f"Expected one navigation action, got {len(submit)}"
PY
  adb exec-out screencap -p > "visual-evidence/${mode}-${orientation}.png"
  test -s "visual-evidence/${mode}-${orientation}.png"
}
capture DARK 1080x1920 0
capture LIGHT 1080x1920 0
capture DARK 1080x1920 1
adb shell wm size reset
adb shell wm density reset
