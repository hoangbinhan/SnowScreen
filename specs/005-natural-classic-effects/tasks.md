---

description: "Task list for upgrading classic snowflake effects to natural rendering and motion"
---

# Tasks: Nâng cấp các hiệu ứng tuyết còn lại trở nên tự nhiên hơn (`005-natural-classic-effects`)

**Input**: Design documents from `/specs/005-natural-classic-effects/`
**Prerequisites**: [plan.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/plan.md) (required), [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/spec.md) (required), [research.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/research.md), [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md), [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/contracts/ui-service-contract.md), [quickstart.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/quickstart.md)

**Tests**: Included where explicitly extending existing JVM unit test suites (`SnowSettingsTest`, `SnowConfigMapperTest`, `SnowEngineTest`) to guard config invariants, ~50/50 density balancing, and 2D/3D particle physics.

**Organization**: Tasks are grouped by user story (`US1`, `US2`, `US3`) to enable independent implementation and testing of each increment.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (`US1`, `US2`, `US3`)
- Exact repository file paths are included in every task description.

---

## Phase 1: Setup (Baseline Verification)

**Purpose**: Confirm the workspace compiles and all existing unit tests pass before introducing changes.

- [X] T001 Verify baseline unit tests and debug build pass via `.\gradlew.bat testDebugUnitTest assembleDebug` in `E:\personal\PROJECTS\SnowScreen`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Shared configuration, persistence, service Pro-gate plumbing, shape morphology profiles, and balanced mapper infrastructure required by all user stories.

**⚠️ CRITICAL**: No user story work begins until these shared contracts and models are in place.

- [X] T002 [P] Add `SnowSettings.enable3dSnow` defaulting to `false` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md) (`SnowSettings.enable3dSnow`) in `app/src/main/java/com/example/snowscreen/model/SnowSettings.kt`
- [X] T003 [P] Persist and restore `KEY_3D_SNOW` (`enable_3d_snow`) mapped to `SnowSettings.enable3dSnow` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md) (`SnowSettings.enable3dSnow`) in `app/src/main/java/com/example/snowscreen/model/SnowPreferences.kt`
- [X] T004 [P] Transmit `SnowService.EXTRA_3D_SNOW` in `putSnowSettings` mapped to `SnowSettings.enable3dSnow` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md) (`SnowSettings.enable3dSnow`) in `app/src/main/java/com/example/snowscreen/service/SnowIntents.kt`
- [X] T005 Add `EXTRA_3D_SNOW` parsing in `applyIntentExtras` and force `SnowSettings.enable3dSnow = false` in `withProGates()` when `!isPro` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md) (`SnowSettings.enable3dSnow`) in `app/src/main/java/com/example/snowscreen/service/SnowService.kt`
- [X] T006 [P] Define `CrystalShapeProfile` catalog (morphology group `Crystalline`/`Amorphous`, relative radius factor, 2D rotation factor, 3D tilt/shimmer factor keyed by `CrystalShapeProfile.flakeType` in [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md)) in `app/src/main/java/com/example/snowscreen/service/snow/CrystalShapeProfile.kt`
- [X] T007 Extend `MappedSnowConfigs` with `MappedSnowConfigs.classicConfig` (~50/50 shared density scale when `Natural Snowfall` is enabled) while preserving `MappedSnowConfigs.classicCount` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md) (`MappedSnowConfigs.classicConfig`, `MappedSnowConfigs.classicCount`) in `app/src/main/java/com/example/snowscreen/service/snow/SnowConfigMapper.kt`
- [X] T008 [P] Add unit tests verifying `SnowSettings.enable3dSnow` default in `app/src/test/java/com/example/snowscreen/model/SnowSettingsTest.kt` and `MappedSnowConfigs.classicConfig` balancing in `app/src/test/java/com/example/snowscreen/service/snow/SnowConfigMapperTest.kt`

**Checkpoint**: Shared settings, Pro fallback, morphology table, and balanced density mapping compile and pass unit tests.

---

