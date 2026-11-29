# MAY-005 Streamer investigation

## Stock Dashboard invocation

The tested Google TV Streamer (`kirkwood`) ran Android 14/API 34, build `UTTK.260317.003`. Google TV Home `com.google.android.apps.tv.launcherx` was version `1.0.1022477184`, code `844979`, and held both HOME and SYSTEM_TELEVISION_NOTIFICATION_HANDLER.

ADB key event 176 switched the focused window and activity from `home.HomeActivity` to `dashboard.DashboardHandler`. Back restored Home. The installed manifest identifies the handler as an exported alias for the private DashboardActivity, protected by the signature-only `android.permission.STATUS_BAR_SERVICE`. Both `android.app.action.OPEN_NOTIFICATION_HANDLER_PANEL` and `android.app.action.TOGGLE_NOTIFICATION_HANDLER_PANEL` resolve to this alias. The `android.intent.action` variant did not resolve. ADB key injection is available to the shell. Maystar uses the public Android Settings action for its system gear.

## Visual measurements

The screenshot viewport was 1920 × 1080 at 320 dpi. The Dashboard body spanned about 544 × 1016 px (272 × 508 dp), with 48 px trailing and 32 px vertical margins. The APK drawable specifies a 20 dp corner radius. The two-column tiles were about 242 × 108 px with 12 px spacing and a 24 px panel inset. The focused gear was about 62 px across. Sampled colors include panel `#131D23`, tiles `#1B262C` and `#1C262C`, and focused gear `#CCE8FF`. The APK maps the panel color to a bundled Google TV resource. The traced stock code requests a 0.60 scrim. Font sizes, elevation, and theme variants were not established.

The stock app menu was reached with the D-pad Menu key on a focused app card. It displayed a full-screen app preview and large right-aligned actions. A focused action was about 562 × 110 px, and the selected move-mode card was enlarged and accompanied by directional indicators. Maystar retains its compact anchored menu, app metadata actions, and distinct focus treatment. Stock captures stayed on the local machine under `artifacts/may005-runtime`.

## Motion evidence

Frame timestamps and pixel sampling showed approximately 200 ms of prominent entry motion and approximately 300 ms of visible exit, limited by recording cadence. The body entered from the right, traveling at least 282 px in the tracked portion while fading in and decelerating. Its trailing fade showed negligible horizontal displacement. The installed APK showed a code-driven 300 ms entrance with a front-loaded cubic interpolation, and an XML exit using the device's 500 ms long-animation duration with alpha fade and a small translation. The device returned 1.0 for all three animation scales. Visible duration differs from authored duration when the tail is close to fully settled or transparent.

Maystar uses one WindowManager animation for each direction, with a public Android interpolator, a 200 ms slide and fade entrance, and a 300 ms fade exit. Its recording showed about 180–200 ms of visible entry and 250–300 ms of visible exit across two cycles. The settled body measured 543 px wide, down from 576 px, with the same 48 px trailing inset as stock. Maystar's public Android dynamic palette produced a `#191B23` panel on this device. Google TV's individual tile transitions and reversal under alternate animation scales remain unverified.

## Optimized build and device measurements

The R8-minified, non-debuggable performance APK built successfully. All 31 unit tests passed. Lint reported zero errors, 119 warnings, and one hint. The tested APK SHA-256 was `6765B1255982E78CB9A65BDCBB8118F87CD1A93B9121A80FF2ABFBD750BDDACF`.

The initial Maystar sample was built from commit `3a23164`. The following short `gfxinfo` samples ran three open/Back cycles without screen recording, on the same Streamer and firmware.

| Surface | Frames | Janky | p95 frame time | Missed Vsync | Slow UI thread | GPU p95 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Stock Dashboard | 52 | 7 (13.46%) | 150 ms | 7 | 5 | 5 ms |
| Maystar before | 42 | 6 (14.29%) | 125 ms | 0 | 6 | 4 ms |
| Maystar after | 48 | 12 (25.00%) | 129 ms | 1 | 12 | 6 ms |

The sampled Maystar jank increased. Small sample sizes and different scene contents limit the comparison. The timings do not establish sustained frame rate or a RenderThread bottleneck.

Injected D-pad OK and gamepad A long presses left the popup open after release. A two-second D-pad chord also left the menu open. A subsequent OK activated Move, directional input kept focus on the moving app, and Back canceled the draft. A separate short OK launched Nova Video Player. Popup, grid, move mode, and Settings and Apps submenu screenshots show readable focus treatment on the standard 1080p viewport. No physical remote model matrix, exhaustive content channel focus audit, or alternate Android animation-scale test was completed.

In grid mode, Nova Video Player moved one column left, saved with OK and stayed there after a cold restart. The test restored its original visible placement. In rail mode, D-pad input moved the focused app and Back canceled the draft. The original alphabetical grid settings were restored after the tests.
