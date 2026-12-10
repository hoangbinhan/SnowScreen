---

description: "Task list for adding Natural Snowfall and Foreground Bokeh to Snowflake Shapes"
---

# Tasks: Thêm hiệu ứng tuyết tự nhiên vào Snowflake Shapes

**Input**: Design documents from `/specs/002-natural-snow-shape/`  
**Prerequisites**: [plan.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/plan.md), [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/spec.md), [research.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/research.md), [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md), [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/contracts/ui-service-contract.md)

**Organization**: Tasks are grouped by user story (`US1`, `US2`, `US3`) to enable independent implementation and testing of each increment.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: User story mapping (`[US1]`, `[US2]`, `[US3]`)
- Note: Project source files physically reside under `app/src/main/java/com/example/snowscreen/` and `app/src/test/java/com/example/snowscreen/` while Kotlin package declarations use `com.hoangbinhan.snowscreen.*`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Prepare the internal `snow` engine package and unit test directories

- [X] T001 Create source and test directory structure for `com.hoangbinhan.snowscreen.service.snow` in `app/src/main/java/com/example/snowscreen/service/snow/` and `app/src/test/java/com/example/snowscreen/service/snow/`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core simulation, noise, procedural atlas, GPU batch renderer, model fields, and service intent/window plumbing required before any user story can work

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [X] T002 [P] Extend `SnowSettings` in `app/src/main/java/com/example/snowscreen/model/SnowSettings.kt` with `enableNaturalSnow` and `enableBokeh` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md) (`SnowSettings.enableNaturalSnow`, `SnowSettings.enableBokeh`, `SnowSettings.weatherMode`)
- [X] T003 [P] Implement `PerlinNoise` (`perlin2` and `perlin3GradXY` analytical curl derivatives) in `app/src/main/java/com/example/snowscreen/service/snow/PerlinNoise.kt`
- [X] T004 [P] Implement `SnowAtlas` (`createMain`, `createBokeh`, mipmap chain, `rectFor`, `recycle`) in `app/src/main/java/com/example/snowscreen/service/snow/SnowAtlas.kt` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md) (`SnowAtlas`)
- [X] T005 Implement `SnowConfig` and `SnowEngine` (Structure-of-Arrays simulation, `resize`, `setConfig`, `step`, `pruneAbove`, `swapRemove`) in `app/src/main/java/com/example/snowscreen/service/snow/SnowEngine.kt` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md) (`SnowConfig.density`, `SnowConfig.layers`, `SnowConfig.opacity`, `SnowEngine.count`) (depends on T003)
- [X] T006 Implement `SnowLayerRenderer` (`Canvas.drawVertices` GPU batching on API 29+ hardware-accelerated canvases and `Canvas.drawBitmap` fallback) in `app/src/main/java/com/example/snowscreen/service/snow/SnowLayerRenderer.kt` (depends on T004, T005)
- [X] T007 [P] Implement `SnowConfigMapper` mapping `(SnowSettings, tiltWind)` to `MappedSnowConfigs` in `app/src/main/java/com/example/snowscreen/service/snow/SnowConfigMapper.kt` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md) (`SnowSettings.flakeCount`, `SnowSettings.speedMultiplier`, `SnowSettings.sizeMultiplier`, `SnowSettings.wind`, `SnowSettings.weatherMode`, `SnowConfig.density`, `SnowConfig.layers`, `SnowConfig.opacity`) and [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/contracts/ui-service-contract.md) (depends on T002, T005)
- [X] T008 Update `SnowService` in `app/src/main/java/com/example/snowscreen/service/SnowService.kt` to add `WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED` in `overlayParams()`, declare `EXTRA_NATURAL_SNOW`, `EXTRA_BOKEH`, `EXTRA_WEATHER_MODE`, and apply extras in `ACTION_START` and `ACTION_UPDATE` per [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/contracts/ui-service-contract.md) (depends on T002)

**Checkpoint**: Foundation ready — user story implementation can now begin

---

## Phase 3: User Story 1 - Bật Tuyết Tự Nhiên và Bokeh Tiền Cảnh từ Snowflake Shapes (Priority: P1) 🎯 MVP

**Goal**: Users see **Natural Snowfall** and **Foreground Bokeh** toggles inside the "Snowflake Shapes" card, can enable either or both for free, and see live overlay updates immediately without restarting the service.

**Independent Test**: Open the app, toggle **Natural Snowfall** and/or **Foreground Bokeh** ON in "Snowflake Shapes", tap Start (and toggle while running), and confirm organic soft-edged flakes and fast foreground bokeh render live on the screen overlay.

