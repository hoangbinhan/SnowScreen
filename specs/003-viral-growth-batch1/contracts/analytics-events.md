# Contract: Analytics events

Emitted only through `AnalyticsTracker`. Names are snake_case; parameters are strings or longs. No personal data.

| Event | When | Parameters |
|-------|------|------------|
| `permission_granted` | Overlay permission first detected as granted (one time) | `source`: `guide` or `settings` |
| `first_snow_start` | Snow started for the first time on this install (one time) | none |
| `paywall_viewed` | Pro dialog shown | `origin`: `configuration`, `physics` |
| `purchase_completed` | Purchase acknowledged and Pro set | `origin` |
| `restore_result` | Restore finished | `result`: `restored`, `not_found`, `unavailable`; `origin` |
| `tile_toggled` | Quick Settings tile pressed | `action`: `start`, `stop` |

Consent rule: if UMP reports consent is required and not given, no event is sent (`setAnalyticsCollectionEnabled(false)`).

Crash reporting is separate (Crashlytics) and is not covered by this contract.
