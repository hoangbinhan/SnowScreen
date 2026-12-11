# Tasks: Google Screens Guard (Auto-Hide Overlay on Touch-Protected Screens)

**Input**: Design documents from `specs/006-google-screens-guard/`
**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [guard-service-contract.md](contracts/guard-service-contract.md), [quickstart.md](quickstart.md)

**Tests**: JVM unit tests are included for rule matching, adaptive polling tracker logic, and settings defaults per [quickstart.md](quickstart.md).

**Organization**: Tasks are grouped by user story so each increment can be implemented and tested independently.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: User story mapping (`[US1]`, `[US2]`, `[US3]`)
- All paths are relative to repository root

---

## Phase 1: Setup (Shared Permissions & Utilities)

**Purpose**: Declare required protected permission and isolate Usage Access AppOps/Settings helpers compatible across API 24–37.

- [X] T001 Declare `android.permission.PACKAGE_USAGE_STATS` (`tools:ignore="ProtectedPermissions"`) in `app/src/main/AndroidManifest.xml`
- [X] T002 [P] Create `UsageAccessHelper` implementing `hasUsageAccess(context)` (API 29+ `unsafeCheckOpNoThrow` and API 24–28 `checkOpNoThrow`) and `openUsageAccessSettings(context)` with OEM fallback in `app/src/main/java/com/example/snowscreen/service/guard/UsageAccessHelper.kt`

---

## Phase 2: Foundational (Settings, Preferences & Service Intent Contract)

**Purpose**: Plumb the free user preference across settings, disk persistence, intents, and service Pro-gate exemptions before wiring runtime guard and UI.

**⚠️ CRITICAL**: Complete this phase before starting User Story integration in `SnowService` and `MainActivity`.

- [X] T003 Add `googleGuardEnabled` (`data-model.md`: `SnowSettings.googleGuardEnabled`) in `app/src/main/java/com/example/snowscreen/model/SnowSettings.kt`
- [X] T004 Persist and load `google_guard_enabled` (`data-model.md`: `SnowSettings.googleGuardEnabled`) in `app/src/main/java/com/example/snowscreen/model/SnowPreferences.kt`
- [X] T005 Add `EXTRA_GOOGLE_GUARD` to `putSnowSettings` (`app/src/main/java/com/example/snowscreen/service/SnowIntents.kt`) and `applyIntentExtras` while preserving `SnowSettings.googleGuardEnabled` unchanged in `withProGates()` (`app/src/main/java/com/example/snowscreen/service/SnowService.kt`)

**Checkpoint**: Settings persistence and Intent contracts are ready for runtime guard and Compose UI work.

---

## Phase 3: User Story 1 - Automatic Overlay Hiding on Touch-Blocked Google & System Screens (Priority: P1) 🎯 MVP

**Goal**: Automatically detect protected foreground screens via adaptive UsageStats polling and hide/reveal the overlay seamlessly without disturbing manual pause or causing lock-screen flashes.

**Independent Test**: With Usage Access granted and snow active, opening Play Store or Gmail hides snow immediately (`0 ms` alpha drop + paused rendering) so taps register, and returning Home fades snow back in smoothly over `400 ms` while keeping manual pause independent.

