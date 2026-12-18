#!/usr/bin/env bash
set -euo pipefail

preview_path="${RUNNER_TEMP:?Set RUNNER_TEMP}/android-starter.png"
window_path=/sdcard/usersau-starter-window.xml

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
# Pixel Launcher can show an ANR dialog during cold boots on shared runners.
adb shell settings put global hide_error_dialogs 1
adb shell am force-stop com.google.android.apps.nexuslauncher
adb shell am start -W -n au.users.starter.android/.MainActivity

for attempt in {1..6}; do
  if adb shell uiautomator dump "$window_path"; then
    window=$(adb shell cat "$window_path" 2>/dev/null || true)
    if [[ "$window" == *'package="au.users.starter.android"'* && "$window" == *'Connect your project'* ]]; then
      adb exec-out screencap -p > "$preview_path"
      exit 0
    fi
  fi
  sleep 2
done

echo "The starter configuration screen did not appear" >&2
adb exec-out screencap -p > "${preview_path%.png}-failure.png"
adb shell cat "$window_path" || true
adb shell dumpsys window | grep -E 'mCurrentFocus=|mFocusedApp=' || true
adb logcat -b events -d -s am_anr
adb logcat -b crash -d
exit 1
