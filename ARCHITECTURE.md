# Architecture

The project uses a single Android application module and a version catalog. Android's package manager supplies visible Leanback and ordinary launcher activities. The platform layer handles launch attempts, package changes and Android's own app-management screens. Configuration and Maystar launch history live in a single local DataStore. The ViewModel combines configuration with package discovery and exposes a lifecycle-aware StateFlow to Compose. UI actions update configuration through the same store.

Application package names and channel IDs remain stable across scans and user reordering. Saved membership can survive a temporarily unavailable package. Custom channels belong to the user, while the built-in favorites, recently launched and all-apps sections derive from configuration and discovery. External providers have a separate boundary and can report unavailable.

Manual dependency wiring keeps a small dependency graph explicit. A relational database is unnecessary for the small, atomic configuration and history document.

The top-level screens share one activity and use a small saveable Compose route state. That keeps focus restoration and HOME re-entry in the same place and allows this dependency set to retain the API 23 install floor.

## Visual identity

Use black for the default canvas, graphite for controls and dialogs, and warm white or neutral gray for text and focus indicators. Home and All apps share one landscape card. Native TV banners supply the artwork, and the fallback uses a package icon and a readable label. The four-point star remains the Maystar mark.

The home layout pins the All apps rail above other channels and filters out empty channels after applying saved order, membership, and visibility. Channel management still shows empty channels. The header always offers access to All apps. In Channels, hold OK or choose Reorder channel to grab a row. Up and Down move it, OK saves the new order, and Back cancels.

Artwork rasterization and color sampling run off the UI thread. A bounded memory cache reuses the rendered artwork and its representative color while the package inventory is current. The ambient layer follows the active app focus and fades to black when that focus ends. Ambient strength and focus motion have separate preferences. Existing DataStore records keep their channel, visibility, history, card size, clock and motion values. The new ambient field defaults to Subtle when absent.
