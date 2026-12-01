#!/usr/bin/env bash

# The emulator runner has already waited for Android to boot at this point.
# Keep test exit status intact while printing useful crash/Room diagnostics.
set -uo pipefail
adb wait-for-device
adb shell getprop sys.boot_completed
adb logcat -c || true
# Some headless emulators boot with their display asleep: Compose semantics
# still work, but screencap returns an entirely black framebuffer.
adb shell input keyevent KEYCODE_WAKEUP || true
adb shell wm dismiss-keyguard || true
adb shell svc power stayon true || true
adb shell settings put system screen_off_timeout 1800000 || true

# Capture actual visible frames while the instrumented app is still open.
# UTP uninstalls its test APK/app at teardown, so pulling private app files
# after Gradle finishes is too late. ADB capture runs under the host's shell.
mkdir -p app/build/qa-screenshots
capture_screenshots() {
  adb logcat -v raw -s TCK_QA_CAPTURE:I '*:S' | while IFS= read -r line; do
    if [[ "$line" =~ READY:([a-z0-9-]+) ]]; then
      page_name="${BASH_REMATCH[1]}"
      screenshot_file="app/build/qa-screenshots/$page_name.png"
      adb exec-out screencap -p > "$screenshot_file"
      if [ -s "$screenshot_file" ]; then
        echo "Captured emulator screen: $page_name"
      else
        echo "Emulator framebuffer unavailable: $page_name"
        rm -f "$screenshot_file"
      fi
    fi
  done
}
capture_screenshots &
capture_pid=$!

gradle connectedDebugAndroidTest
test_exit=$?

sleep 2 # Let the final ADB screenshot finish before stopping the listener.
kill "$capture_pid" 2>/dev/null || true
wait "$capture_pid" 2>/dev/null || true

# Keep measurable, device-generated quality evidence even on passing runs.
# These figures describe the hosted API 33 emulator, not production devices.
mkdir -p app/build/qa-diagnostics
adb logcat -d -v brief -s AndroidRuntime:E > app/build/qa-diagnostics/android-runtime-errors.txt || true

# A fatal main-app process exception should fail QA even if JUnit has already
# reported success. Do not count unrelated emulator/system/test processes.
if grep -Eq 'Process: com\.tck\.factoryflow([,[:space:]]|$)' app/build/qa-diagnostics/android-runtime-errors.txt; then
  echo 'Fatal TCK application process exception observed in AndroidRuntime logcat.'
  test_exit=1
fi

# UTP uninstalls the app after tests and connectedDebugAndroidTest does not
# always leave an installable output APK. Assemble it explicitly for metrics.
gradle :app:assembleDebug || test_exit=$?
adb install -r app/build/outputs/apk/debug/app-debug.apk > app/build/qa-diagnostics/reinstall.txt 2>&1 || true
adb shell am force-stop com.tck.factoryflow || true
adb shell am start -W -n com.tck.factoryflow/.MainActivity > app/build/qa-diagnostics/cold-start.txt || true
adb shell sleep 2 || true
adb shell dumpsys gfxinfo com.tck.factoryflow > app/build/qa-diagnostics/gfxinfo.txt || true
adb shell dumpsys meminfo com.tck.factoryflow > app/build/qa-diagnostics/meminfo.txt || true
adb exec-out screencap -p > app/build/qa-screenshots/98-login-after-cold-start.png || true
if [ ! -s app/build/qa-screenshots/98-login-after-cold-start.png ]; then
  rm -f app/build/qa-screenshots/98-login-after-cold-start.png
fi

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
