# 008 More languages, snowy countries first

## Ask
Hoang (Dec 16, 2026): sort the language list by popularity with snowy countries on top, and add as many languages as possible.

## What changed
- 33 new translations, 57 in total: fi, sv, nb, da, is, et, lv, lt, cs, sk, uz, tg, mn, hu, sl, hr, sr (Cyrillic),
  mk, bg, ka, hy, az, pt-PT, bn, ur, fa, ms, el, he, sq, ca, sw, ta. Every one has all 142 strings, notification text included.
- `LanguageCatalog.all` is now in picker order: Russia and the CIS, Central/Eastern Europe, Nordic and Baltic countries,
  other places with winters (Japan, Korea, Central Asia, Balkans, Caucasus, Turkey, China, Western Europe), then the
  biggest remaining languages by speakers.
- The picker shows "Phone language" first, then the phone's own language (when translated), then that order, and opens
  scrolled to the current choice.
- Matching: exact region first (pt-PT gets European Portuguese), legacy Java codes iw -> he and no -> nb handled.
- Resource folders: Hebrew is `values-iw`, Portuguese (Portugal) `values-pt-rPT`, Norwegian `values-nb`.
- `locales_config.xml` lists all 57.

## Notes
- All new texts are machine translated. Native review is most worth it for tg, mn, uz, ka, hy, bn, ta, ur, fa, he, sw
  (and kk, ky from before).
- Serbian ships in Cyrillic only; phones set to Serbian Latin get Cyrillic.
- ur, fa, he are right-to-left (manifest already has supportsRtl).

## Tests
`LanguageCatalogTest`: snowy markets first, phone language pinned, every translation has every string, locale config
matches, regional/legacy matching. Not built on Android (no SDK in the cloud session).
