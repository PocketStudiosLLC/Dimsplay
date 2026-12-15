# Dimsplay — Product & Technical Specification

**Version:** 0.1 (draft)
**Date:** 2026-10-01
**Platform:** Android (distributed as a sideloadable `.apk`)

---

## 1. Overview

Dimsplay is a small Android app that makes the screen darker than the
system brightness control allows. The user opens the app, moves one slider,
and a translucent black layer is drawn over everything on screen. The layer
stays on while the user switches to other apps, until they turn it off.

### 1.1 Goals

- Dim the screen below the system's minimum brightness, for use at night or in dark rooms.
- A single, obvious control: one slider plus an on/off toggle.
- Optional color filters (blue light and red light) drawn by the same overlay.
- Keep the dim layer active over all apps until the user stops it.
- Small APK (target < 3.5 MB). Network access is used only to show a banner ad (§4.6).
  Dimsplay itself collects no user data and has no analytics.

### 1.2 Non-goals (v1)

- Scheduling (e.g. dim automatically at sunset).
- Per-app dim profiles.
- Publishing on Google Play (v1 is a sideloaded APK; see §9).

---

## 2. Users & core use cases

| # | Use case | Expected result |
|---|----------|-----------------|
| U1 | Reading in bed, screen too bright at minimum brightness | Opens Dimsplay, drags slider, screen gets darker immediately |
| U2 | Leaves the app to use the browser | Dimming stays applied over the browser |
| U3 | Wants to turn dimming off quickly from any app | Taps "Stop" in the persistent notification |
| U4 | Reopens the app later | Slider shows the last-used level |
| U5 | First launch | App explains and requests the "Display over other apps" permission |

---

## 3. Functional requirements

### 3.1 Main screen (GUI)

A single-activity screen containing:

1. **Title**: "Dimsplay".
2. **Dim ring** — the dim level control: a circular slider.
   - Range 0–100 (%), step 1. A white thumb sits on the ring at the bottom
     middle at 0%; dragging it clockwise all the way round reaches 100%, the
     darkest the overlay allows (§4.2).
   - Touches start a drag only on or near the ring (32 dp either side), so the
     center stays inert. Dragging past 100% or back past 0% holds at the end
     instead of jumping across the bottom.
   - The center shows the value, e.g. `45%`. While the overlay is off, the arc
     is greyed out and the caption reads `OVERLAY OFF`.
   - Changes apply **live** while dragging, with no "Apply" button.
   - There is no on/off switch. Changing any control starts the overlay, and
     it stops on its own once nothing is left to draw (dim 0%, no filter,
     Extra dark off). The notification's **Turn off** also stops it.
3. **Extra dark switch** (see §4.2.2) — "Adds a dark tint for extra dim". Turning it on the first time opens Accessibility settings so the
   user can enable Dimsplay's accessibility service; the switch turns on once
   the service is connected.
4. **Color filter card** (see §4.2.1)
   - A three-way selector: **Off**, **Blue light**, **Red light**, with a
     caption explaining the selected filter.
   - When a filter is selected, a **Filter strength** slider (0–100%, default
     60%) appears below it and applies live, like the dim slider.
   - Picking a filter or moving the strength slider starts the overlay.
5. **Permission banner** — shown only when the overlay permission is missing,
   with a "Grant permission" button that opens the system settings page.
6. **Ad banner** — anchored to the bottom of the screen, below the controls
   (§4.6). It takes no space until an ad has loaded.

In portrait, everything fits on one screen without scrolling: the progress
ring takes the height left over and shrinks on short screens.

Rough layout:

```
┌──────────────────────────────┐
│  Dimsplay                    │
│                              │
│      ( 45% ring slider )     │
│      thumb starts at the     │
│        bottom middle         │
│                              │
│  Extra dark         [ OFF ]  │
│                              │
│  Color filter                │
│  [ Off | Blue light | Red ]  │
│  Filter strength      60%    │
│  ○━━━━━━━━━━━━━━●────────○   │
│                              │
│  (permission banner, if any) │
└──────────────────────────────┘
```

### 3.2 Dim overlay

