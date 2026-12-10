#!/usr/bin/env bash
# Tests the keyboard in the real Direct Boot state: the emulator gets a screen lock, restarts, and a text field
# is opened BEFORE it is unlocked. Passes only if our keyboard is chosen, shows up, and nothing crashes.
set -euo pipefail

IMAGE="system-images;android-35;google_apis;x86_64"
SDK="${ANDROID_HOME:?}"
set +o pipefail
yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" "platform-tools" "emulator" "$IMAGE" > /dev/null
set -o pipefail
export ANDROID_AVD_HOME="${RUNNER_TEMP:-/tmp}/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | "$SDK/cmdline-tools/latest/bin/avdmanager" create avd --force -n test -k "$IMAGE" -d pixel_5

ADB="$SDK/platform-tools/adb"
IME="com.glassy.keyboard/.ime.GlassyInputMethodService"
APP_APK="app/build/outputs/apk/debug/app-debug.apk"
TEST_APK="app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"

"$SDK/emulator/emulator" -avd test -no-window -no-audio -no-boot-anim -no-snapshot \
    -gpu swiftshader_indirect > emulator.log 2>&1 &
finish() {
    code=$?
    if [ "$code" -ne 0 ] && [ -f emulator.log ]; then echo "=== Emulator log (last 40 lines)"; tail -40 emulator.log || true; fi
    "$ADB" emu kill > /dev/null 2>&1 || true
}
trap finish EXIT

wait_boot() {
    timeout 300 "$ADB" wait-for-device
    timeout 420 bash -c "until [ \"\$('$ADB' shell getprop sys.boot_completed | tr -d '\r')\" = 1 ]; do sleep 5; done"
    sleep 20
}

sleep 20
wait_boot
"$ADB" shell input keyevent 82

# Built only now: the emulator needs a lot of disk, which a build before it would use up.
echo "== Build the app and the probe page"
./gradlew --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest > build.log 2>&1 || { tail -40 build.log; exit 1; }
echo "== Install the app and the probe page, choose our keyboard"
"$ADB" install -r "$APP_APK" > /dev/null
"$ADB" install -r -t "$TEST_APK" > /dev/null
"$ADB" shell ime enable "$IME"
"$ADB" shell ime set "$IME"

echo "== Set a screen lock and restart the phone"
"$ADB" shell locksettings set-pin 1234
"$ADB" reboot
sleep 15
wait_boot

echo "== State of the user after the restart (must be locked)"
STATE=$("$ADB" shell dumpsys user | grep -m1 -E "State: " || true)
echo "$STATE"
"$ADB" shell dumpsys user | grep -E "UserInfo\{0|State: " | head -4 || true
case "$STATE" in
    *RUNNING_LOCKED*) ;;
    *) echo "NOT TESTED: the phone was not in the locked Direct Boot state ($STATE)"; exit 2 ;;
esac

"$ADB" logcat -c
echo "== Open the probe field before unlock"
"$ADB" shell am start -n com.glassy.keyboard.test/com.glassy.keyboard.LockedProbeActivity
sleep 8
"$ADB" shell input tap 540 200 || true
sleep 6

CURRENT=$("$ADB" shell settings get secure default_input_method | tr -d '\r')
echo "default_input_method=$CURRENT"
"$ADB" shell dumpsys input_method > ime-dump.txt 2>&1 || true
grep -E "mCurMethodId|mInputShown|mImeWindowVis|isInputViewShown|mCurFocusedWindow=" ime-dump.txt | head -8 || true
"$ADB" shell dumpsys window InputMethod | grep -E "Window #|mFrame|isVisible|mHasSurface" | head -6 || true

"$ADB" shell screencap -p /data/local/tmp/locked.png
"$ADB" pull /data/local/tmp/locked.png locked.png > /dev/null
convert locked.png -resize '600x1300>' -quality 75 locked.jpg && echo "SHOT locked $(base64 -w0 locked.jpg)"

echo "== Crashes of our app (must be none)"
CRASHES=$("$ADB" logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime" -A6 | grep -c "com.glassy.keyboard" || true)
"$ADB" logcat -d | grep -E "FATAL EXCEPTION" -A8 | head -30 || true
echo "crash lines mentioning our app: $CRASHES"

fail=0
[ "$CURRENT" = "$IME" ] || { echo "FAIL: our keyboard is not the chosen keyboard while locked"; fail=1; }
grep -qE "mCurMethodId=$IME|mCurMethodId=com.glassy.keyboard" ime-dump.txt || { echo "FAIL: the system did not bind our keyboard while locked"; fail=1; }
grep -qE "mInputShown=true|isInputViewShown=true|mImeWindowVis=[1-9]" ime-dump.txt || { echo "FAIL: the keyboard was not shown while locked"; fail=1; }
[ "$CRASHES" = "0" ] || { echo "FAIL: our app crashed while locked"; fail=1; }
[ "$fail" = 0 ] && echo "PASS: the keyboard started and showed while the phone was still locked"
exit "$fail"
