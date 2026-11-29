# MAY-003 — Animation pipeline

Base: 5768da64e15f23e77d6ac9ffa30cb0a72026f4c0.

## Static findings and changes

- Keep ambient draw modifier attached; fade intensity on genuine loss, retain hue during transient null focus, remove 140 ms delay on focus gain. Use 40 ms grace only on loss while active.
- One spring progress drives card scale, border opacity and background; immediate focused z-order is intentional. Motion-off preserves immediate feedback.
- Prevent redundant focus restoration on missingFocus true-to-false. Retain explicit restoration scrolling and ordinary Compose focus navigation until runtime traces show a conflict.
- Cache accent colors separately from bitmap cache. Drawable identity invalidation and global render mutex remain pending profiling.

## Verification pending

No Android SDK or device available in the implementation environment. No frame-rate claim.

Run on baseline and candidate with the same TV, build type, refresh rate and app inventory:

```sh
./gradlew testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.yp.maystar.tv/.MainActivity
adb shell dumpsys gfxinfo com.yp.maystar.tv reset
# Repeat rapid D-pad navigation horizontally and vertically.
adb shell dumpsys gfxinfo com.yp.maystar.tv framestats > maystar-framestats.txt
```

Test ambient off, motion off, cold/warm artwork, both enabled, header navigation, repeated focus changes, dialog return, app launch/return, app removal, row reorder and same package in multiple rows. Capture Perfetto FrameTimeline where supported and compare frame counts, missed deadlines and percentiles. On 60 Hz the nominal budget is 16.67 ms. Capture video for flicker and clipping, not as a substitute for timing.

Remaining: runtime confirmation of root causes, instrumentation and measured performance, cache invalidation on package discovery, GPU uploads, and scroll/focus ordering. Do not merge solely on static checks.

## Follow-up: horizontal app-row scrolling

The first fix did not resolve reported horizontal scrolling glitches. The candidate now separates interactive/focus bounds from the scaled artwork layer, and applies a row-local BringIntoViewSpec with a 30% center pivot. This follows Android's current TV lazy-layout guidance; no second animateScrollToItem loop is introduced. Explicit restoration still uses scrollToItem for an offscreen saved target. Vertical scrolling policy is unchanged.

Test rows with 1, 3, 10 and 50 apps, all three card sizes, held D-pad left/right, immediate reversal, first/last item, vertical row entry/exit, dialog dismissal and external launch/return. Verify that the focused item stays visible, the focus line is stable away from list boundaries, and scale does not move the scroll target. Compare cold/warm artwork and ambient on/off. Unit tests cover pivot math, not runtime animation or focus bounds; device verification remains mandatory.

## Global low-frame-rate report — optimized build and rendering changes

User reports all animations appear ~15 FPS; this is not a measured frame rate. Prior scrolling fixes did not solve the symptom. Debug Compose performance is not representative of optimized builds. Added a local-only non-debuggable R8-optimized, debug-signed performance variant. It retains the same package and settings; do not distribute this APK as a production release.

Run on the same TV (Windows):
```powershell
.\gradlew.bat assemblePerformance
adb install -r app/build/outputs/apk/performance/app-performance.apk
adb shell am force-stop com.yp.maystar.tv
adb shell am start -n com.yp.maystar.tv/.MainActivity
adb shell dumpsys gfxinfo com.yp.maystar.tv reset
# Navigate repeatedly for 15 seconds, then:
adb shell dumpsys gfxinfo com.yp.maystar.tv > maystar-performance.txt
adb shell dumpsys gfxinfo com.yp.maystar.tv framestats > maystar-performance-frames.txt
adb shell dumpsys display > maystar-display.txt
```

Compare the same sequence in debug and performance APKs, with ambient enabled and disabled (existing settings). Record display refresh rate, total frames, janky frames, percentiles and missed Vsync. Check TV system UI smoothness for comparison. The performance build is profileable via shell on API 29+. No telemetry.

Rendering candidate isolates the card outline in a lightweight layer, keeps artwork out of the per-frame drawing callback, combines clipping and scaling, and rasterizes the ambient gradient once per viewport into a small filtered texture. These are hypotheses to reduce CPU/GPU work, not measured fixes. Verify banding, border appearance, layout and focus. If performance remains poor, collect Perfetto FrameTimeline and determine main-thread versus RenderThread/GPU bottleneck before further changes.