## Phase 3: User Story 1 - Trải nghiệm hình ảnh và chuyển động tự nhiên cho 8 hiệu ứng còn lại (Priority: P1) 🎯 MVP

**Goal**: Replace rigid vector line/circle drawing and sine-wave fall motion across all 8 classic shapes (`0..7`) with organic soft-shaded mipmapped sprites (`CrystalAtlas`), Perlin curl swirl / gust waves / micro-flutter (`SnowEngine`), morphology-aware 2D rotation, natural per-shape sizing, and smooth top/bottom edge fading via GPU batching (`CrystalLayerRenderer`).

**Independent Test**: Disable `Natural Snowfall`, toggle each of the 8 shapes one by one, run the overlay on light and dark wallpapers, and verify soft edges, 4 subtle micro-variants per shape, swirling multi-depth fall, soft layered `Fluffy Cluster`, fine glowing `Soft Snow Dust`, and smooth edge fade.

### Implementation for User Story 1

- [X] T009 [P] [US1] Implement `CrystalAtlas` generating a single mipmapped `ARGB_8888` sprite sheet (8 `CrystalShapeProfile.flakeType` rows × 4 soft-shaded micro-variants per type with radial icy halo, tapered multi-tier dendrite/star branches, translucent hexagonal plates, Gaussian `Fluffy Cluster` clouds, radial glowing `Soft Snow Dust`, and `(alpha shl 24) or 0x00FFFFFF` pixels down to `>= 8px` mip levels per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md)) in `app/src/main/java/com/example/snowscreen/service/snow/CrystalAtlas.kt`
- [X] T010 [US1] Extend `SnowEngine` (preserving default `Natural Snowfall` behavior) with optional classic arrays `SnowEngine.particleType`, `SnowEngine.rotAngle`, `SnowEngine.rotSpeed`, enabled `flakeType` filtering/reassignment, `CrystalShapeProfile` radius scaling, and smooth top/bottom viewport edge alpha fading per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md) in `app/src/main/java/com/example/snowscreen/service/snow/SnowEngine.kt`
- [X] T011 [US1] Implement `CrystalLayerRenderer` drawing rotated soft crystal quads from `CrystalAtlas` via `Canvas.drawVertices` (API 29+) and `Canvas.drawBitmap` fallback (API 24–28) with zero per-frame allocations in `app/src/main/java/com/example/snowscreen/service/snow/CrystalLayerRenderer.kt`
- [X] T012 [US1] Replace legacy `snowflakes` list, vector `when (flake.flakeType)` drawing, and sine-wave loop in `SnowView` with `classicEngine`, `CrystalAtlas`, `CrystalLayerRenderer`, adaptive API `< 29` particle cap (`SC-002`), live enabled-type updates, and `release()` cleanup in `app/src/main/java/com/example/snowscreen/service/SnowView.kt`
- [X] T013 [P] [US1] Add JVM unit tests in `SnowEngineTest` covering enabled-type filtering, `Crystalline` vs `Amorphous` `rotSpeed` differentiation, natural per-shape size proportions, and finite step state in `app/src/test/java/com/example/snowscreen/service/snow/SnowEngineTest.kt`

**Checkpoint**: All 8 shapes render with soft translucent sprites, 4 variants, curl-swirl motion, and 2D free behavior independently of US2/US3 UI additions.

---

## Phase 4: User Story 2 - Giữ bản sắc từng loại tinh thể và biểu tượng xem trước đồng bộ (Priority: P2)

**Goal**: Preserve visual distinction across combined shapes, enforce uniform custom Pro color tinting from bright core to outer halo, and update all 8 `SnowflakePreviewIcon` glyphs in `Snowflake Shapes` and `ShapeColorPickerDialog` to match the soft crystalline aesthetic.

**Independent Test**: Open `Snowflake Shapes` and inspect all 8 icons in white and custom colors; run mixed combinations of tinted crystal shapes + `Natural Snowfall` and verify clear silhouette distinction and uniform hue tinting.

