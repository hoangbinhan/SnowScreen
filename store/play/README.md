# Google Play listing: Snow Screen (en-US)

Everything in this folder is ready to paste or upload in Play Console > Grow users > Store presence > Main store listing.

| Field | Value | Length |
|---|---|---|
| App name (suggested, max 30) | Snow Screen: Falling Snow | 25 |
| Alternative app name | Snow Screen: Snow Effect | 24 |
| Short description (max 80) | Falling snow effect over your home screen & apps, plus a snow live wallpaper | 76 |
| Full description (max 4000) | [description-en-US.txt](description-en-US.txt) | 3698 |

## Target keywords

Main: snow, falling snow, snow effect, snowfall, snow live wallpaper, snow on screen, winter.
Supporting: lock screen, home screen, overlay, snowflake, blizzard, 3D, tilt, Christmas, New Year.

Rules the copy follows (Google Play metadata policy): no "best", "#1", "free" or price claims, no other app names, no keyword lists, one emoji per section heading at most, every feature matches the app on master (v1.14, 57 languages). The copy does not say "no ads" for free users, because the free version shows ads; "No ads" is listed only under Pro.

## Graphics

| File | Size | What it shows |
|---|---|---|
| `feature-graphic-1024x500.png` | 1024x500 | Title, tagline, three feature chips, phone with snow on the home screen |
| `screenshots/01-home-1080x1920.png` | 1080x1920 | Snow over the home screen and status bar, snow pile-up at the bottom |
| `screenshots/02-chat-1080x1920.png` | 1080x1920 | Snow over a chat app |
| `screenshots/03-shapes-1080x1920.png` | 1080x1920 | Snowflake Shapes card with the 9 shapes (some in Pro colors) |
| `screenshots/04-tilt-1080x1920.png` | 1080x1920 | Tilted phone, tilt sensor wind |
| `screenshots/05-lock-1080x1920.png` | 1080x1920 | Lock screen with the snow live wallpaper |
| `screenshots/06-app-1080x1920.png` | 1080x1920 | Main screen: Start button, presets, Guard, Live wallpaper card |

Upload the screenshots in this order: the first three show in search results.

### How they are made

`tools/make_graphics.py` draws every image in code with Pillow and NumPy. There are no stock photos, icons or third-party artwork. The phone frame is generic (no brand), the home-screen icons are simple shapes drawn in code, and the in-app screens copy the real colors, texts and layout from `MainActivity.kt` and `res/values/strings*.xml`.

The phone screens are mock-ups, not captures from a device: the cloud build has no Android SDK. They leave out the banner ad that free users see at the bottom of the main screen.

To use real captures instead, take phone screenshots and save them as `store/play/raw/<id>.png`, where `<id>` is `home`, `chat`, `shapes`, `tilt`, `lock` or `app`. Then run:

```
python3 store/play/tools/make_graphics.py
```

Each raw file replaces the mock-up inside the phone frame; captions and background stay the same. `--only feature,home` rebuilds just some images.

Requirements: Python 3.10+, `pip install pillow numpy`, the Inter font and Noto Color Emoji (on Debian/Ubuntu: `fonts-inter fonts-noto-color-emoji`).

### Licenses

| Asset | License |
|---|---|
| All artwork, snowflakes, scenery, phone frame | Drawn by `make_graphics.py`, part of this repo |
| Inter font (text in the images) | SIL Open Font License 1.1 |
| Noto Color Emoji (❄️ 🛑 ❔ 🌐 🛡️ 🖼️ 🔒 as in the app UI) | SIL Open Font License 1.1 |

Both fonts are only rasterised into the images; no font file is shipped.
