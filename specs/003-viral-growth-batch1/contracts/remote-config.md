# Contract: Remote Config keys

Defaults live in `app/src/main/res/xml/remote_config_defaults.xml`. The app must behave correctly with defaults only (offline first launch).

| Key | Type | Default | Used by |
|-----|------|---------|---------|
| `paywall_headline` | String | "Go Pro" | Pro dialog |
| `paywall_subheadline` | String | "Full control over your snowfall, with no ads." | Pro dialog |
| `paywall_cta_label` | String | "Unlock Pro" | Pro dialog |

Fetch policy: fetch on app start with a minimum interval of 1 hour; `fetchAndActivate()` runs off the main thread. A fetch failure keeps the last activated values or defaults.
