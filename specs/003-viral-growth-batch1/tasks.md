# Tasks: Viral Growth Batch 1

**Input**: Design documents from `/specs/003-viral-growth-batch1/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/, quickstart.md

**Tests**: Not requested in spec.md. Test tasks are marked *(optional)*.

**Organization**: Grouped by user story. Story IDs follow spec.md (US1 to US4). Phases run in priority order: P1 stories first (US1, US2, US3), then P2 (US4).

**Code layout note**: Existing sources live in `app/src/main/java/com/example/snowscreen/` but declare `package com.hoangbinhan.snowscreen...`. New files follow the same convention: directory `app/src/main/java/com/example/snowscreen/<sub>/`, package `com.hoangbinhan.snowscreen.<sub>`.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: different files, no dependency on an incomplete task
- **[Story]**: US1 to US4; only in user story phases

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Dependencies and static resources that every later phase uses

- [ ] T001 Add `com.google.firebase:firebase-crashlytics` and `com.google.firebase:firebase-config` (no version, under the existing BOM) to `app/build.gradle.kts`
- [ ] T002 Apply the Crashlytics Gradle plugin: declare it in root `build.gradle.kts` and apply it in `app/build.gradle.kts`; pick a version compatible with the AGP version in `gradle/libs.versions.toml`
- [ ] T003 [P] Create `app/src/main/res/xml/remote_config_defaults.xml` with the remote paywall keys from `specs/003-viral-growth-batch1/contracts/remote-config.md` (`paywall_headline`, `paywall_subheadline`, `paywall_cta_label`), using defaults from data-model.md `PaywallCopy`
- [ ] T004 [P] Create vector icon `app/src/main/res/drawable/ic_snow_tile.xml` (snowflake, monochrome) for the Quick Settings tile

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Shared analytics and remote configuration. Required by US1, US2, US3 and US4 call sites.

**⚠️ CRITICAL**: No user story work begins until this phase is complete

- [ ] T005 [P] Create `AnalyticsTracker` in `app/src/main/java/com/example/snowscreen/analytics/AnalyticsTracker.kt` (package `com.hoangbinhan.snowscreen.analytics`) wrapping `FirebaseAnalytics`; one method per event in `contracts/analytics-events.md`; one-time events guarded by SharedPreferences flags; no-op when collection is disabled
- [ ] T006 Wire consent into the tracker: in `app/src/main/java/com/example/snowscreen/ads/AdManager.kt`, after `initialize()` and `showPrivacyOptions()` resolve consent, call the tracker's collection switch (`setAnalyticsCollectionEnabled`); keep collection enabled when UMP reports no consent requirement (research.md §2)
- [ ] T007 Create `SnowApplication` in `app/src/main/java/com/example/snowscreen/SnowApplication.kt` (package `com.hoangbinhan.snowscreen`): enable Crashlytics collection only when `!BuildConfig.DEBUG`; register it with `android:name` in `app/src/main/AndroidManifest.xml`
- [ ] T008 [P] Create `RemoteConfigRepository` in `app/src/main/java/com/example/snowscreen/remoteconfig/RemoteConfigRepository.kt`: register the defaults from T003; `fetchAndActivate` with a one-hour minimum interval off the main thread; typed getters for `paywall_headline`, `paywall_subheadline`, `paywall_cta_label` (data-model.md `PaywallCopy.headline`, `PaywallCopy.subheadline`, `PaywallCopy.ctaLabel`), falling back to the localized app strings when no remote value is set
- [ ] T009 Pass `AnalyticsTracker` and `RemoteConfigRepository` from `MainActivity.onCreate` into `SnowControlScreen`, and add the tracker as a constructor parameter of `BillingManager` in `app/src/main/java/com/example/snowscreen/billing/BillingManager.kt` (update its construction in `MainActivity.kt`)

**Checkpoint**: Tracker and remote config are injectable; no user-visible change yet

---

## Phase 3: User Story 1 - Overlay permission onboarding (Priority: P1) 🎯 MVP

**Goal**: The permission guide is clear, shows a manufacturer-specific step, and returns the user to the app automatically once permission is granted

**Independent Test**: Fresh install, follow the guide to the end on a Xiaomi or Samsung device; the OEM step appears and the main screen returns on grant without a tap (quickstart scenario 1)

### Tests for User Story 1 (optional)

- [ ] T010 [P] [US1] *(optional)* Unit test in `app/src/test/java/com/example/snowscreen/onboarding/OemHintsTest.kt`: `xiaomi`/`redmi`/`poco` map to XIAOMI, `oppo`/`realme` to OPPO, `samsung` to SAMSUNG, anything else to GENERIC

### Implementation for User Story 1

- [ ] T011 [P] [US1] Create `OemHints` in `app/src/main/java/com/example/snowscreen/onboarding/OemHints.kt` (package `com.hoangbinhan.snowscreen.onboarding`): enum `Oem { XIAOMI, OPPO, SAMSUNG, GENERIC }` detected from `Build.MANUFACTURER`
- [ ] T012 [US1] Extend `PermissionGuideDialog` in `app/src/main/java/com/example/snowscreen/MainActivity.kt`: add a fifth step showing the OEM instructions from `OemHints`, plus Back and Next controls; keep the existing `guide/1.png` to `guide/4.png`
- [ ] T013 [US1] Add the OEM step image `app/src/main/assets/guide/5.png` (reuse `guide/4.png` if no new asset is available)
- [ ] T014 [US1] In the `ON_RESUME` observer in `MainActivity.kt`, when permission flips from missing to granted: close the guide and call `AnalyticsTracker.permissionGranted(source)` with `source = "guide"` if the guide was open, else `"settings"`

**Checkpoint**: US1 works alone; guide flow is complete

---

## Phase 4: User Story 2 - Quick Settings tile (Priority: P1)

**Goal**: Start and stop snow from the notification shade; without permission the tile opens the guide

**Independent Test**: Add the tile, tap to start (overlay appears), tap to stop; without permission the tap opens the guide (quickstart scenario 2)

- [ ] T015 [US2] Move `putSnowExtras` from `MainActivity.kt` (around lines 305 to 322) into `app/src/main/java/com/example/snowscreen/service/SnowIntents.kt` as `fun Intent.putSnowSettings(settings: SnowSettings)`; update its call sites in `MainActivity.kt`
- [ ] T016 [US2] Create `SnowTileService` in `app/src/main/java/com/example/snowscreen/tile/SnowTileService.kt` (package `com.hoangbinhan.snowscreen.tile`): `onStartListening` sets tile state from `SnowService.isRunning`; `onClick` without overlay permission starts `MainActivity` with the guide extra; otherwise sends `ACTION_START` or `ACTION_STOP` with `SnowPreferences(this).load()` through `putSnowSettings`; calls `AnalyticsTracker.tileToggled`
- [ ] T017 [P] [US2] Declare the tile in `app/src/main/AndroidManifest.xml`: `android.permission.BIND_QUICK_SETTINGS_TILE` permission, `android.service.quicksettings.action.QS_TILE` intent filter, icon `ic_snow_tile`, label from `strings.xml` (text added in T024)
- [ ] T018 [US2] In `MainActivity.kt`, read a `EXTRA_SHOW_GUIDE` boolean in `onCreate` and `onNewIntent` and set `showGuideDialog = true`; define the constant in `SnowIntents.kt`

**Checkpoint**: US2 works alone (tile + guide redirect)

---

## Phase 5: User Story 3 - Crash reports and funnel analytics (Priority: P1)

**Goal**: Team sees crashes and each funnel step; paywall copy is remotely editable

**Independent Test**: DebugView shows each event once with expected parameters; a test crash appears in Crashlytics; declining consent stops events (quickstart scenarios 4 and 5)

- [ ] T019 [US3] Emit `paywall_viewed` with `origin = "configuration"` or `"physics"` where `showProDialog` and `showPhysicsProDialog` are set to true in `MainActivity.kt`
- [ ] T020 [US3] Emit `purchase_completed` in `BillingManager.onPurchasesUpdated` and in `queryPurchases` only when Pro changes from false to true; `updateProState` behaviour stays unchanged
- [ ] T021 [US3] Emit `restore_result` with `result` mapped from `BillingManager.RestoreResult` (`restored`, `not_found`, `unavailable`) and an `origin` parameter; add the origin argument to `queryPurchases` and to both Restore handlers in `MainActivity.kt`. Restore toast messages must not change
- [ ] T022 [US3] Emit `first_snow_start` once when the start action succeeds in `MainActivity.kt` (next to `reviewPrompter.recordStart()`)
- [ ] T023 [US3] Update `ProUnlockDialog` in `app/src/main/java/com/example/snowscreen/ui/ProUnlockDialog.kt` to accept `headline`, `subheadline` and `ctaLabel` parameters (current literals become defaults); `MainActivity.kt` passes `RemoteConfigRepository` values (data-model.md `PaywallCopy.headline`, `PaywallCopy.subheadline`, `PaywallCopy.ctaLabel`)

**Checkpoint**: Funnel events and remote paywall copy work; Pro purchase/restore unchanged

---

## Phase 6: User Story 4 - Localization and Play listing (Priority: P2)

**Goal**: Six languages plus English fallback in the app and in the Play listing

**Independent Test**: Switch device language to each of vi, es, pt-BR, id, ru, ja; open main screen, guide, Pro dialog and tile; no untranslated English remains; `lintDebug` reports no MissingTranslation (quickstart scenario 6)

**Note**: Run this phase last. It edits the same files as US1 to US3 and would conflict with in-progress work.

### Extract strings

- [ ] T024 [US4] Move all hard-coded user-facing text in `MainActivity.kt` into `app/src/main/res/values/strings.xml` and use `stringResource` everywhere
- [ ] T025 [US4] Move text from `ProUnlockDialog.kt`, `OemHints` hint text, and the tile label (T017) into `values/strings.xml`
- [ ] T026 [US4] Move `BillingManager` toast text and the restore messages in `MainActivity.kt` (`restoreMessage`) into resources, using `context.getString`
- [ ] T027 [US4] Move `SnowService` notification text (channel name, title, Pause, Resume) into resources in `SnowService.kt`

### Translations (parallel per locale)

- [ ] T028 [P] [US4] Create `app/src/main/res/values-vi/strings.xml` with all keys from `values/strings.xml`
- [ ] T029 [P] [US4] Create `app/src/main/res/values-es/strings.xml`
- [ ] T030 [P] [US4] Create `app/src/main/res/values-pt-rBR/strings.xml`
- [ ] T031 [P] [US4] Create `app/src/main/res/values-in/strings.xml` (Indonesian; Android locale code `in`)
- [ ] T032 [P] [US4] Create `app/src/main/res/values-ru/strings.xml`
- [ ] T033 [P] [US4] Create `app/src/main/res/values-ja/strings.xml`
- [ ] T034 [US4] Confirm `values/strings.xml` is the complete English fallback and that lint `MissingTranslation` is clean for the six locales

### Play listing (manual upload)

- [ ] T035 [P] [US4] Write English listing text in `specs/003-viral-growth-batch1/listing/en.md` (title, short and full description, what's new)
- [ ] T036 [P] [US4] Write Vietnamese listing in `specs/003-viral-growth-batch1/listing/vi.md`
- [ ] T037 [P] [US4] Write Spanish listing in `specs/003-viral-growth-batch1/listing/es.md`
- [ ] T038 [P] [US4] Write Portuguese (Brazil) listing in `specs/003-viral-growth-batch1/listing/pt-BR.md`
- [ ] T039 [P] [US4] Write Indonesian listing in `specs/003-viral-growth-batch1/listing/id.md`
- [ ] T040 [P] [US4] Write Russian listing in `specs/003-viral-growth-batch1/listing/ru.md`
- [ ] T041 [P] [US4] Write Japanese listing in `specs/003-viral-growth-batch1/listing/ja.md`

**Checkpoint**: All six locales render; listing text ready for Play Console

---

## Phase 7: Polish & Cross-Cutting Concerns

- [ ] T042 Build and test: run `.\gradlew.bat app:assembleDebug app:testDebugUnitTest app:lintDebug` and fix any failure
- [ ] T043 Run every scenario in `specs/003-viral-growth-batch1/quickstart.md`, including the Analytics consent check on the EEA debug geography
- [ ] T044 Regression check against the previous release: Physics card still locked for non-Pro (including via the tile), Pro purchase and restore unchanged, core snow usable without Pro

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: no dependencies
- **Foundational (Phase 2)**: depends on Setup; blocks all user stories
- **US1, US2, US3 (P1)**: start after Foundational; US2 needs T015 before T016; US3 needs T005 and T008
- **US4 (P2)**: last; depends on all other stories being merged
- **Polish**: depends on every story

### Story Dependencies

- **US1**: independent after Foundational
- **US2**: independent after T015 (intent extraction)
- **US3**: independent after Foundational
- **US4**: depends on all visible strings existing, so it runs last

### Parallel Opportunities

- Setup: T003 and T004 together
- Foundational: T005 and T008 together; T006 and T007 after T005
- US1: T010 and T011 together
- US4: T028 to T033 all together; T035 to T041 all together

---

## Parallel Example: US4 translations

```text
Task: "Create app/src/main/res/values-vi/strings.xml"
Task: "Create app/src/main/res/values-es/strings.xml"
Task: "Create app/src/main/res/values-pt-rBR/strings.xml"
Task: "Create app/src/main/res/values-in/strings.xml"
Task: "Create app/src/main/res/values-ru/strings.xml"
Task: "Create app/src/main/res/values-ja/strings.xml"
```

---

## Implementation Strategy

### MVP scope

Recommended MVP: **Setup + Foundational + US1 + US3**. US1 fixes the biggest drop-off; US3 gives the team crash and funnel data during the spike. Ship these first, then US2 (tile), then US4.

### Incremental delivery

1. Setup + Foundational → infrastructure merged, no visible change
2. US3 → telemetry live (urgent during the spike)
3. US1 → better onboarding
4. US2 → Quick Settings tile
5. US4 → localization and listing (may ship as a point release)

---

## Notes

- `[P]` = different files, no dependency on an incomplete task
- Commit after each task or logical group
- Validate each story at its checkpoint before moving on

## Summary

- **Total tasks**: 44
- **Setup**: 4 (T001–T004)
- **Foundational**: 5 (T005–T009)
- **US1**: 5 (T010–T014)
- **US2**: 4 (T015–T018)
- **US3**: 5 (T019–T023)
- **US4**: 18 (T024–T041)
- **Polish**: 3 (T042–T044)
- **Optional test tasks**: T010
- **Parallel tasks marked [P]**: 20

Format validation: every task starts with `- [ ]`, has a sequential ID, uses `[P]` only for parallelizable work, carries `[USn]` only in user story phases, and names an exact file path.
