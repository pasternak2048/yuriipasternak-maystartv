---
name: maystar-context
description: Product requirements and protected invariants for Maystar TV; use on demand for launcher-specific work.
---
# Maystar TV Context
Greenfield native Android TV / Google TV launcher. Proposed directory AndroidStudioProjects/MaystarTV; display name Maystar TV; proposed application ID com.maystar.tv. Verify actual repository and Gradle configuration before treating proposals as implemented facts.

Product: Zero Ads. Zero Bloat. Full Control. Offline-first, local configuration, no tracking, mandatory accounts or mandatory Google services. Premium cinematic dark TV UI inspired by Google TV without copying proprietary assets. English and Ukrainian initially.

Core surfaces: installed TV applications, launch intents, favorites, recent launches within Maystar, custom channels, manual order, visibility, persistent settings, optional hero and clock. External content channels and Watch Next are conditional on demonstrated platform access; never fake provider data. Keep content channels distinct from live broadcast channels unless explicitly scoped.

TV navigation: D-pad/OK/Back, visible focus, deterministic row transitions, scroll to focus, restoration after external app return and data changes. No touch-only paths. User-owned configuration must survive restart/reboot. Keep package identity separate from display labels and handle uninstall/update gracefully.

Platform: verify HOME eligibility/default launcher behavior per Android version and OEM. Never silently disable the stock launcher. Document reversible device-specific setup; root is not a core requirement. Treat inaccessible external provider data as unsupported, not a reason to request broad privileges.

Preferred stack: Kotlin, Compose for TV, TV Material3, coroutines/Flow, DataStore; use Room/DI only when justified. Gradle and actual implementation are authoritative. No backend or Docker. Do not claim existing files, classes, or APIs before inspection.
