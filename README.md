# UltraGlassmorphic Icons

An Android icon pack of layered glass icons: **210 apps x 5 styles**, plus 10 alternates, at 768x768. All icons share the same visual size.

## 5 Styles per App

1. **Glass** (default) - the icon with rich, saturated colour.
2. **Frosted Front** - a frosted glass panel across the lower half, with the symbol crisp on top.
3. **Glass Twin** - a solid coloured shape with its frosted copy in front.
4. **Glass Badge** - a deeper shade of the icon with a small frosted glass badge over the corner.
5. **Liquid Glass** - liquid glass waves inside the icon's own outline, bending the colours beneath.

Every style keeps the app's own brand colours. The pack covers Google, system, OnePlus and popular everyday apps.

Files are named after the app (`gmail`, `gmail_v2`, `gmail_v3`, `gmail_v4`, `gmail_v5`, `gmail_v5`, `gmail_v5`, `gmail_v5`), so they are easy to find in a launcher's icon picker.

## In-App Features

- **Variant Switcher & Preview Dialog** - Browse all 5 glass styles across the 4-column grid or tap any icon to inspect its label and all 5 styles.
- **In-App OTA Updater** - Clean full-width **Check for Updates (OTA)** button + **Auto-check OTA updates on launch** toggle. Automatically handles Android 8+ "Install unknown apps" permission, shows a download progress dialog, and launches the package installer.

## Structure

- `app/src/main/res/drawable-nodpi/` - the icons (`<app>.webp`, `_v2` to `_v5`) and wallpapers
- `app/src/main/res/xml/appfilter.xml` - links apps to their default icon
- `app/src/main/res/xml/drawable.xml` - icon picker list
- `app/src/main/res/values/icon_pack.xml` - icon list for the in-app grid
- `.github/workflows/build-apk.yml` - Automated debug APK artifact build on push to `main`
- `.github/workflows/ota-release.yml` - OTA release workflow passing dynamic `versionCode`/`versionName` into Gradle

## Credits

App IDs in `appfilter.xml` were checked against the public lists of [Lawnicons](https://github.com/LawnchairLauncher/lawnicons) and [Arcticons](https://github.com/Arcticons-Team/Arcticons). App names and logos belong to their owners.
