# Research & Technical Decisions: Google Screens Guard

**Feature**: `006-google-screens-guard`  
**Date**: 2026-12-11  
**Input**: `GOOGLE_SCREENS_QUARD_SPEC.md`, `specs/006-google-screens-guard/spec.md`, existing SnowScreen service & UI architecture

## Decision 1: Foreground Event Detection & API 24–37 Compatibility
- **Decision**: Use Android `UsageStatsManager.queryEvents(start, end)` inspecting events where `event.eventType == EVENT_ACTIVITY_RESUMED` (`1`, equivalent to `UsageEvents.Event.ACTIVITY_RESUMED` on API 29+ and `MOVE_TO_FOREGROUND` on API 24–28), paired with `AppOpsManager.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, ...)` on API 29+ (`Build.VERSION_CODES.Q`) and `checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, ...)` on API 24–28.
- **Rationale**: `UsageEvents.Event.ACTIVITY_RESUMED` compile-time constant was introduced in Android 10 (API 29), while SnowScreen targets `minSdk = 24` (`compileSdk = 37`). Using the stable constant value `1` (documented identically across `MOVE_TO_FOREGROUND` and `ACTIVITY_RESUMED`) avoids `NoSuchFieldError`/lint warnings on API 24–28 while matching `GOOGLE_SCREENS_QUARD_SPEC.md`. Pure event parsing and adaptive cadence calculation are isolated in testable pure-Kotlin logic (`SensitiveScreenRules` and polling state machine helpers) so JVM unit tests cover 100% of matching, window clamping, and interval decisions.
- **Alternatives considered**:
  - `AccessibilityService`: More intrusive, heavy Google Play policy review burden, unnecessary for coarse app/activity switch detection.
  - `ActivityManager.getRunningTasks`: Deprecated and stripped for third-party apps since Lollipop.

## Decision 2: Isolating Guard Auto-Hide from User Manual Pause (`SnowService`)
- **Decision**: Keep user-initiated `isPaused` (`ACTION_PAUSE` / `ACTION_RESUME`, `View.GONE`, Notification action & status text `"Paused"`) completely separate from `isGuarded` (automatic Google Screens Guard state). Manage all `SnowView` visibility, alpha fade, and pause calls through a single `syncOverlayPresentation(fadeInOnReveal: Boolean)` method in `SnowService`.
- **Rationale**: In `SnowService.kt`, `setPaused(true)` mutates companion `isPaused`, updates the foreground notification to `"Paused"`, and sets `View.GONE`. If Google Screens Guard reused `isPaused`, switching into Gmail or Play Store would flicker the notification and overwrite a user's manual pause when exiting back to Home. Keeping `isGuarded` independent guarantees:
  1. `isPaused == true` always wins -> `View.GONE` + `snowView.setPaused(true)`.
  2. `!isPaused && isGuarded` -> `snowView.animate().cancel()`, `alpha = 0f`, `visibility = View.INVISIBLE` (`0 ms`), `snowView.setPaused(true)`.
  3. `!isPaused && !isGuarded` -> `snowView.setPaused(false)`, `visibility = View.VISIBLE`, and `400 ms` `alpha(1f)` fade-in when transitioning from guarded (`fadeInOnReveal = true`) without recreating the `WindowManager` view.
- **Alternatives considered**:
  - Calling `windowManager.removeView` / `addView` on each protected screen switch: Causes visible frame stutter, allocates binder transactions, and loses live snow particle positions.
  - Letting `SnowService.setPaused` handle both: Corrupts notification state and loses manual-pause intent.

## Decision 3: Screen Off, Keyguard Unlock, and Zero-Flash Initial Evaluation
- **Decision**: Integrate `ForegroundScreenMonitor` directly into `SnowService`'s existing `screenReceiver` (`ACTION_SCREEN_OFF`, `ACTION_SCREEN_ON`, `ACTION_USER_PRESENT`) and `keyguardManager.isKeyguardLocked`. Trigger an immediate synchronous poll (`pollNow()`) when `SnowService` starts the guard and when the user unlocks (`onScreenOn()` with `!isKeyguardLocked`), and call `syncOverlayPresentation(fadeInOnReveal = false)` right after `reattachOverlay()` completes.
- **Rationale**: In `GOOGLE_SCREENS_QUARD_SPEC.md`, stopping polling when screen is off or locked saves battery and resets foreground tracking, while `SnowService` already runs `reattachOverlay()` on unlock to prevent frozen frames on One UI. Running an immediate synchronous `24h` event window scan upon service start and device unlock avoids a `300 ms` flash where snow would briefly appear and block the first tap if the user unlocks directly into Play Store or Gmail.
- **Alternatives considered**:
  - Waiting for the first `Handler.post` / `postDelayed` tick after unlock: Leaves a race window between `reattachOverlay()` adding a visible `SnowView` and the delayed poll firing.

## Decision 4: Settings Persistence, Intent Synchronization & Pro Gating
- **Decision**: Add `googleGuardEnabled: Boolean = true` to `SnowSettings`, persist via `SnowPreferences` (`KEY_GOOGLE_GUARD`), propagate via `SnowIntents.putSnowSettings` and `SnowService.applyIntentExtras`, and intentionally **exempt** `googleGuardEnabled` from `SnowService.withProGates()` (remains `true`/user-controlled for free users). Also trigger `sendUpdate()` from `MainActivity` when `ON_RESUME` detects Usage Access transitioned from denied -> granted while `SnowService.isRunning`.
- **Rationale**: Satisfies FR-001 (free for all users), FR-004 (live toggle even while snow is already running, plus instant recognition on return from system Settings), and Quick Settings Tile parity (`SnowTileService` already reloads `SnowPreferences` via `putSnowSettings`). Weather presets (`Gentle`, `Blizzard`, `Magical`) leave `googleGuardEnabled` untouched.
- **Alternatives considered**:
  - Storing `googleGuardEnabled` in a separate `SharedPreferences` file: Splits snow service configuration unnecessarily and complicates `SnowTileService` and `ACTION_UPDATE` intent propagation.

## Decision 5: Optional Usage Access Intent Deep-Linking & OEM Fallback
- **Decision**: Implement `UsageAccessHelper.openUsageAccessSettings(context)` to launch `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)` with `data = Uri.fromParts("package", context.packageName, null)`, falling back cleanly in a `try/catch` (`ActivityNotFoundException` / `SecurityException`) to `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)` without `data` (and `FLAG_ACTIVITY_NEW_TASK` only when called from non-Activity contexts).
- **Rationale**: Some OEM ROMs (MIUI, HyperOS, older ColorOS/EMUI builds) throw `ActivityNotFoundException` or ignore package-scoped Usage Access URIs. The fallback prevents crashes and matches §2 of `GOOGLE_SCREENS_QUARD_SPEC.md`.

## Decision 6: Privacy & Telemetry Guarantees
- **Decision**: Never pass any foreground `packageName`, `className`, `ScreenComponent`, or blocked match count to `AnalyticsTracker`, Firebase Crashlytics, `Log.*`, or `SharedPreferences`. Keep rule matching strictly ephemeral in RAM inside `ForegroundScreenMonitor`.
- **Rationale**: Satisfies FR-010 / SC-005 and minimizes Google Play Store policy review risk associated with `PACKAGE_USAGE_STATS`.
