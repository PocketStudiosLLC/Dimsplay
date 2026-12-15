# Dimsplay

Android app that dims the screen below the system's minimum brightness by drawing a
translucent overlay over every app. The overlay can also act as a blue light filter
(warm amber) or a red light filter. See [SPEC.md](SPEC.md) for behavior and
[docs/design](docs/design/DESIGN_SPEC.md) for the design spec.

## Build

Requires JDK 17 and the Android SDK (platform 36). Point Gradle at the SDK with
`ANDROID_HOME` or a `local.properties` file containing `sdk.dir=/path/to/sdk`.

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # JVM unit tests
./gradlew connectedDebugAndroidTest  # Compose UI tests, needs a device or emulator
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Release

Create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=dimsplay.jks
storePassword=...
keyAlias=dimsplay
keyPassword=...
```

Then run `./gradlew bundleRelease` for the Play Store bundle
(`app/build/outputs/bundle/release/app-release.aab`), or `./gradlew assembleRelease` for a
sideloadable APK (`app/build/outputs/apk/release/app-release.apk`). Without that file the
release build is unsigned.

Release builds serve live ads (`app/src/release/res/values/admob.xml`); debug builds serve
Google's test ads. Don't tap ads in a release build on your own device.

Keep the keystore and its passwords backed up somewhere safe. Updates to an installed app
must be signed with the same key, so losing it means users have to uninstall and reinstall.

## Install on a phone

1. Copy `app-release.apk` to the phone, or run `adb install app-release.apk`.
2. Allow your file manager or browser to "Install unknown apps" when Android asks.
3. Open Dimsplay, tap **Grant permission**, and enable "Display over other apps" for it.

## Known limitations

- The overlay shows up in screenshots and screen recordings.
- The dim overlay is capped at 80% opacity, because Android 12+ blocks touches under
  darker overlays. **Extra dark** goes further through an accessibility overlay, which
  must be enabled once in Accessibility settings. On Android 13+, a sideloaded install
  first needs App info → ⋮ → **Allow restricted settings**.
- Dimming always turns off when the phone powers off and does not resume after a reboot,
  so the phone always starts at normal brightness.
