# MAY-004 implementation and limitations

Based on MAY-003. Unified app inventory, horizontal/grid layout, local content channel selection and order, settings dialog and migration of config_v1. Removed old group model and legacy screens. Existing unrelated preferences are retained; legacy RECENT sort falls back to alphabetical.

Native content uses read-only public Android TV provider queries (API 26+). No EPG permissions or privileged access are requested. Provider access is device-dependent; standard third-party apps may see no cross-package rows. Google TV private recommendations, YouTube history and Spotify history are not guaranteed. No fabricated content or provider writes. Artwork currently supports accessible content/resource URIs only. Provider query currently occurs at ViewModel initialization; live refresh, provider ad filtering, stable identity across provider database reset and comprehensive artwork caching require further work. Do not treat this as verified provider support.

Settings uses TV Material buttons and a modal right-side layout. Existing settings gear asset retained; full Material icon audit, exit animation and device focus verification remain pending.

Build and tests not run in this environment. Validate with assemblePerformance and testDebugUnitTest, upgrade over existing installation, both layouts, hidden apps, ordering, modal Back/focus, and actual provider rows on physical Android TV/Google TV. Do not merge until verified.