- [X] T006 [P] [US1] Define `ScreenComponent` (`data-model.md`: `ScreenComponent.packageName`, `ScreenComponent.className`) and `SensitiveScreenRules` (`data-model.md`: `SensitiveScreenRules.blockedPackages`, `SensitiveScreenRules.blockedActivities`) matching `GOOGLE_SCREENS_QUARD_SPEC.md` in `app/src/main/java/com/example/snowscreen/service/guard/SensitiveScreenRules.kt`
- [X] T007 [US1] Implement `ForegroundScreenMonitor` managing `Guard Monitoring State` (`data-model.md`: `ForegroundScreenMonitor.monitoringActive`, `ForegroundScreenMonitor.lastQueryTimestamp`, `ForegroundScreenMonitor.currentComponent`, `ForegroundScreenMonitor.lastChangeElapsedMs`) with API 24–37 `ACTIVITY_RESUMED` (`1`) event scanning and zero analytics/disk persistence in `app/src/main/java/com/example/snowscreen/service/guard/ForegroundScreenMonitor.kt` (depends on T002, T006)
- [X] T008 [US1] Instantiate `ForegroundScreenMonitor` in `SnowService.onCreate()`, clean up in `onDestroy()`, update monitoring state on `ACTION_START` / `ACTION_UPDATE` (respecting `SnowSettings.googleGuardEnabled`), and add `isGuarded` state separate from `isPaused` in `app/src/main/java/com/example/snowscreen/service/SnowService.kt` (depends on T005, T007)
- [X] T009 [US1] Connect `ForegroundScreenMonitor` to `onScreenOff()`, `onScreenOn()`, `reattachOverlay()`, and `showSnowOverlay()` so polling stops completely when screen-off or locked and triggers an immediate synchronous check on start/unlock with zero visible flash in `app/src/main/java/com/example/snowscreen/service/SnowService.kt` (depends on T008)
- [X] T010 [US1] Implement unified `syncOverlayPresentation(fadeInOnReveal)` enforcing manual `isPaused` precedence (`View.GONE`), zero-delay guard hide (`alpha = 0f`, `View.INVISIBLE`, `setPaused(true)`), and `400 ms` fade-in reveal on unguard without modifying notification text/actions in `app/src/main/java/com/example/snowscreen/service/SnowService.kt` (depends on T009)

**Checkpoint**: User Story 1 is functional end-to-end as a working MVP once Usage Access permission is granted in system Settings.

---

## Phase 4: User Story 2 - Optional Foreground Detection Permission Discovery & Status Feedback (Priority: P2)

**Goal**: Provide a calm, fixed inline Google Screens Guard card between Weather Presets and Snowflake Shapes that guides users to Usage Access settings when missing and transitions in-place to an `"Allowed"` status card with a live toggle switch once granted.

**Independent Test**: Without Usage Access, snow still runs and the inline card sits calmly between Weather Presets and Snowflake Shapes; tapping its action opens Usage Access settings, returning after granting transitions the card in-place to `"Allowed"` + an enabled switch, and toggling the switch updates running `SnowService` immediately.

- [X] T011 [P] [US2] Add English strings for Google Screens Guard prompt, CTA button, Allowed badge, and live toggle description in `app/src/main/res/values/strings.xml`
- [X] T012 [P] [US2] Add localized Google Screens Guard strings across all supported locales in `app/src/main/res/values-vi/strings.xml`, `app/src/main/res/values-es/strings.xml`, `app/src/main/res/values-in/strings.xml`, `app/src/main/res/values-ja/strings.xml`, `app/src/main/res/values-pt-rBR/strings.xml`, and `app/src/main/res/values-ru/strings.xml` (depends on T011)
- [X] T013 [US2] Track `hasUsageAccess` and `googleGuardEnabled` (`data-model.md`: `SnowSettings.googleGuardEnabled`), refresh `hasUsageAccess` inside `Lifecycle.Event.ON_RESUME` (invoking `sendUpdate()` when newly granted while `SnowService.isRunning`), and pass `googleGuardEnabled` in `currentSnowSettings()` without overwriting it on `WeatherMode` preset selection in `app/src/main/java/com/example/snowscreen/MainActivity.kt` (depends on T002, T004, T005)
- [X] T014 [US2] Render fixed non-dismissible `GoogleScreensGuardCard` composable between Weather Presets and Snowflake Shapes supporting in-place transition between prompt state (action calling `openUsageAccessSettings`) and granted state (`"Allowed"` badge + live `Switch` triggering `sendUpdate()`) in `app/src/main/java/com/example/snowscreen/MainActivity.kt` (depends on T011, T013)

**Checkpoint**: Full user-facing onboarding, live permission refresh, and in-app guard switch work seamlessly for both free and Pro users.

---

## Phase 5: User Story 3 - Protected Screen Scope & Battery-Conscious Responsiveness (Priority: P3)

**Goal**: Harden and verify adaptive polling cadences (`300 ms` / `1000 ms` / `5000 ms` / `off`), incremental query boundaries, and strict package + activity rule matching via pure-Kotlin helpers and JVM unit tests.

**Independent Test**: Automated JVM unit tests pass for all curated packages/activities, polling delay calculation, 24h initial lookback & timestamp advancement, and unguard resets when permission is missing/revoked, screen is off/locked, or guard is toggled off.

