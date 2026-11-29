# Device compatibility

Maystar declares a HOME candidate and a separate Leanback entry point. Android 6/API 23 is the build minimum. This sets the install floor, while remote behavior, settings surfaces and HOME selection depend on the device firmware.

## Select or restore a launcher

Before changing HOME, record the current default and list the candidates.

```text
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

Where available, choose Maystar in the system Home app setting or the HOME chooser. Android 10 and later provide a HOME role on devices that expose it and allow selection. On a test device that supports the package-manager command, use:

```text
adb shell cmd package set-home-activity --user current com.yp.maystar.tv/.MainActivity
adb shell input keyevent KEYCODE_HOME
```

Use the system Home app setting to select the original launcher again. If you used ADB, rerun the same set-home-activity command with the original component you recorded before changing HOME. Recheck the resolved component and press HOME. If the system refuses the change, keep the system default and open Maystar from the TV app list. Manufacturer restrictions, managed profiles and firmware updates can affect these paths. No root, launcher disabling or package removal is required.

[Android RoleManager](https://developer.android.com/reference/android/app/role/RoleManager)

## MAY-001 device observations

| Device | Runtime observations |
| --- | --- |
| Google TV Streamer, Android 14 / API 34 | Debug installation, cold startup and Ukrainian UI verified. D-pad reached an app card and its held-OK menu. Open launched Android TV Settings and Back restored focus to that card. Down moved from a blank channel name to Cancel. An explicit MAIN/HOME intent returned Maystar from Settings to its home screen. Maystar appeared in the HOME candidate list and the stock Google TV launcher remained the default. |
| Android TV API 36 emulator | Debug installation, cold startup, ordinary app install/update/removal, held-OK actions, app launch/return focus, favorite creation and custom channel creation and reordering verified. After the shell reported successful Maystar HOME role assignment, HOME resolution and the HOME key continued to open the stock launcher. The original role was restored. An explicit MAIN/HOME intent returned Maystar from Settings to its home screen. |

An emulator or vendor build can report successful role assignment while continuing to resolve HOME to its bundled launcher. Confirm the resolved component and behavior of the HOME key before relying on a switch.

On the API 36 emulator, the Clock setting and custom channel order survived a force-stop and cold restart. Maystar cold-started and opened channel management while the emulator firewall denied network access to its app UID. D-pad checks also covered manual app reordering, app hide and recovery, editing channel membership, and deleting a custom channel.

After a full emulator reboot, Clock Off and the hidden Favorites row remained applied. A temporary corrupt preferences file displayed the launcher data error message on startup. The original test preferences were restored afterward.

## External content

Android TV's TvProvider and TvContract define TV Input Framework channel and program data. Android 8 introduced Preview Channels, Preview Programs and Watch Next APIs that apps can use to publish eligible content under their own package. The AOSP provider scopes ordinary queries to the caller, with limited exceptions for searchable TV listings where applicable. The full EPG permission is restricted to signature or privileged apps. Becoming the selected HOME app is insufficient to grant it.

Google TV Continue Watching has additional publisher certification and processing requirements. Apps and manufacturers decide which publication mechanisms they support. Maystar uses a provider boundary for future supported integrations. The built-in application channels work independently of provider availability.

- [Android TV Preview Channels and Watch Next](https://developer.android.com/training/tv/discovery/recommendations-channel)
- [AOSP TvProvider query enforcement](https://android.googlesource.com/platform/packages/providers/TvProvider/+/refs/heads/master/src/com/android/providers/tv/TvProvider.java#2029)
- [AOSP permission declarations](https://android.googlesource.com/platform/packages/providers/TvProvider/+/refs/tags/android-17.0.0_r1/AndroidManifest.xml)
- [Google TV Continue Watching](https://developer.android.com/training/tv/discovery/watch-next-add-programs)

## MAY-002 visual and motion validation

The debug APK ran on Google TV Streamer Android 14 (API 34) and the Android TV API 36 emulator. The Streamer captures show the black and graphite theme, banner artwork, horizontal scrolling, row changes, and the shift from neutral to app-derived color. On the emulator, controlled red and green fixtures exercised rapid focus changes. Its final expected green frame matched the settled frame after the rapid sequence. The final APK also passed held OK, Back, exact tile focus after app return, and cold-restart persistence of Strong ambient and Motion Off.

In one matched-input All apps sample on the Streamer, the old debug build reported 27 janky frames out of 66 with p95 at 85 ms. The reviewed MAY-002 debug build reported 46 out of 77 with p95 at 105 ms. GPU p95 went from 18 ms to 9 ms. A short ADB input trace can expose missed deadlines, while sustained 60 FPS and performance on lower-memory TVs still need longer measurement. The screenshots and screen recording show the visual behavior exercised.

Three warmed All apps trials per ambient mode on MAY-002 had a median p95 of 89 ms in both Off and Subtle. The trial ranges were 81–109 ms in Off and 81–101 ms in Subtle. These traces leave the cause of the remaining UI deadline misses unresolved. A profileable build and a device trace can isolate input delivery, Compose work, and rendering.

[Android TV focus guidance](https://developer.android.com/design/ui/tv/guides/styles/focus-system)

## Native settings and accounts

The header gear opens the television's native Settings activity. The profile icon opens the system's account settings, with native Settings as a fallback. On the tested Google TV Streamer firmware, the Settings activity uses the full Google TV settings interface. The remote's Settings key opens the stock dashboard through a handler protected by the signature-level `android.permission.STATUS_BAR_SERVICE` permission. Hold OK on Maystar's gear to open Maystar preferences.

Android protects the connected Wi-Fi name with foreground precise location permission. Maystar only requests it when the user selects the Wi-Fi control. It reads the current connection while the launcher is in use, without scanning for networks or storing the network name. Android may withhold the name when location services are disabled or the device has no active Wi-Fi connection.

[Android WifiInfo reference](https://developer.android.com/reference/android/net/wifi/WifiInfo)

After the Home motion follow-up, three warmed D-pad trials on the same Streamer reported frame-time p95 values of 85, 73, and 73 ms. The comparable MAY-002 Subtle trials reported 101, 89, and 81 ms. Missed deadlines still occurred in the follow-up.
