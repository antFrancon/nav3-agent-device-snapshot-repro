# Nav3 + agent-device: snapshot goes stale after the *second* navigation

Minimal reproduction for a bug in [`agent-device`](https://github.com/callstackincubator/agent-device):
after two consecutive **Jetpack Navigation 3** navigations, `agent-device`'s snapshot is frozen
on the screen from the **first** navigation, even though the real on-device accessibility tree
has moved on. A fresh `adb shell uiautomator dump` taken at the same instant is correct — so the
app and the platform are fine; `agent-device`'s snapshot cache is the thing that goes stale.

The first navigation is always reported correctly; only the **second (and later)** in-place
content swap is missed.

## TL;DR

```
open app                      agent-device: Home        ✅ correct
click -> navigate to Screen 2 agent-device: Screen 2    ✅ correct   (1st swap)
click -> navigate to Screen 3 agent-device: Screen 2    ❌ STALE     (2nd swap)
                              uiautomator:  Screen 3    ✅ correct   (same instant)
```

Run it: with an emulator/device attached, `./repro.sh` builds, installs, drives the two
navigations, and asserts the mismatch. Exit `0` = bug reproduced.

## Why this happens (structurally)

Navigation 3's `NavDisplay` renders every destination inside **one** `AndroidComposeView`.
Navigating doesn't start a new Activity or window — it swaps the composable content **in place**.
`agent-device`'s snapshot helper is an `AccessibilityService` that maintains its tree from
accessibility *events*; it appears to refresh on the first in-place swap but not on subsequent
ones, so its cache diverges from the real tree while `UiAutomation` (what `uiautomator dump`
uses) reads the live tree directly and stays correct.

## Environment

| | |
|---|---|
| agent-device | **0.19.2** (`npx agent-device`) |
| Device | Android emulator, Pixel 8, **API 35** |
| Navigation 3 | `androidx.navigation3:navigation3-{runtime,ui}:1.0.1` |
| Transitive | `androidx.navigationevent:navigationevent-compose:1.0.2`, `androidx.activity:activity:1.13.0`, `androidx.compose.ui:ui:1.11.4` |
| Compose | BOM `2026.06.01`, Kotlin `2.4.0`, AGP `8.13.2` |
| SDK | compileSdk 36 · targetSdk 35 · minSdk 26 |

## The app

Three trivial Navigation 3 destinations in a single `ComponentActivity` (see
[`MainActivity.kt`](app/src/main/java/com/example/nav3repro/MainActivity.kt), ~110 lines):

- **Home** — button `to-screen2` → pushes `Screen2`
- **Screen 2** — button `to-screen3` → pushes `Screen3`
- **Screen 3** — a text field (`screen3-field`)

`Modifier.semantics { testTagsAsResourceId = true }` exposes each `testTag` as a resource-id so
both `agent-device` (`id=` selectors) and `uiautomator dump` (`resource-id`) address the same nodes.

## Steps to reproduce (manual)

```bash
./gradlew :app:installDebug
pkill -f "agent-device/dist"            # free the UiAutomation connection

npx agent-device open com.example.nav3repro --relaunch
npx agent-device snapshot               # -> Home                    (correct)
npx agent-device click id=to-screen2
npx agent-device snapshot               # -> Screen 2                (correct, 1st swap)
npx agent-device click id=to-screen3
npx agent-device snapshot               # -> Screen 2 (STALE)        ❌ expected Screen 3
```

Ground truth at the stale point — the app really is on Screen 3:

```bash
pkill -f "agent-device/dist"            # release UiAutomation from agent-device's daemon
adb exec-out uiautomator dump /dev/tty  # contains screen3-title + screen3-field
```

### Expected vs actual (final snapshot)

```
expected (and what uiautomator shows):     actual (agent-device):
  [text] "Screen 3"                          [text] "Screen 2"
  [text-field] "screen3-field"               [group] "to-screen3"
    [text] "Type here"                          [text] "Open screen 3"
```

## What is and isn't required

Reduced by changing one variable at a time:

- **Required:** ≥ 2 consecutive forward `NavDisplay` navigations. One navigation always reports
  correctly; the stale read starts at the second.
- **Not required — the bug is independent of these** (each tested in isolation, still reproduces):
  - **Activity type.** Reproduces with a bare `ComponentActivity` *and* with `AppCompatActivity`.
  - `entryDecorators` (`rememberSaveableStateHolderNavEntryDecorator` / `rememberViewModelStoreNavEntryDecorator`).
  - `enableEdgeToEdge()`, custom themes, splash screen, ViewModels, images.
  - An intermediate `snapshot` between the two clicks (removing it still reproduces).

## Notes

- **`snapshot --force-full` does not recover it** — it re-emits the *cached* (stale) tree, not a
  fresh capture. The only ways back to a correct reading are `open --relaunch` or reading the tree
  through `UiAutomation` directly (`uiautomator dump`).
- Deterministic: reproduces on every run.
- Aside (not part of this bug): if you host `NavDisplay` in an `AppCompatActivity`, you need
  `androidx.appcompat:appcompat:1.7.1` (not `1.7.0`) or the app crashes on launch with
  *"No NavigationEventDispatcher was provided via LocalNavigationEventDispatcherOwner"* — 1.7.1
  propagates the `ViewTreeNavigationEventDispatcherOwner` introduced by activity 1.13.0 through
  AppCompat's subDecor. This repro uses `ComponentActivity`, so it doesn't apply here.