- A full-screen, black, non-interactive view drawn over all apps.
- Opacity is set from the slider value (mapping in §4.2).
- Touches pass through the overlay to whatever app is underneath.
- Covers the status bar area and stays applied across rotation.
- Survives the activity being closed; it is owned by a foreground service (§4.3).

### 3.3 Persistent notification

While dimming is active, a notification is shown (required for foreground
services) with:

- A custom layout (`DecoratedCustomViewStyle`). Notifications cannot hold
  real sliders, so each control is a bar of 10 tappable segments; tapping a
  segment sets that value (10%–100%).
- Collapsed: the dim bar, its value and **Stop**.
- Expanded: the dim bar, the filter strength bar (only while a filter is on,
  drawn in the filter's color) and **Turn off**.
- Title and text (`Dimming at 45% · Red light filter`) are still set for the
  lock screen and accessibility.
- Tapping the notification body opens the main screen.

### 3.4 Persistence

- Save the last slider value, the selected color filter, the filter strength
  and the Extra dark setting to `SharedPreferences`.
- On app launch, restore all of them.
- The overlay **always starts off** when the app is launched; the first
  control change starts it. If the service is already running (the user left
  the app and came back), the ring shows it as on.
- Dimming never restarts after a power-off or reboot (§3.5).

### 3.5 Safety: never leave the user stuck in the dark

- The main screen controls must always stay usable. The app's own activity
  is drawn under the overlay too, but the opacity cap (§4.2) keeps it readable.
- The notification "Stop" action is always available.
- The color filter shares the overlay's 0.8 opacity cap (§4.2.1), so it can
  never block touches either.
- Extra dark (§4.2.2) is the one layer past the cap. It is fixed at 0.8, so at
  100% dim the screen keeps 4% of its brightness, still enough to find the
  controls, and it uses a trusted overlay that never blocks touches.
- Dimming never survives a power-off. `DimService` stops on `ACTION_SHUTDOWN`
  (which also removes the Extra dark layer), it is `START_NOT_STICKY`, and
  nothing starts it at boot, so the phone always comes back at normal
  brightness and the user can turn Dimsplay back on from there.
- Optional (later): a "panic" reset — if the app is opened and the slider is at
  100%, show a large "Reset" button.

### 3.6 Settings screen

Opened from the gear on the main screen.

- **Accent color:** four presets plus a color wheel and hex field, all free.
- **About:** Privacy Policy (opens
  https://pocketstudiosllc.github.io/Website/privacy.html), Privacy options
  (only where the user's region requires it, §4.6), Contact support (email to
  pocketstudiosllc@gmail.com), and the version with "Pocket Studios LLC".

---

## 4. Technical design

### 4.1 Stack

| Item | Choice |
|------|--------|
| Language | Kotlin |
| UI | Jetpack Compose (Material 3) |
| Min SDK | 26 (Android 8.0) — required for `TYPE_APPLICATION_OVERLAY` |
| Target / Compile SDK | 35 |
| Build | Gradle (Kotlin DSL), Android Gradle Plugin |
| Output | Signed release `.apk` |
| Dependencies | AndroidX core, Compose BOM, Activity Compose, AndroidX Fragment, Google Mobile Ads Next-Gen SDK (§4.6). No other third-party libraries. |

### 4.2 Dimming method

**Primary method: overlay window.**

- Add a `View` with a black background via `WindowManager` using
  `TYPE_APPLICATION_OVERLAY`.
- Window flags: `FLAG_NOT_TOUCHABLE`, `FLAG_NOT_FOCUSABLE`,
  `FLAG_LAYOUT_IN_SCREEN`, `FLAG_LAYOUT_NO_LIMITS`.
- Pixel format `PixelFormat.TRANSLUCENT`; size `MATCH_PARENT` × `MATCH_PARENT`.
- On API 28+, set `layoutInDisplayCutoutMode` to `SHORT_EDGES` (or `ALWAYS` on 30+) so the overlay also covers the notch area.

**Opacity cap (important):** On Android 12+ the system blocks touches from
reaching apps under an overlay whose opacity is above **0.8**
(`InputManager#getMaximumObscuringOpacityForTouch`). Above that, the phone
stops responding to touch. So:

```
overlayAlpha = (slider / 100f) * 0.80f
```

Slider 100% maps to alpha 0.80. This is a hard limit in code, not a setting.

#### 4.2.1 Color filters

The overlay view's color carries the filter; the window alpha still carries
the opacity, so the 0.8 cap applies to the combined result.

| Filter | Tint | Purpose |
|--------|------|---------|
| Blue light | `#FF9329` (warm amber, about 1900 K) | Cuts blue light in the evening |
| Red light | `#FF0000` | Keeps night vision; removes most green and blue |

The result behaves like a tint layer at `strength / 100 × 0.8` with the black
dim layer (`level / 100 × 0.8`) on top, folded into one color and alpha:

```
dim     = level / 100 × 0.8
tint    = filter == Off ? 0 : strength / 100 × 0.8
alpha   = 1 − (1 − dim)(1 − tint)            // capped at 0.8
color   = tintColor × (1 − dim) × tint / alpha
```

With the filter off this is the plain black overlay from §4.2. The math is in
`data/DimLevel.kt` (`overlayLook`) and is unit-tested.

#### 4.2.2 Extra dark (accessibility overlay)

The 0.8 cap applies to untrusted overlays. Windows of type
`TYPE_ACCESSIBILITY_OVERLAY`, drawn by an enabled accessibility service, are
trusted and left out of that check, so they can darken further without
blocking touches.

- `ExtraDarkService` is an `AccessibilityService` that listens to no events,
  has no capabilities and cannot read window content. Its only job is to add
  a black `TYPE_ACCESSIBILITY_OVERLAY` window at alpha **0.8** while dimming
  runs with Extra dark on, and remove it otherwise.
- It stacks on top of the dim overlay: at 100% dim the screen keeps
  `0.2 × 0.2 = 4%` of its brightness instead of 20%.
- Turning the switch on first shows a disclosure dialog (Google Play's
  prominent disclosure for the Accessibility API): the service only draws a
  dark layer, reads nothing on screen, and sends nothing off the device. Only
  "Agree and continue" opens Accessibility settings.
- The user enables it once in Accessibility settings. On Android 13+, a
  sideloaded APK must first be allowed "restricted settings" (App info → ⋮ →
  Allow restricted settings), or the switch in Accessibility settings is greyed out.
- If the user disables the service, the Extra dark switch shows off and its
  caption asks them to enable it again.
- The Play release needs the accessibility-use declaration in Play Console,
  which may not be approved for this purpose.

### 4.3 Components

```
MainActivity (Compose UI)
   │  start/stop/update intents
   ▼
DimService (foreground service)
   ├── OverlayController   → adds/updates/removes the overlay view via WindowManager
   ├── NotificationHelper  → builds the persistent notification and its actions
   └── DimPrefs            → reads/writes level, color filter, filter strength
```

- **`DimService`**
  - Foreground service, `foregroundServiceType="specialUse"` (Android 14+),
    with a `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` explaining "screen dimming overlay".
  - Intent actions: `ACTION_START`, `ACTION_STOP`, `ACTION_SET_LEVEL(level)`,
    `ACTION_STEP(+/-10)`.
  - Removes the overlay in `onDestroy()`.
- **State sharing**: level, filter and filter strength live in `StateFlow`s
  (`DimState`) so the sliders stay in sync when the level is changed from the
  notification, and the overlay follows every control live.

### 4.4 Permissions

| Permission | Why | How it is granted |
|------------|-----|-------------------|
| `SYSTEM_ALERT_WINDOW` | Draw the overlay over other apps | User enables it in settings via `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`; check with `Settings.canDrawOverlays()` |
| `FOREGROUND_SERVICE` | Keep the overlay alive | Normal permission (granted at install) |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Android 14+ FGS type | Normal permission |
| `BIND_ACCESSIBILITY_SERVICE` (on `ExtraDarkService`) | Extra dark layer past the 0.8 cap (§4.2.2) | An in-app disclosure (what the service does and does not access) must be accepted first; then the user enables "Dimsplay Extra dark" in Accessibility settings |
| `POST_NOTIFICATIONS` | Show the controls notification (Android 13+) | On first start, an in-app explanation, then the runtime prompt; dimming still works if denied |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Load the banner ad (§4.6) | Normal permissions, merged in from the ads SDK |
| `com.google.android.gms.permission.AD_ID` | Ad serving by the ads SDK | Normal permission, merged in from the ads SDK |

Network access is used only by the ads SDK. Dimsplay's own code makes no
network requests.

### 4.5 Edge cases

| Case | Behavior |
|------|----------|
| Overlay permission revoked while running | Service catches the failure, stops itself, and the UI shows the permission banner |
| Rotation / screen-size change | Overlay is `MATCH_PARENT`, so it resizes automatically |
| App swiped from recents | Service keeps running; the notification is still shown |
| Service killed by the system | Overlay disappears (safe failure). No automatic restart in v1 |
| Slider dragged quickly | Update `alpha` and color on the existing view; never remove and re-add the overlay per frame |
| Screenshots / screen recording | The overlay will appear in captures. Documented as a known limitation |
| No internet connection | The app works fully; the banner is not shown and takes no space. Failed ad loads are retried with backoff (15 s, doubling up to 5 min) and the banner appears once a load succeeds |

### 4.6 Ads

- One anchored adaptive banner from the Google Mobile Ads Next-Gen SDK
  (`com.google.android.libraries.ads.mobile.sdk`), shown at the bottom of the
  main screen above the navigation bar. No other ad formats.
- **Consent first.** On every launch the activity refreshes consent with
  Google's User Messaging Platform (`ads/Ads.kt`): `requestConsentInfoUpdate`,
  then `loadAndShowConsentFormIfRequired`, which shows the GDPR (EEA, UK,
  Switzerland) or U.S. state privacy message published in AdMob. The ads SDK
  is initialized, on a background thread, only once `canRequestAds()` is true,
  and the banner is requested only after that.
- Settings → About shows **Privacy options** when UMP reports
  `privacyOptionsRequirementStatus == REQUIRED`; it opens
  `showPrivacyOptionsForm()` so users can change or withdraw consent.
- Debug builds treat the devices listed in `src/debug/res/values/ump_debug.xml`
  as being in the EEA, to test the consent form.
- Ads never block or delay dimming. Every app feature works offline.
- **Data:** Dimsplay itself does not collect, store or send any user data.
  The ads SDK does send device data, such as the advertising ID, IP address
  and device information, to Google to serve ads. The Google Play data safety
  form and the privacy policy disclose this (see `PolicyGuideLine.txt`).
- Ads are not child-directed: the app is for users 13+.
- Debug builds use Google's demo app ID and banner unit ID
  (`src/main/res/values/admob.xml`), which only serve test ads. Release builds
  override them with Dimsplay's live AdMob IDs (`src/release/res/values/admob.xml`).

---

## 5. Non-functional requirements

- **Responsiveness:** visible change within one frame (≈16 ms) of slider movement.
- **Battery:** no polling or wake locks. Idle CPU use is about zero while dimming.
- **Size:** release APK < 3.5 MB, with R8 minification and resource shrinking on
  (about 3 MB with the ads SDK).
- **Accessibility:** the slider has a content description and announces its
  value. All controls are at least 48 dp touch targets.
- **Theming:** follows system light/dark mode.
- **Localization:** all strings in `strings.xml` (English only for v1).

---

## 6. Project structure

```
Dimsplay/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/pocketstudios/dimsplay/
        │   ├── MainActivity.kt
        │   ├── ui/DimScreen.kt
        │   ├── service/DimService.kt
        │   ├── service/OverlayController.kt
        │   ├── service/NotificationHelper.kt
        │   └── data/DimPrefs.kt
        └── res/ (strings, icons, themes)
```

Application ID / package: `com.pocketstudios.dimsplay`.
Repository: https://github.com/Malverma/Dimsplay
App label: **Dimsplay**. Launcher icon: the dim level ring in the app's indigo palette.

---

## 7. Build & distribution

- Debug build: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- Release build: `./gradlew assembleRelease`, signed with a local keystore
  configured through `keystore.properties`. The keystore and that file are git-ignored.
- Install: `adb install app-release.apk`, or copy the file to the device and
  allow "Install unknown apps".

---

## 8. Testing & acceptance criteria

### 8.1 Acceptance criteria

- [ ] On first launch without the overlay permission, the banner is shown and the button opens the correct settings page.
- [ ] After granting the permission and moving the slider, the screen darkens visibly.
- [ ] Moving the slider changes darkness live. 0% shows no visible tint, and 100% is clearly darker than the system minimum.
- [ ] With dimming at 100% on Android 12+, touches still reach the apps underneath.
- [ ] Dimming stays on after pressing Home and opening another app.
- [ ] The notification shows the current level, and its segments and Stop work. The in-app sliders follow these changes.
- [ ] Stop / Turn off in the notification removes the overlay completely.
- [ ] Reopening the app restores the last slider value, color filter and filter strength, and dimming starts off.
- [ ] Choosing Blue light tints the screen amber; choosing Red light tints it red. The strength slider changes the tint live.
- [ ] With dim and filter both at 100% on Android 12+, touches still reach the apps underneath.
- [ ] The notification shows a segmented dim bar, plus a filter bar while a filter is on; tapping a segment sets that value.
- [ ] Moving the dim slider starts the overlay; setting dim to 0% with no filter and Extra dark off stops it.
- [ ] Turning on Extra dark opens Accessibility settings the first time; once enabled, the screen goes visibly darker than 100% dim alone, and touches still work.
- [ ] No crash when rotating, when revoking the permission while dimming is on, or when the notification permission is denied.
- [ ] Picking a filter while the overlay is off starts it.
- [ ] In portrait, all controls are visible without scrolling, with and without the permission banner.
- [ ] With internet, a banner ad appears at the bottom of the screen.
- [ ] With no internet, the app works fully and no empty space is shown where the ad would be. Turning the connection back on shows the banner without restarting the app.

### 8.2 Test matrix

Run the manual tests on emulators or devices running API 26, 30, 33 and 35
(the last two cover the notification-permission and FGS-type changes).

### 8.3 Automated tests

- Unit tests: slider-to-alpha mapping (including the 0.8 cap) and the combined dim + filter color and alpha.
- Compose UI test: slider value label updates, the ring shows the overlay state, the Extra dark switch reflects state, and the filter strength slider appears only with a filter selected.

---

## 9. Future work

- Quick Settings tile to toggle dimming.
- Schedule (start/stop at set times).
- Google Play release. This would need a review of the overlay and
  special-use foreground service policies.

---

## 10. Decisions

| Question | Decision |
|----------|----------|
| Resume dimming on app launch? | No. Dimming always starts off. |
| Minimum Android version | 8.0 (API 26). |
| System-brightness Extra dim? | Removed: lowering system brightness through `WRITE_SETTINGS` did not work on the phones tested. |
| On/off switch? | Removed: the controls start the overlay, and it stops when nothing is left to draw. |
| Darker than the 0.8 cap? | Yes, through Extra dark, an accessibility overlay (§4.2.2). |
| Color filters? | Yes: Blue light and Red light, drawn by the overlay (§4.2.1). |
| App name | Dimsplay. |
| Icon / palette | The app keeps its original palette (`#0E0F13` background, `#A78BFA` accent). The launcher icon is the dim ring in lavender `#8B85FF` on a `#1F1D3A` background, matching the Test-Bed app icon. |
| Application ID | `com.pocketstudios.dimsplay` (Pocket Studios LLC). It can never change once on Google Play. |
| Paid unlock? | No. The Premium tab was removed; every color is free and the ad banner always shows. |
| Backups? | Off: `allowBackup="false"` plus `data_extraction_rules.xml`, so settings never leave the device. |
| Compliance | Follows `PolicyGuideLine.txt` (Pocket Studios privacy rules): UMP consent, in-app privacy policy, privacy options and support contact, disclosures before sensitive permissions. |