### Implementation for User Story 1

- [X] T009 [P] [US1] Add `flakeType = 8` (Natural Snowfall) and `flakeType = 9` (Foreground Bokeh) illustrations to `SnowflakePreviewIcon` in `app/src/main/java/com/example/snowscreen/MainActivity.kt` per [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/contracts/ui-service-contract.md)
- [X] T010 [US1] Add `Natural Snowfall` (`enableNaturalSnow`) and `Foreground Bokeh` (`enableBokeh`) `ShapeToggleRow` items to the "Snowflake Shapes" card, update `allDisabled` validation in Start/update handlers, and send `EXTRA_NATURAL_SNOW` and `EXTRA_BOKEH` extras in `app/src/main/java/com/example/snowscreen/MainActivity.kt` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md) (`SnowSettings.enableNaturalSnow`, `SnowSettings.enableBokeh`) (depends on T008, T009)
- [X] T011 [US1] Integrate lazy-initialized `mainEngine`/`mainRenderer` and `fgEngine`/`fgRenderer` into `SnowView` (`onSizeChanged`, `doFrame`, `onDraw`, `updateSettings`, `onDetachedFromWindow` bitmap cleanup) in `app/src/main/java/com/example/snowscreen/service/SnowView.kt` (depends on T006, T007, T008)

**Checkpoint**: User Story 1 is fully functional and independently testable as the MVP

---

## Phase 4: User Story 2 - Trải nghiệm chuyển động xoáy, gió giật và kết hợp mượt mà với hình dáng cũ (Priority: P2)

**Goal**: Natural multi-layer swirl and gust motion works seamlessly either purely on its own (with all 8 classic toggles disabled) or layered harmoniously alongside any enabled classic crystal shapes without doubling visual density.

**Independent Test**: Run overlay with all 8 classic shapes OFF + Natural Snowfall/Bokeh ON (confirming no classic `type 0` crystal appears), then toggle classic shapes ON alongside Natural Snowfall (confirming balanced density and harmonious layering).

### Implementation for User Story 2

- [X] T012 [US2] Fix `SnowView` classic particle lifecycle (`hasAnyClassicShapeEnabled()`, `adjustFlakeCount()`, `onSizeChanged()`, `onDraw()`) in `app/src/main/java/com/example/snowscreen/service/SnowView.kt` so classic `Snowflake` particles are cleared and skipped when all 8 classic toggles are off (eliminating the fallback-to-`0` crystal leak) (depends on T011)
- [X] T013 [US2] Implement balanced density scaling (`classicCount` 50% split and `0.55f` natural density multiplier when classic + natural are active together) and enforce render order (`classic -> main natural -> foreground bokeh`) in `app/src/main/java/com/example/snowscreen/service/snow/SnowConfigMapper.kt` and `app/src/main/java/com/example/snowscreen/service/SnowView.kt` (depends on T007, T012)

**Checkpoint**: Both pure natural/bokeh mode and mixed classic+natural/bokeh mode work cleanly

---

## Phase 5: User Story 3 - Điều khiển đồng bộ bằng Preset, Thanh chỉnh và Lưu trạng thái (Priority: P3)

**Goal**: Weather Presets (`Gentle`, `Blizzard`, `Magical`), Configuration sliders (`flakeCount`, `speedMultiplier`, `sizeMultiplier`, `wind`), and Physics toggles (`Tilt Sensor Wind`, `Random Wind Gusts`) smoothly drive Natural Snowfall & Foreground Bokeh in real time, and toggle states persist across app restarts.

**Independent Test**: Toggle Natural Snowfall & Foreground Bokeh, switch Weather Presets, adjust sliders, toggle gusts/tilt while running, then force-close and reopen the app to verify persisted state.

### Implementation for User Story 3

- [X] T014 [P] [US3] Persist and load `shape_natural_snow` and `shape_bokeh` in `app/src/main/java/com/example/snowscreen/model/SnowPreferences.kt` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/data-model.md) (`SnowPreferences.shape_natural_snow`, `SnowPreferences.shape_bokeh`, `SnowSettings.enableNaturalSnow`, `SnowSettings.enableBokeh`) (depends on T002)
- [X] T015 [US3] Save `SnowPreferences` before `ACTION_START` and pass `EXTRA_WEATHER_MODE` on `ACTION_START` and `ACTION_UPDATE` in `app/src/main/java/com/example/snowscreen/MainActivity.kt` so presets and toggle changes persist and sync immediately (depends on T008, T010, T014)
- [X] T016 [US3] Wire `SnowView.updateSettings()` and `SnowView.updateTilt()` to recompute `SnowConfigMapper` with live `tiltWind`, `randomWindGusts`, `WeatherMode`, and slider values in `app/src/main/java/com/example/snowscreen/service/SnowView.kt` (depends on T011, T013)

