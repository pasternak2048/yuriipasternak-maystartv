---
name: tv-launcher-platform
description: On-demand engineering guidance for Android TV HOME integration, package discovery, external channels and safe device setup.
---
# TV Launcher Platform
Capability only; no role or gate authority. Activate for platform-sensitive launcher work.
- Inspect manifest, SDK, package visibility, exported components and intent resolution. HOME candidacy is not proof of default launcher selection. Distinguish HOME from LEANBACK_LAUNCHER and ordinary launch activities.
- Discover launchable apps through appropriate intent queries; prefer TV entry points, handle missing banners, disabled activities, package updates, and launch failures. Avoid broad package visibility permission unless demonstrably required and approved.
- Probe TvProvider/TvContract access with actual permission and runtime evidence; distinguish own vs other apps' data, preview channels, Watch Next and live TV. Report denied or unavailable data explicitly; no fabricated cards or bypasses.
- Record device model, OS/API, OEM, selected HOME handler and permission state. Emulator evidence does not establish OEM compatibility.
- Use read-only ADB diagnostics first. Device mutations require explicit task authorization and a selected target. Never disable/uninstall stock HOME automatically. Provide verified, reversible instructions where supported; preserve fallback access to settings and original launcher.
- Inspect Gradle/JDK/SDK tooling before choosing versions; use stable compatible dependencies. Build success does not prove HOME, focus or provider behavior.
