# UltraGlassmorphic Icons

An Android Icon Pack featuring **512x512px** frameless frosted-glassmorphic icons with real Gaussian-blurred color bleed, diffused color-matched ambient shadows, crisp 3D top-left rim highlights, and distinct layered silhouettes matching each app's category.

## Features

- **94 Custom Layered Glassmorphic Icons** (512x512 transparent PNGs) + pack launcher icon:
  - Folder with tab & frosted front pocket (`MiXplorer`, `Documents`)
  - Open frosted envelope with rising letter & crisp lines (`Outlook`, `Adobe Acrobat`, `WPS Office`)
  - Overlapping rounded chat bubbles with smooth tails (`WhatsApp`, `Teams`, `Messages`, `exteraGram`, `Reddit`, `Facebook`)
  - Notched frosted bookmark + backing card (`Notes`, `Tips`, `ColorNote`, `Layers`, `Icon Mixer`, `Morphe`, `Alchemicon Pack`, `Theme Store`)
  - Binder-ring calendar (`Workday`)
  - Puffy glowing cloud with download/upload arrow (`1DM+`, `Seal`, `Drive`, `Mobilism`, `OS Updater`)
  - Smooth rounded play triangles, camera + lens ring, layered gallery peaks, curved shields, wallets, shopping bags, globes, search pill + magnifier, 4-point AI sparkles, location pins, remotes, user silhouettes, clocks, gears, code brackets, and gamepads.
- **In-App Preview Grid & Label Dialog** — browse all icons in a 4-column grid; tap any icon to inspect its full label and enlarged preview.
- **In-App OTA Updater** — toggle **Auto OTA updates** or tap **Check OTA** to fetch `ota.json`, prompt for Android's "Install unknown apps" permission if needed, download the APK with progress feedback, and launch the installer directly.

## Structure

- `app/src/main/res/drawable-nodpi/` — 512x512px frameless glassmorphic PNG icons
- `app/src/main/res/xml/appfilter.xml` — Component-to-drawable mappings
- `app/src/main/res/xml/drawable.xml` — Icon picker manifest
- `app/src/main/res/values/icon_pack.xml` — Launcher icon pack array
- `scripts/generate_icons.py` — Pure-Python parallel SDF + Gaussian-blur icon generator (zero external dependencies)
- `.github/workflows/build-apk.yml` — Automated debug APK artifact build on push to `main`
- `.github/workflows/ota-release.yml` — OTA release workflow passing dynamic `versionCode`/`versionName` into Gradle and publishing `ota.json` + APK to GitHub Releases

## Regenerating Icons

```bash
python3 scripts/generate_icons.py
```

## Building

```bash
gradle assembleDebug
```
