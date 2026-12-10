#!/usr/bin/env bash
# Boots a headless Android 15 emulator and runs the device tests. Meant for CI.
set -euo pipefail

IMAGE="system-images;android-35;google_apis;x86_64"
SDK="${ANDROID_HOME:?}"
set +o pipefail
yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" "platform-tools" "emulator" "$IMAGE" > /dev/null
set -o pipefail
# avdmanager and the emulator must agree on where virtual devices live.
export ANDROID_AVD_HOME="${RUNNER_TEMP:-/tmp}/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | "$SDK/cmdline-tools/latest/bin/avdmanager" create avd --force -n test -k "$IMAGE" -d pixel_5

ADB="$SDK/platform-tools/adb"
"$SDK/emulator/emulator" -avd test -no-window -no-audio -no-boot-anim -no-snapshot \
    -gpu swiftshader_indirect > emulator.log 2>&1 &
EMULATOR_PID=$!
finish() {
    code=$?
    if [ "$code" -ne 0 ]; then
        echo "=== Emulator log (last 60 lines)"
        tail -60 emulator.log || true
    fi
    "$ADB" emu kill > /dev/null 2>&1 || true
}
trap finish EXIT

sleep 20
kill -0 "$EMULATOR_PID" 2>/dev/null || { echo "Emulator process stopped during startup"; exit 1; }
timeout 300 "$ADB" wait-for-device
timeout 420 bash -c "until [ \"\$('$ADB' shell getprop sys.boot_completed | tr -d '\r')\" = 1 ]; do sleep 5; done"
sleep 30
"$ADB" shell input keyevent 82
echo "Keyboards on the emulator:"
"$ADB" shell ime list -s
"$ADB" logcat -c

status=0
./gradlew --no-daemon ${GLASSY_TEST_TASK:-:app:connectedDebugAndroidTest} || status=$?

# Print small copies of the screenshots into the log. They show only test content.
for name in clipboard-miss suggestions nextword clipboard light clear-glass appearance-page page-sound page-test nav-mid splash-1 splash-2 splash-3 wallpaper light-emoji dark dark-shift dark-symbols dark-landscape; do
    if "$ADB" pull "/data/local/tmp/glassy-$name.png" "$name.png" > /dev/null 2>&1; then
        size='480x480>'
        case "$name" in page-*|appearance-page|nav-mid|splash-*) size='600x1300>' ;; esac
        if convert "$name.png" -resize "$size" -quality 75 "$name.jpg"; then
            echo "SHOT $name $(base64 -w0 "$name.jpg")"
        fi
    fi
done

echo "=== Test output"
cat app/build/outputs/androidTest-results/connected/${GLASSY_TEST_RESULTS:-debug}/*.xml 2>/dev/null | head -80 || true
echo "=== Notes written by the tests"
"$ADB" logcat -d -s GLASSYTEST:I || true
echo "=== Keyboard-related system log (emulator only)"
"$ADB" logcat -d | grep -E "InputMethodManagerService|InputMethodService|AndroidRuntime" | tail -120 || true
exit "$status"
