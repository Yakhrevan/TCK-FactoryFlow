#!/usr/bin/env bash

# The emulator runner has already waited for Android to boot at this point.
# Keep test exit status intact while printing useful crash/Room diagnostics.
set -uo pipefail
adb wait-for-device
adb shell getprop sys.boot_completed
adb logcat -c || true

gradle connectedDebugAndroidTest
test_exit=$?

if [ "$test_exit" -ne 0 ]; then
  echo "===== ANDROID LOGCAT: FATAL / CRASH / ROOM ====="
  adb logcat -d -v threadtime | tail -n 1200 || true
  echo "===== DEVICE AND PACKAGE STATE ====="
  adb shell getprop ro.build.version.release || true
  adb shell pm list instrumentation || true
  adb shell dumpsys activity processes || true
  echo "===== TEST REPORT FILES ====="
  find app/build/reports/androidTests app/build/outputs/androidTest-results -type f 2>/dev/null | sort || true
fi

exit "$test_exit"