- [X] T015 [P] [US3] Extract pure-Kotlin cadence & state evaluator helper (`ForegroundGuardTracker` or companion state reducer) covering `300 ms` (< 10 s), `1000 ms` steady state, `5000 ms` no-permission cadence, `86_400_000 ms` initial window, and state resets in `app/src/main/java/com/example/snowscreen/service/guard/ForegroundScreenMonitor.kt` (depends on T007)
- [X] T016 [P] [US3] Add unit tests verifying all 6 `SensitiveScreenRules.blockedPackages`, all 7 `SensitiveScreenRules.blockedActivities`, negative sub-activity/unrelated-app cases, and `null` input handling in `app/src/test/java/com/example/snowscreen/service/guard/SensitiveScreenRulesTest.kt` (depends on T006)
- [X] T017 [P] [US3] Add unit tests covering initial 24h window calculation, `event.timeStamp + 1` progression, `300 ms`/`1000 ms`/`5000 ms` cadence transitions, and immediate unguard resets on disable/revoke/screen-off in `app/src/test/java/com/example/snowscreen/service/guard/ForegroundGuardTrackerTest.kt` (depends on T015)
- [X] T018 [P] [US3] Update unit tests verifying `SnowSettings.googleGuardEnabled` defaults to `true` and survives standard configuration copies in `app/src/test/java/com/example/snowscreen/model/SnowSettingsTest.kt` (depends on T003)

**Checkpoint**: Rule accuracy, adaptive timing invariants, and settings contracts are regression-tested via JVM JUnit tests.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Final privacy/Play-policy verification, Quick Settings Tile compatibility check, and full test/build validation.

- [X] T019 Audit `AnalyticsTracker`, `SnowTileService`, and `service/guard/` files (`app/src/main/java/com/example/snowscreen/`) to verify Quick Settings Tile compatibility (`tile/SnowTileService.kt`) and confirm zero foreground package/class names are logged, persisted, or sent to telemetry
- [X] T020 Run `.\gradlew.bat testDebugUnitTest assembleDebug --rerun-tasks` and verify outputs match [quickstart.md](quickstart.md) expectations

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Starts immediately (`T001` and `T002` can run in parallel).
- **Foundational (Phase 2)**: `T003` -> `T004` -> `T005`; blocks Phase 3 (`T008`) and Phase 4 (`T013`).
- **User Story 1 (Phase 3 - MVP)**: `T006` can run in parallel with Phase 2; `T007` -> `T008` -> `T009` -> `T010`.
- **User Story 2 (Phase 4)**: `T011` and `T012` can start immediately in parallel with Phase 2/3; `T013` -> `T014` depend on `T002`, `T004`, `T005`.
- **User Story 3 (Phase 5)**: `T015`, `T016`, `T017`, `T018` can mostly run in parallel once their respective production classes (`T003`, `T006`, `T007`) exist.
- **Polish (Phase 6)**: Runs after Phases 1–5 complete.

### Parallel Opportunities

- `T001`, `T002`, `T006`, `T011` touch completely separate files and can run concurrently at the start.
- After `T011` creates English string keys, `T012` (all 6 locale files) can run in parallel with `T007`–`T010` (`ForegroundScreenMonitor` + `SnowService`).
- All unit test suites (`T016`, `T017`, `T018`) live in separate files and can be implemented in parallel.

### Parallel Example: MVP + Localization Kickoff

```text
Parallel batch 1:
- T001 (AndroidManifest.xml)
- T002 (UsageAccessHelper.kt)
- T006 (SensitiveScreenRules.kt)
- T011 (res/values/strings.xml)
```

---

## Implementation Strategy

### MVP First (Phase 1 + Phase 2 + User Story 1)

1. Complete `T001`–`T005` (permission, helper, settings plumbing).
2. Complete `T006`–`T010` (`SensitiveScreenRules`, `ForegroundScreenMonitor`, `SnowService` guard wiring).
3. Validate overlay auto-hide/fade-in behavior manually (granting Usage Access manually via Android Settings for MVP validation).

### Incremental Delivery

1. Add User Story 2 (`T011`–`T014`) for in-app discovery, automatic `ON_RESUME` status transition, and persistent live switch.
2. Add User Story 3 (`T015`–`T018`) for pure-Kotlin cadence verification and automated JVM unit test coverage.
3. Run Phase 6 (`T019`–`T020`) privacy audit + full Gradle test & APK build check.
