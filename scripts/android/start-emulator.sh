#!/usr/bin/env bash
# Creates (once) and boots a headless Android emulator for agents and CI-style runs.
#
#   scripts/android/start-emulator.sh            # boot the default AVD, wait until ready
#   AVD_NAME=foo scripts/android/start-emulator.sh
#
# The emulator runs with no window, so it works over SSH and inside agent shells.
# Interact with it through adb (see the usage notes printed at the end).

set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=env.sh
source "$HERE/env.sh"

AVD_NAME="${AVD_NAME:-intellinote_agent}"
DEVICE="${DEVICE:-pixel_7}"
SYSTEM_IMAGE="${SYSTEM_IMAGE:-system-images;android-35;google_apis;arm64-v8a}"
BOOT_TIMEOUT="${BOOT_TIMEOUT:-300}"

# 1. Make sure the image is installed.
if [[ ! -d "$ANDROID_HOME/${SYSTEM_IMAGE//;//}" ]]; then
  echo "System image missing; installing $SYSTEM_IMAGE"
  yes | sdkmanager --licenses >/dev/null 2>&1 || true
  sdkmanager "$SYSTEM_IMAGE"
fi

# 2. Create the AVD once.
if ! avdmanager list avd -c | grep -qx "$AVD_NAME"; then
  echo "Creating AVD $AVD_NAME ($DEVICE)"
  echo "no" | avdmanager create avd --force --name "$AVD_NAME" \
    --package "$SYSTEM_IMAGE" --device "$DEVICE"
fi

# 3. Skip if a device is already online.
if adb devices | awk 'NR>1 && $2=="device"{found=1} END{exit !found}'; then
  echo "An emulator/device is already connected:"
  adb devices
  exit 0
fi

# 4. Boot headless.
echo "Starting emulator $AVD_NAME (headless)"
nohup emulator -avd "$AVD_NAME" \
  -no-window -no-audio -no-boot-anim -no-snapshot-save \
  -gpu swiftshader_indirect -memory 3072 \
  >"${TMPDIR:-/tmp}/intellinote-emulator.log" 2>&1 &
EMU_PID=$!

# 5. Wait for boot.
echo "Waiting up to ${BOOT_TIMEOUT}s for boot (log: ${TMPDIR:-/tmp}/intellinote-emulator.log)"
adb wait-for-device
SECONDS=0
until [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
  if ! kill -0 "$EMU_PID" 2>/dev/null; then
    echo "Emulator exited early. See the log above." >&2
    exit 1
  fi
  if [[ "$SECONDS" -ge "$BOOT_TIMEOUT" ]]; then
    echo "Timed out waiting for boot." >&2
    exit 1
  fi
  sleep 2
done
adb shell input keyevent 82 >/dev/null 2>&1 || true   # wake/unlock
echo "Emulator ready:"
adb devices
cat <<'EOF'

Useful commands:
  adb shell getprop ro.product.model
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  adb shell am start -n com.ynr.intellinote.debug/com.intellinote.app.MainActivity
  adb exec-out screencap -p > "$OUT/screen.png" # screenshot (set OUT to a scratch dir)
  adb shell input tap X Y | adb shell input text 'abc' | adb shell input swipe X1 Y1 X2 Y2
  adb emu kill                                  # shut the emulator down
EOF
