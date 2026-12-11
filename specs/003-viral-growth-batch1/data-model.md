# Data Model: Viral Growth Batch 1

## PaywallCopy (remote, read-only in app)

| Field | Type | Default (in-app, localized string) |
|-------|------|------------------|
| `headline` | String | "Go Pro" |
| `subheadline` | String | "Full control over your snowfall, with no ads." |
| `ctaLabel` | String | "Unlock Pro" |

Remote values are used only when set on the server; otherwise the localized app string is shown.

## FunnelEvent (analytics, see `contracts/analytics-events.md`)

Not stored locally. Each event is emitted once per user per step where the step is one-time (`permission_granted`, `first_snow_start`). `paywall_viewed`, `purchase_completed`, `restore_result` are emitted on each occurrence.

## Relationships

- `PaywallCopy` comes from Remote Config and falls back to its in-app defaults when remote values are missing or stale.
- `RestoreResult` (existing enum in `BillingManager`) is reported as the `restore_result` event parameter.
