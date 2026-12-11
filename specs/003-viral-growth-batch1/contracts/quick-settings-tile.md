# Contract: Quick Settings tile

- **Component**: `com.hoangbinhan.snowscreen.tile.SnowTileService`, exported only through the system (`BIND_QUICK_SETTINGS_TILE`).
- **Label**: "Snow" (localized).
- **Tap while stopped**: if overlay permission is granted, send `SnowService.ACTION_START` with the saved settings; tile becomes active. If not granted, open `MainActivity` with the guide shown; tile stays inactive.
- **Tap while running**: send `SnowService.ACTION_STOP`; tile becomes inactive.
- **State source**: `SnowService.isRunning` (companion flag); refreshed in `onStartListening`.
- **Pro rules**: starting from the tile uses the same gated settings as the app (no bypass of physics gating).
