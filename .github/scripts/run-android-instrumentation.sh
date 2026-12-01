#!/usr/bin/env bash

# The emulator runner has already waited for Android to boot at this point.
# Keep test exit status intact while printing useful crash/Room diagnostics.
set -uo pipefail
adb wait-for-device
adb shell getprop sys.boot_completed
adb logcat -c || true

gradle connectedDebugAndroidTest
test_exit=$?

# Preserve screenshots made by the real-activity navigation test. The test
# writes into Download because UTP clears the app's private storage afterwards.
# AOSP ATDs may lack framebuffer capture; absence of PNGs does not fail tests.
mkdir -p app/build/qa-screenshots
adb pull /sdcard/Download/tck-factoryflow-qa/. app/build/qa-screenshots/ || true

# Keep measurable, device-generated quality evidence even on passing runs.
# These figures describe the hosted API 33 emulator, not production devices.
mkdir -p app/build/qa-diagnostics
adb shell dumpsys gfxinfo com.tck.factoryflow > app/build/qa-diagnostics/gfxinfo.txt || true
adb shell dumpsys meminfo com.tck.factoryflow > app/build/qa-diagnostics/meminfo.txt || true
adb logcat -d -v brief -s AndroidRuntime:E > app/build/qa-diagnostics/android-runtime-errors.txt || true

# A fatal main-app process exception should fail QA even if JUnit has already
# reported success. Do not count unrelated emulator/system/test processes.
if grep -Eq 'Process: com\.tck\.factoryflow([,[:space:]]|$)' app/build/qa-diagnostics/android-runtime-errors.txt; then
  echo 'Fatal TCK application process exception observed in AndroidRuntime logcat.'
  test_exit=1
fi

# Force a real cold start after the tests, then record Android's own launch time.
# Running this after instrumentation ensures it cannot influence test outcomes.
adb shell am force-stop com.tck.factoryflow || true
adb shell am start -W -n com.tck.factoryflow/.MainActivity > app/build/qa-diagnostics/cold-start.txt || true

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
