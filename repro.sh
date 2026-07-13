#!/usr/bin/env bash
# Reproduces the agent-device snapshot-staleness bug end to end and asserts on the result.
# Requires: an Android emulator/device on `adb devices`, JDK 17, Node (for `npx agent-device`).
#
# What it does: builds + installs the app, then drives agent-device through TWO forward
# Navigation 3 navigations (Home -> Screen 2 -> Screen 3) and compares agent-device's snapshot
# with a fresh `uiautomator dump` taken at the same instant.
#
# PASS here means the BUG reproduced: agent-device is frozen on Screen 2 while the real
# accessibility tree (uiautomator) is on Screen 3.
set -euo pipefail
cd "$(dirname "$0")"

PKG=com.example.nav3repro

echo "== build + install =="
./gradlew -q :app:installDebug

# agent-device runs its snapshot helper as an AccessibilityService backed by a daemon that
# holds the single system UiAutomation connection. Kill it before/after so `uiautomator dump`
# (which needs that connection) can take an independent ground-truth reading.
kill_daemon() { pkill -f "agent-device/dist" 2>/dev/null || true; }

echo "== drive: open -> click to-screen2 -> click to-screen3 =="
kill_daemon; sleep 1
npx --yes agent-device open "$PKG" --relaunch >/dev/null
npx --yes agent-device click id=to-screen2 >/dev/null
sleep 1.2
npx --yes agent-device click id=to-screen3 >/dev/null
sleep 1.5

echo "== agent-device snapshot (after 2nd navigation) =="
AD_SNAP="$(npx --yes agent-device snapshot 2>/dev/null)"
echo "$AD_SNAP" | grep -iE "screen2-title|to-screen3|screen3-title|screen3-field" || true

echo "== uiautomator ground truth (same instant) =="
kill_daemon; sleep 1
UIA="$(adb exec-out uiautomator dump /dev/tty 2>/dev/null)"
echo "$UIA" | grep -oE 'resource-id="[^"]*(screen2-title|screen3-title|screen3-field)"' | sort -u || true

# to-screen3 exists ONLY on Screen 2; screen3-field ONLY on Screen 3.
ad_on_screen2=0; echo "$AD_SNAP"   | grep -q "to-screen3"   && ad_on_screen2=1
ad_on_screen3=0; echo "$AD_SNAP"   | grep -q "screen3-field" && ad_on_screen3=1
uia_on_screen3=0; echo "$UIA"      | grep -q "screen3-field" && uia_on_screen3=1

echo
if [ "$ad_on_screen2" = 1 ] && [ "$ad_on_screen3" = 0 ] && [ "$uia_on_screen3" = 1 ]; then
  echo "RESULT: BUG REPRODUCED ✗"
  echo "  agent-device snapshot -> Screen 2 (STALE)"
  echo "  uiautomator dump      -> Screen 3 (correct)"
  exit 0
elif [ "$ad_on_screen3" = 1 ]; then
  echo "RESULT: not reproduced — agent-device saw Screen 3 (bug may be fixed in your version)"
  exit 1
else
  echo "RESULT: inconclusive — check emulator state / focus and re-run"
  exit 2
fi
