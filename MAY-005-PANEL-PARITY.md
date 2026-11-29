# Google TV dashboard proportions and motion

The panel uses an estimated 30% viewport width (280–420 dp, constrained to available width), 2.5% trailing margin, 4.5% top/bottom margin, 22 dp corner radius, compact two-column tiles and the existing public system dynamic palette. These are visual estimates from supplied photos, not extracted Google TV private resources. The system dashboard is not a public reusable component.

Use the native Android WindowManager animation mechanism for opening AND closing; remove the former Compose entry-only translation to avoid competing animations. App-owned XML resources specify a slide from/to the right with public platform Material interpolators. This is not the proprietary Google TV animation. Android window animation scale applies; Maystar motion-off requests no window animation. Native dim-behind is 0.32. No new dependencies or private APIs.

Validate actual panel bounds against a device screenshot, focus restoration, all submenu labels, entry and exit (including remote Back), motion-off and system animation-scale settings. Android compilation and device tests were not executed.
