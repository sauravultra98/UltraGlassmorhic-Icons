# UltraGlassmorphic Icons

An Android Icon Pack featuring **192x192px** frosted-glassmorphic icons with vibrant gradient backplates, backdrop-blurred translucent glass foregrounds, and clean minimalist glyphs.

## Structure

- `app/src/main/res/drawable-nodpi/` — 192x192px glassmorphic PNG icons
- `app/src/main/res/xml/appfilter.xml` — Component-to-drawable mappings for supported apps
- `app/src/main/res/xml/drawable.xml` — Icon picker manifest
- `app/src/main/res/values/icon_pack.xml` — Launcher icon pack array
- `scripts/generate_icons.py` — Python (Pillow) generator script for all icons and XMLs

## Supported Launchers

Includes intent filters for Nova Launcher, Lawnchair, Niagara Launcher, Smart Launcher, Hyperion, Apex, ADW, and OnePlus/ColorOS icon pack pickers.

## Regenerating Icons

```bash
python3 scripts/generate_icons.py
```

## Building

Open in Android Studio or build with Gradle:

```bash
./gradlew assembleRelease
```
