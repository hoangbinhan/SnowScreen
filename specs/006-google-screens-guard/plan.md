# Implementation Plan: Google Screens Guard (Auto-Hide Overlay on Touch-Protected Screens)

**Branch**: `006-google-screens-guard` | **Date**: 2026-12-11 | **Spec**: [spec.md](spec.md)  
**Input**: Feature specification from `specs/006-google-screens-guard/spec.md`

## Summary

Eliminate touch-blocking on Google and Android system screens (`filterTouchesWhenObscured` / obscured-touch window rules) by integrating **Google Screens Guard** into SnowScreen as an optional, free capability. The solution adds `PACKAGE_USAGE_STATS` support (`UsageStatsManager.queryEvents` + `AppOpsManager` across API 24–37), a battery-adaptive `ForegroundScreenMonitor` synchronized with `SnowService`'s screen/keyguard lifecycle, isolated overlay hide/fade control (`View.INVISIBLE` + `alpha = 0f` + paused `Choreographer` vs `400 ms` fade-in) that never interferes with manual `isPaused`, and a fixed inline Compose card between Weather Presets and Snowflake Shapes in `MainActivity`.

## Technical Context

**Language/Version**: Kotlin `2.2.10` / Java 11 bytecode target (`compileSdk = 37`, `minSdk = 24`, `targetSdk = 37`)  
**Primary Dependencies**: AndroidX Core/Activity Compose (`composeBom 2026.02.01`, Material 3), standard Android framework (`UsageStatsManager`, `AppOpsManager`, `KeyguardManager`, `Handler`, `Choreographer`, `WindowManager`); zero new third-party dependencies  
**Storage**: `SharedPreferences` (`snow_settings` via `SnowPreferences`) for persistent `google_guard_enabled` (`true` by default); foreground screen history kept strictly ephemeral in RAM  
**Testing**: JUnit 4 JVM unit tests (`app/src/test/...`) verified via `.\gradlew.bat testDebugUnitTest assembleDebug --rerun-tasks`, plus manual device checklist in [quickstart.md](quickstart.md)  
**Target Platform**: Android 7.0+ (`minSdk = 24`) through Android 16/17 (`targetSdk = 37`)  
**Project Type**: Native Android app (`app` single module)  
**Performance Goals**: Hidden within `<= 350 ms` of switching to a protected screen (`0 ms` flash on start/unlock via immediate initial check); `0` polling wakeups when screen-off, locked, or disabled; steady-state `1000 ms` cadence after `10 s`; paused `Choreographer` loop while guarded (`0` draw/step cost while hidden)  
**Constraints**: Zero persistence/analytics/logging of third-party package or class names (Play Policy compliance); free for all users (no Pro gate); strict separation from manual `isPaused` and notification state; smooth `400 ms` reveal without `WindowManager.removeView`/`addView` thrashing  
**Scale/Scope**: 6 whole-package rules + 7 `(packageName, className)` rules from `GOOGLE_SCREENS_QUARD_SPEC.md`, localized across all 7 existing resource locales (`values`, `es`, `in`, `ja`, `pt-rBR`, `ru`, `vi`)

## Constitution Check

*GATE: Passed pre-design & post-design.*  
Note: `.specify/memory/constitution.md` remains an uncustomized template placeholder in this repository. Applying standard SnowScreen quality & safety principles verified across previous specs:
- Zero new third-party libraries or broad invasive permissions (`QUERY_ALL_PACKAGES` avoided; `PACKAGE_USAGE_STATS` is optional and strictly ephemeral in-RAM).
- Preserves existing `SnowEngine` / `SnowView` physics & rendering pipeline unchanged.
- Modular separation into pure-Kotlin rule/tracker units testable on JVM without Android instrumentation harness dependencies.

## Project Structure

### Documentation (this feature)

```text
specs/006-google-screens-guard/
├── plan.md              # This file (/speckit-plan output)
├── research.md          # Phase 0 research decisions & tradeoffs
├── data-model.md        # Phase 1 entities, preferences & state machine
├── quickstart.md        # Phase 1 test & manual E2E checklist
├── contracts/
│   └── guard-service-contract.md  # Manifest, Intent, Monitor & Compose UI contracts
└── tasks.md             # Phase 2 task breakdown (/speckit-tasks)
```

### Source Code (repository root)

```text
app/src/main/
├── AndroidManifest.xml                                              # Add PACKAGE_USAGE_STATS permission
├── java/com/example/snowscreen/
│   ├── MainActivity.kt                                              # Usage Access resume sync + GoogleScreensGuardCard between Presets & Shapes
│   ├── model/
│   │   ├── SnowSettings.kt                                          # Add googleGuardEnabled: Boolean = true
│   │   └── SnowPreferences.kt                                       # Persist KEY_GOOGLE_GUARD
│   └── service/
│       ├── SnowIntents.kt                                           # Pass EXTRA_GOOGLE_GUARD
│       ├── SnowService.kt                                           # Wire ForegroundScreenMonitor, separate isGuarded from isPaused, reattach-safe sync
│       └── guard/
│           ├── SensitiveScreenRules.kt                              # ScreenComponent + curated blockedPackages & blockedActivities
│           ├── UsageAccessHelper.kt                                 # API 24-37 AppOps check + OEM-safe Settings Intent launcher
│           └── ForegroundScreenMonitor.kt                           # Adaptive 300ms/1000ms/5000ms/off state machine & testable tracker logic
└── res/values{,-es,-in,-ja,-pt-rBR,-ru,-vi}/strings.xml             # Guard card copy, status badge, CTA button strings

app/src/test/java/com/example/snowscreen/
├── model/SnowSettingsTest.kt                                        # Default & Pro-gate exemption assumptions
└── service/guard/
    ├── SensitiveScreenRulesTest.kt                                  # Package + Activity rule matching unit tests
    └── ForegroundGuardTrackerTest.kt                                # Window calculation, cadence & reset unit tests
```

**Structure Decision**: Matches SnowScreen's existing package layout (`com.hoangbinhan.snowscreen.service.snow` mapped under `java/com/example/snowscreen/service/snow/`), introducing a parallel `service/guard/` package (`com.hoangbinhan.snowscreen.service.guard`) so rule matching, Settings/AppOps handling, and adaptive polling remain cohesive, small, and easy to unit-test.

## Complexity Tracking

No constitution violations; zero additional dependencies or architectural layers beyond focused helper components in `service/guard/`.