### Implementation for User Story 2

- [X] T014 [US2] Support per-shape grouped tinting with `LightingColorFilter(normalizedColor, 0)` across both `Canvas.drawVertices` and `Canvas.drawBitmap` paths so custom `SnowSettings.colorForType` tints luminous core and outer halo uniformly (`FR-002`) in `app/src/main/java/com/example/snowscreen/service/snow/CrystalLayerRenderer.kt`
- [X] T015 [P] [US2] Redesign `SnowflakePreviewIcon` (`flakeType in 0..7`) with layered radial glow halos, tapered secondary dendrite branches, concentric hexagonal plate sheen, diamond tips, layered fluffy cluster clouds, and soft glowing dust matching the overlay look at `24.dp` in `app/src/main/java/com/example/snowscreen/MainActivity.kt`
- [X] T016 [P] [US2] Verify and adjust `ShapeColorPickerDialog` live `SnowflakePreviewIcon` backdrop contrast across white and dark custom colors in `app/src/main/java/com/example/snowscreen/ui/ShapeColorPickerDialog.kt`

**Checkpoint**: Mixed custom-tinted classic shapes render true to their selected color and match upgraded preview icons across the settings card and color picker.

---

## Phase 5: User Story 3 - Điều khiển Physics, Công tắc 3D Pro & Tương thích Preset/Cảm biến (Priority: P3)

**Goal**: Deliver the Pro-only **3D Crystal Effect** toggle switch inside **Physics & Smart Toggles** (defaulting to free 2D), apply smooth 3D perspective tumble + subtle specular facet shimmer (`Crystalline`) and gentle luminance breathing (`Amorphous`) when enabled, and verify seamless integration with Weather Presets and Tilt/Gusts.

**Independent Test**: Verify Free vs Pro behavior on `Physics & Smart Toggles` (locked purchase-only dialog when free; live 2D ↔ 3D switch when Pro), confirm persistence across app restarts, and verify presets (`Gentle`, `Blizzard`, `Magical`) do not overwrite `enable3dSnow`.

### Implementation for User Story 3

- [X] T017 [US3] Add `SnowEngine.tiltPhase` and `SnowEngine.tiltSpeed` advancement in `app/src/main/java/com/example/snowscreen/service/snow/SnowEngine.kt`, render 3D cross-axis foreshortening and facet shimmer when `SnowSettings.enable3dSnow == true` (per `CrystalShapeProfile` rules in [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/data-model.md)) in `app/src/main/java/com/example/snowscreen/service/snow/CrystalLayerRenderer.kt`, and pass `settings.enable3dSnow` from `app/src/main/java/com/example/snowscreen/service/SnowView.kt`
- [X] T018 [P] [US3] Add localized strings `physics_3d_title`, `physics_3d_subtitle`, and `pro_feature_3d_snow` across `values`, `values-vi`, `values-es`, `values-in`, `values-ja`, `values-pt-rBR`, and `values-ru` in `app/src/main/res/values*/strings.xml`
- [X] T019 [P] [US3] Add `R.string.pro_feature_3d_snow` benefit row to `ProUnlockDialog` in `app/src/main/java/com/example/snowscreen/ui/ProUnlockDialog.kt`
- [X] T020 [US3] Wire `enable3dSnow` state loading/saving, `currentSnowSettings()`, and the 3D effect `Switch` inside the **Physics & Smart Toggles** card (protected by existing `if (!isPro)` purchase-only `showPhysicsProDialog`, unaffected by `WeatherMode` presets) in `app/src/main/java/com/example/snowscreen/MainActivity.kt`
- [X] T021 [P] [US3] Add JVM unit tests in `SnowEngineTest` verifying `tiltPhase` and 3D/2D mode behavior invariants in `app/src/test/java/com/example/snowscreen/service/snow/SnowEngineTest.kt`

**Checkpoint**: 3D switch is gated to Pro inside Physics & Smart Toggles, defaults to 2D free, persists cleanly, and updates live overlays immediately.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Memory, frame-pacing, and end-to-end validation across all stories.

