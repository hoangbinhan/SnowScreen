# Quickstart Validation Guide: Natural Snowfall & Foreground Bokeh

**Feature**: `002-natural-snow-shape`  
**Date**: 2026-12-10

## Prerequisites

- Android SDK & JDK 11+ configured in the workspace.
- Android device or emulator running API 24+ (recommended API 29+ to verify hardware-accelerated `drawVertices` path, plus API 24–28 if testing fallback path).
- Overlay permission (`Draw over other apps`) granted to SnowScreen when testing live overlay.

## 1. Build & Automated Unit Tests

Run Gradle build and local unit tests from repository root:

```powershell
.\gradlew testDebugUnitTest assembleDebug
```

Expected:
- Build succeeds with zero compilation errors.
- Unit tests verify:
  - `PerlinNoise` continuity / bounded output and finite curl gradients.
  - `SnowConfigMapper` mapping across all `WeatherMode` values (`GENTLE`, `BLIZZARD`, `MAGICAL`, `CUSTOM`), wind/tilt combination, `randomWindGusts` on/off, classic+natural density balancing, and `null` config when disabled.
  - `SnowEngine` particle count bounds (`<= 1500`), resize coordinate preservation, wrapping/respawning, and smooth config transitions.
  - `SnowPreferences` persistence round-trip for `enableNaturalSnow` and `enableBokeh` (via Android/Robolectric or instrumentation test).

## 2. Manual End-to-End Validation Scenarios

### Scenario A — Pure Natural Snowfall & Foreground Bokeh (US1 & US2)
1. Launch SnowScreen, scroll to **Snowflake Shapes**.
2. Verify **Natural Snowfall** and **Foreground Bokeh** rows appear with preview icons, titles, subtitles, and free toggle switches.
3. Turn OFF all 8 classic shapes, turn ON **Natural Snowfall** and **Foreground Bokeh**.
4. Tap **START SNOW EFFECT**.
5. **Verify**:
   - No classic geometric crystal shapes appear (confirming the classic fallback-to-type-0 bug is fixed).
   - Organic soft-edged snow particles fall in multiple depth layers with swirling curl motion and periodic horizontal wind gusts.
   - Larger, softer bokeh circles fall faster in the foreground (`~2.2x`).
   - Touching, scrolling, and typing in underlying apps (Home screen, Chrome, Gmail) works normally.

### Scenario B — Live Toggle & Mixing with Classic Shapes (US1 & US2)
1. While the overlay is running, toggle **Stellar Dendrite** ON alongside **Natural Snowfall**.
2. **Verify**: Within 2 seconds, without restarting the service, both crystal dendrites and natural organic snow appear together in balanced density.
3. Toggle **Foreground Bokeh** OFF and ON while running.
4. **Verify**: Foreground bokeh layer disappears/reappears immediately.

### Scenario C — Presets, Sliders, Physics & Persistence (US3)
1. With **Natural Snowfall** and **Foreground Bokeh** active, switch Weather Presets (`Gentle` → `Blizzard` → `Magical`).
2. **Verify**: Snow density, fall speed, size, swirl intensity, and gust strength transition smoothly within ~2 seconds without abrupt particle jumps.
3. Toggle **Random Wind Gusts** OFF/ON and tilt the device with **Tilt Sensor Wind** ON.
4. **Verify**: Gust waves stop/resume and tilting steers the natural snow & bokeh horizontally.
5. Force-close the app from Recents and reopen it.
6. **Verify**: Toggle states of **Natural Snowfall** and **Foreground Bokeh** are preserved (`100%` persistence).

### Scenario D — Edge Cases
1. Turn OFF all 10 toggles in **Snowflake Shapes** while running → overlay stops cleanly without crash.
2. Rotate device between Portrait and Landscape while Natural Snowfall is running → particles redistribute cleanly across the new viewport.
3. Turn screen OFF and back ON / unlock device → snow pauses while off and resumes smoothly on unlock.
