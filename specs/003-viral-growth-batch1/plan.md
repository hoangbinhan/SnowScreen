# Implementation Plan: Viral Growth Batch 1

**Branch**: `003-viral-growth-batch1` | **Date**: 2026-12-11 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-viral-growth-batch1/spec.md`

## Summary

Four independent changes that protect and grow the current install spike:
(1) Crashlytics + Remote Config + funnel analytics; (2) refine the existing permission guide; (3) a Quick Settings tile; (4) string extraction and translations for six languages, plus Play listing text.

Pro gating, the Physics lock and the Pro restore flow must not change behaviour.

## Technical Context

**Language/Version**: Kotlin 2.x (Kotlin DSL), Java 11 bytecode, Jetpack Compose + Material 3

**Primary Dependencies**: Firebase BOM 33.7.0 (analytics present; add `firebase-crashlytics`, `firebase-config`), Google Services plugin 4.4.2, Play Billing 8.0.0, AdMob 24.4.0, UMP 3.2.0, Play In-App Review 2.0.2

**Storage**: SharedPreferences (`snow_settings`, `snow_screen_pro_prefs`, `snow_screen_review_prefs`); Remote Config values cached by Firebase SDK

**Testing**: JUnit unit tests (`SnowConfigMapperTest`, `SnowEngineTest`, `PerlinNoiseTest` exist); Compose UI checks manual; device tests per quickstart

**Target Platform**: Android, minSdk 24, targetSdk 37, compileSdk 37

**Project Type**: Mobile app (single Android module `app`) with a companion landing page and Chrome extension (out of scope here)

**Constraints**: Core snow free; physics, sliders, ad removal Pro-only; Pro restore unchanged; analytics off for users who declined consent where consent is required; no new Play policy violations (overlay, quick settings tile, Pro purchase)

**Scale/Scope**: 20k+ installs in a night; 6 new locales; 1 new tile service; 1 expanded guide dialog

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

`.specify/memory/constitution.md` is still the unfilled template (placeholders such as `[PRINCIPLE_1_NAME]`). No project principles are defined, so no gate can be evaluated against it.

Repository conventions from `AGENT.md` are applied instead:
- Idiomatic Kotlin, immutable state, data classes: PASS (planned)
- Compose state hoisted; UI logic stays in `MainActivity`-level composables as today: PASS (no new architecture)
- Service lifecycle: `SnowService` remains the single owner of the overlay; the tile only sends intents: PASS
- Build verification with `gradlew app:assembleDebug` and unit tests: PASS (required before done)

Result: PASS with the note that the constitution must be written before the next feature (see Complexity Tracking).

## Project Structure

### Documentation (this feature)

```text
specs/003-viral-growth-batch1/
├── plan.md              # This file
├── research.md          # Phase 0 decisions
├── data-model.md        # Phase 1 entities
├── quickstart.md        # Phase 1 validation guide
├── contracts/           # Phase 1 external contracts
│   ├── analytics-events.md
│   ├── remote-config.md
│   └── quick-settings-tile.md
├── checklists/requirements.md
└── tasks.md             # NOT created here (/speckit-tasks)
```

### Source Code (repository root)

```text
app/
├── build.gradle.kts                         # + crashlytics, remote-config deps
├── src/main/AndroidManifest.xml             # + TileService declaration
├── src/main/res/
│   ├── values/strings.xml                   # all user-facing strings (currently only app_name)
│   ├── values-vi/, values-es/, values-pt-rBR/, values-in/, values-ru/, values-ja/
│   ├── xml/remote_config_defaults.xml       # in-app defaults for Remote Config
│   └── guide/*.png (existing)
└── src/main/java/com/example/snowscreen/
    ├── MainActivity.kt                      # guide refinement, paywall copy, analytics calls
    ├── analytics/AnalyticsTracker.kt        # NEW: single place for funnel events + consent gating
    ├── remoteconfig/RemoteConfigRepository.kt  # NEW: fetch/activate, typed getters with defaults
    └── tile/SnowTileService.kt              # NEW: Quick Settings tile
```

**Structure Decision**: Keep the single `app` module. Add two small packages (`analytics`, `remoteconfig`) and one `tile` package rather than new modules, to match the existing flat layout and avoid build-time cost.

## Design Decisions (summary; details in research.md)

1. **Crashlytics and Remote Config** via Firebase BOM; crash collection enabled in release, disabled in debug.
2. **Analytics consent**: `AnalyticsTracker` calls `setAnalyticsCollectionEnabled(...)` from UMP consent state. Non-EEA users default to enabled.
3. **Permission guide**: refine the existing `PermissionGuideDialog` (no new screen). Add an OEM hint step driven by `Build.MANUFACTURER`, and auto-advance when `ON_RESUME` detects the grant (existing logic).
4. **Quick Settings Tile**: `TileService` sends `ACTION_START` / `ACTION_STOP` to `SnowService`. If overlay permission is missing it launches `MainActivity` with the guide flag instead.
5. **Localization**: move all hard-coded Compose strings into `strings.xml`, then add six locale folders. Play listing text is kept in plain text files under `specs/003-viral-growth-batch1/listing/` for manual upload (Play Console is not automated).

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Constitution not defined (template only) | No project principles exist yet | Proceeding is necessary for the spike; write the constitution after Batch 1 ships |
| New Firebase products (Crashlytics, Remote Config) | Blind during the spike; remote paywall control needed | Analytics alone cannot report crashes or change copy without a release |
| Hard-coded strings to resources | Localization requires it | Per-screen `if (locale)` checks would be unmaintainable across six languages |
