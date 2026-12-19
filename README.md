# UltraGlassmorphic Icons (v3.0.0)

An Android Icon Pack featuring **470 frameless 512x512px glassmorphic icons** (**94 apps × 5 distinct glass variants**) with real 3-pass Gaussian-blurred color bleed, diffused color-matched ambient shadows, crisp 3D top-left rim highlights, and brand-faithful layered silhouettes.

## 5 Glassmorphic Variants per App

1. **Classic Frost** (default) — Reference-matched milky acrylic with vibrant backplate color bleed.
2. **Crystal Tint** — Saturated luminous colored glass with heightened clarity.
3. **Dual Glow** — Shifted dual-tone gradient with a dreamy ambient halo shadow.
4. **Obsidian Glass** — Smoked dark frosted acrylic for dark wallpapers with a glowing core.
5. **Soft Pearl** — Airy pearlescent white with subtle pastel bloom and readable accent glyphs.

All 5 variants are grouped as categories inside `app/src/main/res/xml/drawable.xml`, so supported launchers let you pick any variant per app. Inside the app, use the top **variant chips** to switch the whole grid live or **tap any icon** to compare all 5 variants side-by-side.

## In-App Features

- **Variant Switcher & Preview Dialog** — Browse all 5 glass styles across the 4-column grid or tap any icon to inspect its label and all 5 variants.
- **In-App OTA Updater** — Clean full-width **Check for Updates (OTA)** button + **Auto-check OTA updates on launch** toggle. Automatically handles Android 8+ "Install unknown apps" permission, shows a download progress dialog, and launches the package installer.

## Structure

- `app/src/main/res/drawable-nodpi/` — 470+ 512x512px transparent PNG icons (`ic_<app>.png`, `_v2`–`_v5`)
- `app/src/main/res/xml/appfilter.xml` — Default component-to-drawable mappings
- `app/src/main/res/xml/drawable.xml` — Categorized icon picker manifest (all 5 variants)
- `app/src/main/res/values/icon_pack.xml` — Base app icon list
- `scripts/generate_icons.py` — Pure-Python parallel SDF + Gaussian-blur 5-variant generator
- `.github/workflows/build-apk.yml` — Automated debug APK artifact build on push to `main`
- `.github/workflows/ota-release.yml` — OTA release workflow passing dynamic `versionCode`/`versionName` into Gradle

## Regenerating Icons

```bash
python3 scripts/generate_icons.py
```
