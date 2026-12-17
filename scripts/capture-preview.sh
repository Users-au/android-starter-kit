#!/usr/bin/env bash
set -euo pipefail

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n au.users.starter.android/.MainActivity
for attempt in {1..10}; do
  adb shell uiautomator dump /sdcard/window.xml >/dev/null
  if adb shell cat /sdcard/window.xml | grep -F 'Connect your project' >/dev/null; then
    adb exec-out screencap -p > "${RUNNER_TEMP:?Set RUNNER_TEMP}/android-starter.png"
    exit 0
  fi
  sleep 2
done
echo "The starter configuration screen did not appear" >&2
exit 1
