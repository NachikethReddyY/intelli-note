#!/usr/bin/env bash
# Source this file to get the Android SDK, JDK 17 and adb/emulator on PATH:
#   source scripts/android/env.sh
# Works on macOS (Homebrew JDK + SDK under ~/Library/Android/sdk).

export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