**Checkpoint**: All user stories (US1, US2, US3) are complete and synchronized

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Unit test coverage for pure math/mapping/simulation logic and end-to-end build/quickstart verification

- [X] T017 [P] Add unit tests for `PerlinNoise` (`perlin2` bounded output and `perlin3GradXY` finite gradients) in `app/src/test/java/com/example/snowscreen/service/snow/PerlinNoiseTest.kt`
- [X] T018 [P] Add unit tests for `SnowConfigMapper` (presets, disabled states, classic+natural density balancing, tilt + wind, `randomWindGusts` toggle) in `app/src/test/java/com/example/snowscreen/service/snow/SnowConfigMapperTest.kt`
- [X] T019 [P] Add unit tests for `SnowEngine` (`targetCount <= 1500`, `resize` coordinate scaling, `step` wrapping/respawning, `setConfig` convergence and `pruneAbove`) in `app/src/test/java/com/example/snowscreen/service/snow/SnowEngineTest.kt`
- [X] T020 Run `.\gradlew testDebugUnitTest assembleDebug` and verify all scenarios in [quickstart.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/quickstart.md)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Starts immediately (`T001`).
- **Foundational (Phase 2)**: Depends on `T001` — blocks all User Stories (`T002`–`T008`).
- **User Story 1 (Phase 3 - P1)**: Depends on Phase 2 completion (`T009`–`T011`).
- **User Story 2 (Phase 4 - P2)**: Depends on `T011` and `T007` (`T012`–`T013`).
- **User Story 3 (Phase 5 - P3)**: Depends on `T002`, `T008`, `T010`, `T011`, `T013` (`T014`–`T016`).
- **Polish (Phase 6)**: Unit tests `T017`–`T019` can run after Phase 2 (`T003`, `T005`, `T007`); `T020` runs after all implementation and tests are complete.

### Parallel Opportunities

- **Within Phase 2**: `T002` (`SnowSettings`), `T003` (`PerlinNoise`), and `T004` (`SnowAtlas`) can run in parallel; once `T002` finishes, `T007` and `T008` can run in parallel with `T005`/`T006`.
- **Within Phase 3 (US1)**: `T009` (`MainActivity` preview icon) can be prepared alongside `T011` (`SnowView` integration) once Phase 2 is complete.
- **Within Phase 5 (US3)**: `T014` (`SnowPreferences`) can run in parallel with `T016` (`SnowView` live tilt/preset sync).
- **Within Phase 6**: `T017`, `T018`, `T019` test files can all be written in parallel.

---

## Parallel Example: Foundational & Polish

```text
# Phase 2 parallel start:
T002: Extend SnowSettings in app/src/main/java/com/example/snowscreen/model/SnowSettings.kt
T003: Implement PerlinNoise in app/src/main/java/com/example/snowscreen/service/snow/PerlinNoise.kt
T004: Implement SnowAtlas in app/src/main/java/com/example/snowscreen/service/snow/SnowAtlas.kt

# Phase 6 parallel unit tests:
T017: PerlinNoiseTest in app/src/test/java/com/example/snowscreen/service/snow/PerlinNoiseTest.kt
T018: SnowConfigMapperTest in app/src/test/java/com/example/snowscreen/service/snow/SnowConfigMapperTest.kt
T019: SnowEngineTest in app/src/test/java/com/example/snowscreen/service/snow/SnowEngineTest.kt
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1 (`T001`) + Phase 2 (`T002`–`T008`).
2. Complete Phase 3 (`T009`–`T011`).
3. **STOP and VALIDATE**: Turn on **Natural Snowfall** / **Foreground Bokeh** in "Snowflake Shapes" and verify live rendering on screen.

### Incremental Delivery

1. Foundation (`T001`–`T008`) → Simulation, noise, procedural atlas, GPU batching, and service plumbing ready.
2. Add US1 (`T009`–`T011`) → MVP live toggles + visual rendering in "Snowflake Shapes".
3. Add US2 (`T012`–`T013`) → Pure natural mode (no classic leak) and balanced mixed layering.
4. Add US3 (`T014`–`T016`) → Full preset/slider/tilt/gust sync and persistence across restarts.
5. Polish (`T017`–`T020`) → Unit tests + Gradle build & E2E quickstart verification.
