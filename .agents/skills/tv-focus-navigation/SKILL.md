---
name: tv-focus-navigation
description: On-demand TV interaction engineering and validation for D-pad navigation, lazy rows, focus restoration and remote-only workflows.
---
# TV Focus Navigation
Capability only; use the active role output contract.
- Define initial focus and directional transitions between top navigation, hero, channels, cards, settings and dialogs. Every action must be reachable by remote alone.
- Use stable identity for focus restoration. Handle removed/hidden/reordered items, empty rows, lazy composition and asynchronous data. Define deterministic fallback when a prior item no longer exists.
- Distinguish focused, selected, pressed and persisted state. Avoid focus jumps, hidden focus, traps and competing focus requests. Back dismisses the current layer before leaving it; long press must not also trigger short press.
- Test D-pad up/down/left/right, OK, Back, repeated key input, scroll-to-focus, external app return, recreation and restart where applicable. Verify 720p/1080p/4K layout when available, not just touch or screenshots.
- Keep focus animations bounded and interruptible; avoid costly blur and scale clipping. Respect animation settings. Document physical-remote criteria that cannot be verified.
