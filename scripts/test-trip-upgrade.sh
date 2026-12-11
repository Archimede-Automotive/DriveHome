#!/usr/bin/env bash
# Synthetic counters, no vehicle data, no network on emulator.
set -euo pipefail
pkg=com.archimede.drivehome
adb install legacy/app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop "$pkg"
adb shell run-as "$pkg" mkdir -p shared_prefs
printf '%s\n' '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>' '<map><string name="trip_totals_v1">1|1234.5|60000|2345.6|90000</string></map>' | adb shell "run-as $pkg sh -c 'cat > shared_prefs/drivehome_trip.xml'"
adb shell am start -W -n "$pkg/.MainActivity"
adb shell am force-stop "$pkg"
adb shell run-as "$pkg" cat shared_prefs/drivehome_trip.xml | grep -F '1|1234.5|60000|2345.6|90000'
# Replace rather than uninstall, retaining the sandbox.
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n "$pkg/.MainActivity"
expected='2|1234.5|60000|2345.6|90000|-'
actual=''
for i in $(seq 1 30); do
  actual=$(adb shell run-as "$pkg" cat files/trip-totals-v2.txt 2>/dev/null | tr -d '\r' || true)
  [[ "$actual" == "$expected" ]] && break
  sleep 1
done
[[ "$actual" == "$expected" ]] || { echo "migration mismatch: $actual"; exit 1; }
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/.MainActivity"
sleep 2
actual=$(adb shell run-as "$pkg" cat files/trip-totals-v2.txt | tr -d '\r')
[[ "$actual" == "$expected" ]]
echo "PASS: non-zero A/B survive replacement and restart; ODO unconfigured remains unknown"
