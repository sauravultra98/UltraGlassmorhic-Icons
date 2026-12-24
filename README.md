# UltraGlassmorphic Icons

An Android icon pack of layered glass icons: **812 apps x 14 styles**, plus 10 alternates and 16 wallpapers. All icons share the same visual size and keep the app's own brand colours.

![All 14 styles](preview1.png)

## 14 Styles per App

1. **Glass** (default) - the icon with rich, saturated colour.
2. **Frosted Front** - a frosted glass panel across the lower half, with the symbol crisp on top.
3. **Glass Twin** - a solid coloured shape with its frosted copy in front.
4. **Glass Badge** - a deeper shade of the icon with a small frosted glass badge over the corner.
5. **Liquid Glass** - liquid glass waves inside the icon's own outline, bending the colours beneath.
6. **Dark Frost** - smoked dark glass with a liquid edge and a soft shadow, the app's colour glowing through.
7. **Clear Circle** - two round glass layers with only a light frost.
8. **Vivid Edge** - the strongest colours, with the frost kept inside the icon's edge.
9. **Crystal Pane** - a vivid shape behind a milky glass pane (circle, tile, shield or card).
10. **White Frost** - a thick white frosted copy of the icon in front of its vivid copy.
11. **Soft Glow** - vivid colour fading into pale glass, with a coloured glow below.
12. **Tinted Pane** - a flat solid shape with an offset pane in a pale tint of the same colour.
13. **Prism Refract** - one piece of cut glass, with the cut chosen by the kind of app: ribs for video, ripples for music and chat, facets for games, honeycomb for security, blocks for work, slants for money and shopping, waves for travel, droplets for weather and wellness.
14. **Jelly 3D** - the icon inflated into glossy 3D glass with a raised symbol.

The pack covers Google, system, OnePlus, Samsung, Xiaomi, social, music, video, wallpaper, work and timesheet, shopping, travel, finance and game apps.

Files are named after the app (`gmail`, `gmail_v2` to `gmail_v14`), so they are easy to find in a launcher's icon picker.

![Apps in the pack](preview2.png)

![Style sampler](preview3.png)

![Wallpapers](preview4.png)

![Widgets](preview5.png)

## The App

- **Icons** - search every app, switch between the 14 styles, and tap an icon to see all of them.
- **Icon picker** - launchers can open the pack to choose any style for a single app.
- **Wallpapers** - 16 frosted glass wallpapers for the home screen, lock screen or both.
- **Widgets** - frosted glass clock, weather, clock and weather, and Google search, in four looks.
- **Updates** - finds new releases of this repository, shows what changed, downloads with progress, checks the file and opens the installer.
- Follows the system light and dark mode.

## Structure

- `app/src/main/res/drawable-nodpi/` - icons (`<app>.webp`, `_v2` to `_v14`) and wallpapers (`wp_*`)
- `app/src/main/res/xml/appfilter.xml` - links apps to their default icon
- `app/src/main/res/xml/drawable.xml` - icon picker list
- `app/src/main/res/values/icon_pack.xml` - icon and wallpaper lists for the app
- `.github/workflows/build-apk.yml` - builds a debug APK on every push to `main`
- `.github/workflows/ota-release.yml` - publishes a release from a `v*` tag

## Credits

App IDs in `appfilter.xml` were checked against the public lists of [Lawnicons](https://github.com/LawnchairLauncher/lawnicons) and [Arcticons](https://github.com/Arcticons-Team/Arcticons). App names and logos belong to their owners.
- Weather data by [Open-Meteo.com](https://open-meteo.com/) (CC BY 4.0)
