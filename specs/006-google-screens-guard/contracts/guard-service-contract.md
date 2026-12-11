# Contracts: Google Screens Guard Service & UI Integration

**Feature**: `006-google-screens-guard`  
**Date**: 2026-12-11

## 1. AndroidManifest & OS Permission Contract
- **Permission declaration**: `android.permission.PACKAGE_USAGE_STATS` (`tools:ignore="ProtectedPermissions"`).
- **Check**: `UsageAccessHelper.hasUsageAccess(context: Context): Boolean`
  - API 29+: `AppOpsManager.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED`
  - API 24–28: `AppOpsManager.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED`
- **Launch Settings**: `UsageAccessHelper.openUsageAccessSettings(context: Context)`
  - Primary `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)` with `Uri.fromParts("package", context.packageName, null)`
  - Fallback `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)` without URI on `ActivityNotFoundException` or `SecurityException`.

## 2. Intent Extra Contract (`SnowService` & `SnowIntents`)
- Constant: `SnowService.EXTRA_GOOGLE_GUARD = "EXTRA_GOOGLE_GUARD"`
- Writer (`putSnowSettings(settings)`): writes `settings.googleGuardEnabled`
- Reader (`applyIntentExtras(intent, base)`): reads `intent.getBooleanExtra(EXTRA_GOOGLE_GUARD, base.googleGuardEnabled)`
- Pro Gate Contract (`withProGates()`): `googleGuardEnabled` MUST NOT be overridden when `!isPro`.

## 3. `ForegroundScreenMonitor` Behavioral Contract
- Callback signature: `onGuardedChanged: (Boolean) -> Unit` (emitted on main thread only when boolean guarded result changes, or cleared on disable/revoke/screen-off).
- Methods:
  - `updateMonitoring(enabled: Boolean, screenActiveAndUnlocked: Boolean, syncImmediate: Boolean)`
    - When `enabled && screenActiveAndUnlocked`: starts adaptive polling; if `syncImmediate`, runs one synchronous `queryEvents` pass immediately before returning so `SnowService` knows guarded status prior to showing/reattaching `SnowView`.
    - When `!enabled || !screenActiveAndUnlocked`: removes pending callbacks, resets `lastQueryTimestamp = 0L`, clears `currentComponent = null`, notifies `false` if previously guarded.
  - `stop()`: tears down callbacks and listener in `SnowService.onDestroy()`.
- Privacy invariant: Never persist or log `packageName` / `className` outside in-memory comparison.

## 4. Main Screen Compose UI Contract (`MainActivity`)
- Fixed placement in vertical `Column`: immediately **below** the Weather Presets section and **above** the Snowflake Shapes card.
- Lifecycle sync: On `Lifecycle.Event.ON_RESUME`, recompute `hasUsageAccess = hasUsageAccess(context)`. If `!previousHasUsageAccess && hasUsageAccess && SnowService.isRunning`, invoke `sendUpdate()` so a running service activates immediate protection without waiting for the 5s timer.
- **State A (`!hasUsageAccess`)**:
  - Calm non-dismissible inline card displaying title ("Google Screens Guard"), explanation copy, and an outlined/tonal action button ("Allow Usage Access") calling `openUsageAccessSettings(context)`.
- **State B (`hasUsageAccess`)**:
  - Same card transitions in-place to display title + `"Allowed"` status chip + subtitle + Material 3 `Switch(checked = googleGuardEnabled)` calling `googleGuardEnabled = checked; sendUpdate()`.
