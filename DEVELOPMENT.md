# Development

Open this folder as a Gradle project in Android Studio with support for AGP 9.4 and SDK 37. Use the IDE-bundled JDK or JDK 17+, install Android SDK 37 and Platform Tools, and set the Android SDK path in Android Studio or via ANDROID_HOME. Keep machine-specific settings out of Git. The wrapper verifies the Gradle distribution checksum.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.yp.maystar.tv/.MainActivity
```

On macOS or Linux invoke `./gradlew`. If several devices are connected, pass `-s SERIAL` to adb. Use a dedicated test device or emulator and keep the stock launcher enabled.

## TV acceptance checks

1. Launch Maystar as a TV app. Verify empty and populated states, Leanback and ordinary app entries, and disabled/unavailable app handling.
2. Navigate each row, context menu and management screen by D-pad, OK, held OK and Back. Verify focus after opening an app, on package removal and after sleep/wake.
3. Install, update and remove a test app while Maystar is visible, then repeat with Maystar in the background.
4. Create, rename, hide, show, reorder and delete a channel. When naming a channel, dismiss the TV keyboard with Back, move Down to Save, and press OK. Add, remove and reorder the channel's apps. Check favorites, alphabetical and recent sorting, and hidden-app recovery.
5. Change personalization, restart Maystar, and reboot the device. Check persisted settings, then restore defaults. Repeat core actions with connectivity disabled.
6. Test HOME selection and return to the original launcher following [device compatibility](DEVICE_COMPATIBILITY.md).
