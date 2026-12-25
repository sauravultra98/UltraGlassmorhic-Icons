# UltraGlassmorphic Icons

An Android icon pack of layered glass icons: **848 apps x 6 styles**, plus 126 extra designs in the same styles, 44 alternates and 26 wallpapers. All icons share the same visual size and keep the app's own brand colours.

![All 6 styles](preview1.png)

## 6 Styles per App

1. **Glass** (default) - the icon with rich, saturated colour.
2. **Frosted Front** - a frosted glass panel across the lower half, with the symbol crisp on top.
3. **Glass Twin** - a solid coloured shape with its frosted copy in front.
4. **Glass Badge** - a deeper shade of the icon with a small frosted glass badge over the corner.
5. **Clear Circle** - two round glass layers with only a light frost.
6. **White Frost** - a thick white frosted copy of the icon in front of its vivid copy.

WhatsApp, Instagram, Telegram, Chrome, Gmail, Camera, Google Camera, GitHub, 1DM, Uber, Amazon, Aadhaar, BHIM, Ultra Player, BitChord, Adobe Reader, Antigravity, Downloads, Gemini, Edge, Flow, Maps, Drive, Lens, Phone, Gallery, MovieBox and more also come in extra designs (`whatsapp_alt2`, `telegram_alt`, ...).

The pack covers Google, system, OnePlus, Samsung, Xiaomi, social, music, video, wallpaper, work and timesheet, shopping, travel, finance and game apps.

Files are named after the app (`gmail`, `gmail_v2`, `gmail_v3`, `gmail_v4`, `gmail_v7`, `gmail_v10`), so they are easy to find in a launcher's icon picker.

![Apps in the pack](preview2.png)

![Extra designs](preview3.png)

![Wallpapers](preview4.png)

![Widgets](preview5.png)

## The App

- **Icons** - search every app, switch between the 6 styles, and tap an icon to see all of them.
- **Icon picker** - launchers can open the pack to choose any style for a single app.
- **Wallpapers** - 26 frosted and liquid glass wallpapers. Swipe through them full screen, download them, or set them on the home screen, lock screen or both, with optional scrolling across home screens.
- **Widgets** - 26 glass widgets: a red hour glass clock in three sizes, three Google search bars in glass frames (prism glass with a rainbow rim, iridescent hologram and dark glass), a frosted search bar with the weather at the end, a frosted weather pill, clock, weather and dial (each in clear, milky or dark glass), fluid red clocks and dial, OnePlus style clock and dial with red accents, liquid glass clock and weather, clock, weather, clock and weather, and four more Google search bars, in four looks.
- **Updates** - finds new releases of this repository, shows what changed, downloads with progress, checks the file and opens the installer.
- Follows the system light and dark mode.

## Structure

- `app/src/main/res/drawable-nodpi/` - icons (`<app>.webp`, `_v2`, `_v3`, `_v4`, `_v7`, `_v10`) and wallpapers (`wp_*`)
- `app/src/main/res/xml/appfilter.xml` - links apps to their default icon
- `app/src/main/res/xml/drawable.xml` - icon picker list
- `app/src/main/res/values/icon_pack.xml` - icon and wallpaper lists for the app
- `.github/workflows/build-apk.yml` - builds a debug APK on every push to `main`
- `.github/workflows/ota-release.yml` - publishes a release from a `v*` tag

## Credits

App IDs in `appfilter.xml` were checked against the public lists of [Lawnicons](https://github.com/LawnchairLauncher/lawnicons) and [Arcticons](https://github.com/Arcticons-Team/Arcticons). App names and logos belong to their owners.
- Weather data by [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0)
- Red-accent clock digits are a modified subset of [Roboto](https://github.com/googlefonts/roboto-classic) (Apache License 2.0)