- [X] T022 [P] Audit `CrystalAtlas` bitmap dimensions (`<= 2048px`), `recycle()` lifecycle in `SnowView.release()`, and zero-allocation inner loops in `SnowView.onDraw` / `CrystalLayerRenderer.draw` across `app/src/main/java/com/example/snowscreen/service/SnowView.kt`, `app/src/main/java/com/example/snowscreen/service/snow/CrystalAtlas.kt`, and `app/src/main/java/com/example/snowscreen/service/snow/CrystalLayerRenderer.kt`
- [X] T023 Run `.\gradlew.bat testDebugUnitTest assembleDebug` and verify all automated checks and `specs/005-natural-classic-effects/quickstart.md` readiness criteria pass in `E:\personal\PROJECTS\SnowScreen`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: No dependencies — starts immediately.
- **Phase 2 (Foundational)**: Depends on T001 — BLOCKS all user stories.
- **Phase 3 (US1 - P1 MVP)**: Depends on Phase 2 (`T006`, `T007`). Can begin immediately after Phase 2.
- **Phase 4 (US2 - P2)**: `T015`, `T016` (preview icons/dialog) can run in parallel right after Phase 2; `T014` integrates on top of `T011`.
- **Phase 5 (US3 - P3)**: Depends on Phase 2 (`T002`–`T005`, `T006`) and Phase 3 (`T010`, `T011`, `T012`). String/dialog tasks (`T018`, `T019`) can run in parallel before `T020`.
- **Phase 6 (Polish)**: Depends on completion of US1, US2, and US3.

### Parallel Opportunities

- Within **Phase 2**: `T002`, `T003`, `T004`, `T006` touch independent files (`SnowSettings.kt`, `SnowPreferences.kt`, `SnowIntents.kt`, `CrystalShapeProfile.kt`) and can run concurrently before `T005`, `T007`, `T008`.
- Within **Phase 3 (US1)**: `T009` (`CrystalAtlas.kt`) and `T010` (`SnowEngine.kt`) can proceed in parallel.
- Within **Phase 4 (US2)**: `T015` (`MainActivity.kt` preview icon) and `T016` (`ShapeColorPickerDialog.kt`) are parallelizable with `US1` work until `T014`.
- Within **Phase 5 (US3)**: `T018` (`strings.xml` locales) and `T019` (`ProUnlockDialog.kt`) can run in parallel with `T017` (`SnowEngine` + `CrystalLayerRenderer` 3D tilt).

---

## Parallel Example: Foundational & US1

```text
# Parallel Foundational models/profiles:
Task T002: Add SnowSettings.enable3dSnow in SnowSettings.kt
Task T003: Persist KEY_3D_SNOW in SnowPreferences.kt
Task T004: Transmit EXTRA_3D_SNOW in SnowIntents.kt
Task T006: Define CrystalShapeProfile in CrystalShapeProfile.kt

# Parallel US1 rendering & engine core:
Task T009: Implement CrystalAtlas.kt (mipmapped 8x4 sprite sheet)
Task T010: Extend SnowEngine.kt (particleType, rotAngle, rotSpeed, edgeFade)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1 + Phase 2 (`T001`–`T008`).
2. Complete Phase 3 (`T009`–`T013`).
3. Validate independently: all 8 effects run in free 2D mode using organic soft sprites and `Natural Snowfall` curl/gust physics.

### Incremental Delivery

1. Phase 1 + Phase 2 → Shared configuration & physics foundation ready.
2. Add US1 (`T009`–`T013`) → Natural soft crystal shapes & natural physics live on overlay.
3. Add US2 (`T014`–`T016`) → Uniform custom color tinting + matching UI preview icons.
4. Add US3 (`T017`–`T021`) → Pro-only 3D tumble & specular shimmer switch inside Physics & Smart Toggles + presets/tilt integration.
5. Polish (`T022`–`T023`) → Final performance/memory audit + full test & debug APK verification.
