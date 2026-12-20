#!/usr/bin/env python3
"""
UltraGlassmorphic Android Icon Pack Generator v3 (pure Python, zero dependencies)

Upgrades:
  - +10% larger icon scale inside the 512x512 transparent canvas
  - Brand-faithful silhouettes for Chrome, Instagram, Google, YouTube, YT Music,
    Drive, WhatsApp, exteraGram (paper plane), Reddit (Snoo), Facebook ('f'),
    LinkedIn ('in'), GitHub, Shopping Bags, Folder, Open Envelope, Bookmark,
    Calendar, Cloud, Shield, Wallet, Search, AI Sparkle, Camera, Gallery, Maps,
    Clock, Remote, Mic, Settings, Code, Gamepad.
  - Enhanced frosted-glass definition with sharper top-left specular bevel rim,
    richer backplate color bleed, and subtle inner depth tint.
  - Generates 5 distinct glassmorphic variants per app in a single fast pass:
      v1 (default): Classic Frost (reference-matched milky acrylic)
      v2:           Crystal Tint  (saturated luminous colored glass)
      v3:           Dual-Tone     (swapped gradient + dreamy ambient halo)
      v4:           Obsidian      (smoked dark frosted glass, glowing core)
      v5:           Soft Pearl    (airy pearlescent white with pastel bloom)
"""

import math
import os
import struct
import subprocess
import sys
import zlib

SIZE = 512
BLUR_SIZE = 128
SCALE_FACTOR = 1.10  # +10% larger icons
AA = 0.0042

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUTPUT_RES = os.path.join(ROOT_DIR, "app", "src", "main", "res")
DRAWABLE_DIR = os.path.join(OUTPUT_RES, "drawable-nodpi")
XML_DIR = os.path.join(OUTPUT_RES, "xml")
VALUES_DIR = os.path.join(OUTPUT_RES, "values")

os.makedirs(DRAWABLE_DIR, exist_ok=True)
os.makedirs(XML_DIR, exist_ok=True)
os.makedirs(VALUES_DIR, exist_ok=True)

# (App Name, Package, Activity, Drawable Name, Color1, Color2, Archetype)
APPS = [
    ("1DM+", "idm.internet.download.manager.plus", "acr.browser.lightning.activity.MainActivityLauncher", "ic_1dm_plus", "#2563EB", "#06B6D4", "cloud_dl"),
    ("Notes", "com.oneplus.note", "com.nearme.note.main.MainActivity", "ic_notes", "#F59E0B", "#FB923C", "bookmark_lines"),
    ("Teams", "com.microsoft.teams", "com.microsoft.skype.teams.Launcher", "ic_teams", "#6366F1", "#8B5CF6", "chat_dots"),
    ("Flipkart", "com.flipkart.android", "com.flipkart.android.GoldIconAlias", "ic_flipkart", "#2563EB", "#FACC15", "bag"),
    ("Recorder", "com.oneplus.soundrecorder", "com.soundrecorder.browsefile.BrowseFile", "ic_recorder", "#EF4444", "#FB7185", "mic"),
    ("IR Remote", "com.oplus.consumerIRApp", "com.oplus.consumerIRApp.navigation.LauncherActivity", "ic_ir_remote", "#0EA5E9", "#3B82F6", "remote"),
    ("Tata 1mg", "com.aranoah.healthkart.plus", "com.aranoah.healthkart.plus.startup.splash.SplashActivity", "ic_tata_1mg", "#F97316", "#EF4444", "shield_cross"),
    ("Uber", "com.ubercab", "com.ubercab.presidio.app.core.root.RootActivity", "ic_uber", "#6366F1", "#2563EB", "map_pin"),
    ("Ultra Player", "com.sauravultra.ultramx", "com.sauravultra.ultramx.ui.MainActivity", "ic_ultra_player", "#8B5CF6", "#EC4899", "youtube"),
    ("YouTube Morphe", "app.morphe.android.youtube", "app.morphe.android.youtube.morphe_black_1", "ic_youtube_morphe", "#EF4444", "#DC2626", "youtube"),
    ("YT Studio", "com.google.android.apps.youtube.creator", "com.google.android.apps.youtube.creator.main.MainActivity", "ic_yt_studio", "#EF4444", "#F97316", "youtube"),
    ("exteraGram", "com.exteragram.messenger", "com.exteragram.messenger.DefaultIcon", "ic_exteragram", "#0EA5E9", "#2563EB", "chat_plane"),
    ("MiXplorer", "com.mixplorer", "com.mixplorer.activities.BrowseActivity", "ic_mixplorer", "#F59E0B", "#EA580C", "folder"),
    ("Secure VPN", "com.fast.free.unblock.secure.vpn", "com.signallab.secure.activity.SplashActivity", "ic_secure_vpn", "#10B981", "#22C55E", "shield_check"),
    ("Instagram", "com.instagram.android", "com.instagram.android.activity.MainTabActivity", "ic_instagram", "#EC4899", "#F59E0B", "insta"),
    ("Alchemicon Pack", "com.kaanelloed.iconerationiconpack", "com.kaanelloed.iconerationiconpack.MainActivity", "ic_alchemicon", "#8B5CF6", "#6366F1", "bookmark_plus"),
    ("Amazon", "in.amazon.mShop.android.shopping", "com.amazon.mShop.home.HomeActivity", "ic_amazon", "#F59E0B", "#0EA5E9", "bag"),
    ("Edge", "com.microsoft.emmx", "com.microsoft.ruby.Main", "ic_edge", "#0EA5E9", "#10B981", "browser"),
    ("LinkedIn", "com.linkedin.android", "com.linkedin.android.authenticator.LaunchActivityDefault", "ic_linkedin", "#0284C7", "#1D4ED8", "linkedin"),
    ("YT Music Morphe", "app.morphe.android.apps.youtube.music", "app.morphe.android.apps.youtube.music.morphe_black_1", "ic_yt_music_morphe", "#EF4444", "#DC2626", "yt_music"),
    ("myTE", "com.accenture.global.myte", "com.accenture.global.myte.MainActivity", "ic_myte", "#8B5CF6", "#A855F7", "clock"),
    ("Unified Gallery", "com.unifiedgallery.app", "com.unifiedgallery.unified_gallery.MainActivity", "ic_unified_gallery", "#3B82F6", "#10B981", "gallery"),
    ("Outlook", "com.microsoft.office.outlook", "com.microsoft.office.outlook.MainActivity", "ic_outlook", "#0284C7", "#38BDF8", "mail"),
    ("UMANG", "in.gov.umang.negd.g2c", "in.gov.umang.negd.g2c.kotlin.ui.splash.UmangLauncherActivity", "ic_umang", "#F97316", "#10B981", "shield_check"),
    ("MicroG RE", "app.revanced.android.gms", "org.microg.gms.ui.SettingsActivityLauncher", "ic_microg_re", "#3B82F6", "#6366F1", "settings"),
    ("Naukri", "naukriApp.appModules.login", "com.naukri.splash.SplashActivity", "ic_naukri", "#2563EB", "#38BDF8", "search"),
    ("Icon Mixer", "com.iconforge.app", "com.iconforge.app.MainActivity", "ic_icon_mixer", "#EC4899", "#8B5CF6", "bookmark_plus"),
    ("My LIC", "com.lic.customer.superapp", "com.lic.customer.superapp.MainActivity", "ic_my_lic", "#2563EB", "#FACC15", "shield_check"),
    ("Seal", "com.junkfood.seal", "com.junkfood.seal.MainActivity", "ic_seal", "#06B6D4", "#3B82F6", "cloud_dl"),
    ("Camera", "com.meitu.meiyancamera", "com.android.camera.CameraLauncher", "ic_camera", "#F43F5E", "#FB7185", "camera"),
    ("OP Remote", "com.opremote.tv", "com.opremote.tv.MainActivity", "ic_op_remote", "#EF4444", "#F97316", "remote"),
    ("GitHub", "com.github.android", "com.github.android.main.MainActivity", "ic_github", "#7C3AED", "#4F46E5", "github"),
    ("Antigravity", "com.agy", "com.agy.ui.launcher.LauncherDarkActivity", "ic_antigravity", "#6366F1", "#06B6D4", "ai"),
    ("Google Opinion Rewards", "com.google.android.apps.paidtasks", "com.google.android.apps.paidtasks.activity.LaunchActivity", "ic_opinion_rewards", "#3B82F6", "#10B981", "wallet"),
    ("Company Portal", "com.microsoft.windowsintune.companyportal", "com.microsoft.windowsintune.companyportal.views.SplashActivity", "ic_company_portal", "#0284C7", "#6366F1", "shield_check"),
    ("iMobile", "com.csam.icici.bank.imobile", "com.icici.v3.activation.presentation.welcome.activity.WelcomeActivity", "ic_imobile", "#F97316", "#DC2626", "wallet"),
    ("OSee", "com.coloros.ocrscanner", "com.oplus.scanner.ui.main.CameraActivity", "ic_osee", "#0EA5E9", "#6366F1", "search"),
    ("ChatGPT", "com.openai.chatgpt", "com.openai.chatgpt.MainActivity", "ic_chatgpt", "#10B981", "#06B6D4", "ai"),
    ("Drive", "com.google.android.apps.docs", "com.google.android.apps.docs.app.NewMainProxyActivity", "ic_drive", "#3B82F6", "#22C55E", "folder"),
    ("Mobilism", "demigos.com.mobilism", "demigos.com.mobilism.UI.SplashActivity", "ic_mobilism", "#2563EB", "#4F46E5", "cloud_dl"),
    ("Layers", "com.sreerag.layers", "com.sreerag.layers.MainActivity", "ic_layers", "#8B5CF6", "#EC4899", "bookmark_plus"),
    ("Package Names", "com.csdroid.pkg", "com.csdroid.pkg.MainActivity", "ic_package_names", "#10B981", "#3B82F6", "code"),
    ("Reddit", "com.reddit.frontpage", "launcher.default", "ic_reddit", "#F97316", "#EF4444", "reddit"),
    ("Authenticator", "com.azure.authenticator", "com.azure.authenticator.ui.LaunchActivity", "ic_authenticator", "#0284C7", "#2563EB", "shield_check"),
    ("JioMart", "com.jpl.jiomart", "com.jpl.jiomart.MainActivityDefault", "ic_jiomart", "#EF4444", "#2563EB", "bag"),
    ("Zoom", "us.zoom.videomeetings", "com.zipow.videobox.LauncherActivity", "ic_zoom", "#2563EB", "#38BDF8", "youtube"),
    ("MediBuddy", "in.medibuddy", "in.medibuddy.ui.splash.SplashActivity", "ic_medibuddy", "#0EA5E9", "#10B981", "shield_cross"),
    ("Tips", "com.oplus.tips", "com.oplus.tips.activity.MainActivity", "ic_tips", "#F59E0B", "#FBBF24", "bookmark_plus"),
    ("Display & Font Tuner", "com.sauravultra.displaytuner", "com.sauravultra.displaytuner.MainActivity", "ic_display_tuner", "#6366F1", "#EC4899", "settings"),
    ("MovieBox", "com.community.oneroom", "com.transsion.subroom.activity.SplashActivity", "ic_moviebox", "#EF4444", "#8B5CF6", "youtube"),
    ("SmartQ", "com.thesmartq.smartq", "com.thesmartq.compass.DefaultMainActivityAlias", "ic_smartq", "#F97316", "#F59E0B", "bag"),
    ("BHIM", "in.org.npci.upiapp", "in.org.npci.upiapp.HomeActivity", "ic_bhim", "#F97316", "#10B981", "wallet"),
    ("Mi Fitness", "com.xiaomi.wearable", "com.xiaomi.fitness.login.SplashActivity", "ic_mi_fitness", "#F97316", "#FB7185", "clock"),
    ("Firefox", "org.mozilla.firefox", "org.mozilla.firefox.App", "ic_firefox", "#F97316", "#EC4899", "browser"),
    ("BitChord", "com.music.bitchord", "com.music.bitchord.LauncherDefault", "ic_bitchord", "#8B5CF6", "#3B82F6", "music_disc"),
    ("KineMaster", "com.nexstreaming.app.kinemasterfree", "com.kinemaster.app.screen.splash.SplashActivity", "ic_kinemaster", "#EF4444", "#F97316", "youtube"),
    ("Clashtasia", "com.phuongpn.mapsofcoc2017", "com.phuongpn.mapsofcoc2017.MainActivity", "ic_clashtasia", "#F59E0B", "#EF4444", "game"),
    ("MyJio", "com.jio.myjio", "com.jio.myjio.dashboard.activities.SplashActivity", "ic_myjio", "#2563EB", "#EF4444", "contacts"),
    ("OS Updater", "com.arjanvlek.oxygenupdater", "com.oxygenupdater.activities.MainActivity", "ic_os_updater", "#EF4444", "#F43F5E", "cloud_dl"),
    ("Workday", "com.workday.workdroidapp", "com.workday.workdroidapp.server.login.LauncherActivity", "ic_workday", "#F97316", "#EF4444", "calendar"),
    ("Morphe", "app.morphe.manager", "app.morphe.manager.MainActivity_Default", "ic_morphe", "#8B5CF6", "#6366F1", "bookmark_plus"),
    ("Chalo", "app.zophop", "app.chalo.android.MainActivity", "ic_chalo", "#F97316", "#FACC15", "map_pin"),
    ("Adobe Acrobat", "com.adobe.reader", "com.adobe.reader.AdobeReader", "ic_adobe_acrobat", "#EF4444", "#F43F5E", "mail"),
    ("WhatsApp", "com.whatsapp", "com.whatsapp.Main", "ic_whatsapp", "#22C55E", "#10B981", "chat_wa"),
    ("Clash of Clans", "com.supercell.clashofclans", "com.supercell.titan.GameApp", "ic_clash_of_clans", "#F59E0B", "#DC2626", "game"),
    ("Documents", "andes.oplus.documentsreader", "andes.oplus.documentsreader.launcher.activity.MainActivity", "ic_documents", "#3B82F6", "#6366F1", "folder"),
    ("Flow", "com.google.android.apps.labs.whisk", "com.google.android.apps.labs.whisk.MainActivity", "ic_flow", "#8B5CF6", "#EC4899", "ai"),
    ("Facebook", "com.facebook.katana", "com.facebook.katana.LoginActivity", "ic_facebook", "#2563EB", "#3B82F6", "chat_fb"),
    ("Franco Kernel Manager", "com.franco.kernel", "com.franco.kernel.activities.MainActivity", "ic_fkm", "#10B981", "#059669", "settings"),
    ("Swiggy", "in.swiggy.android", "in.swiggy.android.HomeIcon", "ic_swiggy", "#F97316", "#EA580C", "bag"),
    ("WPS Office", "cn.wps.moffice_eng", "cn.wps.moffice.documentmanager.PreStartActivity", "ic_wps_office", "#EF4444", "#F97316", "mail"),
    ("Kite", "com.zerodha.kite3", "com.zerodha.kite3.MainActivity", "ic_kite", "#F97316", "#EF4444", "wallet"),
    ("Picsart", "com.picsart.studio", "com.socialin.android.photo.picsinphoto.MainPagerActivity", "ic_picsart", "#EC4899", "#8B5CF6", "gallery"),
    ("Truecaller", "com.truecaller", "com.truecaller.ui.TruecallerInit", "ic_truecaller", "#0EA5E9", "#2563EB", "contacts"),
    ("PhoneWalls", "com.phonewalls.stockwallpapers", "com.phonewalls.stockwallpapers.SplashActivity", "ic_phonewalls", "#8B5CF6", "#06B6D4", "gallery"),
    ("ColorNote", "com.socialnmobile.dictapps.notepad.color.note", "com.socialnmobile.colornote.activity.Main", "ic_colornote", "#F59E0B", "#FACC15", "bookmark_lines"),
    ("NoBroker", "com.nobroker.app", "com.nobroker.app.activities.DefaultLauncher", "ic_nobroker", "#EF4444", "#F43F5E", "map_pin"),
    ("B612", "com.linecorp.b612.android", "com.linecorp.b612.android.activity.ActivityCamera", "ic_b612", "#EC4899", "#38BDF8", "camera"),
    ("Claude", "com.anthropic.claude", "com.anthropic.claude.mainactivity.MainActivity", "ic_claude", "#EA580C", "#F59E0B", "ai"),
    ("Meesho", "com.meesho.supply", "com.meesho.supply.default", "ic_meesho", "#EC4899", "#F43F5E", "bag"),
    ("MX Player Pro", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer.pro.ActivityMediaList", "ic_mx_player_pro", "#2563EB", "#06B6D4", "youtube"),
    ("Contacts", "com.android.contacts", "com.android.contacts.PeopleActivityAlias", "ic_contacts", "#4F46E5", "#6366F1", "contacts"),
    ("Clone Phone", "com.oneplus.backuprestore", "com.oplus.phoneclone.PhoneCloneMainActivity", "ic_clone_phone", "#10B981", "#06B6D4", "contacts"),
    ("Theme Store", "com.oplus.themestore", "com.nearme.themespace.activities.ThemeActivity", "ic_theme_store", "#EC4899", "#F59E0B", "bookmark_plus"),
    ("Clock", "com.oneplus.deskclock", "com.oplus.alarmclock.AlarmClock", "ic_clock", "#3B82F6", "#0EA5E9", "clock"),
    ("Gemini", "com.google.android.apps.bard", "com.google.android.apps.bard.shellapp.BardEntryPointActivity", "ic_gemini", "#3B82F6", "#A855F7", "ai"),
    ("GPay", "com.google.android.apps.nbu.paisa.user", "com.google.nbu.paisa.flutter.gpay.app.LauncherActivity", "ic_gpay", "#3B82F6", "#22C55E", "wallet"),
    ("Maps", "com.google.android.apps.maps", "com.google.android.maps.MapsActivity", "ic_maps", "#22C55E", "#3B82F6", "map_pin"),
    ("Messages", "com.google.android.apps.messaging", "com.google.android.apps.messaging.ui.ConversationListActivity", "ic_messages", "#A855F7", "#EC4899", "chat_dots"),
    ("Google", "com.google.android.googlequicksearchbox", "com.google.android.googlequicksearchbox.SearchActivity", "ic_google", "#2563EB", "#38BDF8", "google_g"),
    ("Lens", "com.google.ar.lens", "com.google.vr.apps.ornament.app.lens.LensLauncherActivity", "ic_lens", "#3B82F6", "#F59E0B", "camera"),
    ("Settings", "com.android.settings", "com.android.settings.Settings", "ic_settings", "#0EA5E9", "#6366F1", "settings"),
    ("Chrome", "com.android.chrome", "com.google.android.apps.chrome.Main", "ic_chrome", "#EF4444", "#22C55E", "chrome"),
    ("Google Contacts", "com.google.android.contacts", "com.android.contacts.activities.PeopleActivity", "ic_google_contacts", "#3B82F6", "#6366F1", "contacts"),
    ("Files", "com.google.android.documentsui", "com.android.documentsui.files.FilesActivity", "ic_files", "#3B82F6", "#06B6D4", "folder"),
    ("Phone", "com.google.android.dialer", "com.google.android.dialer.extensions.GoogleDialtactsActivity", "ic_phone", "#10B981", "#22C55E", "chat_wa"),
    ("Browser", "com.heytap.browser", "com.android.browser.BrowserActivity", "ic_browser", "#0EA5E9", "#2563EB", "browser"),
    ("Weather", "com.coloros.weather2", "com.coloros.weather.main.view.WeatherMainActivity", "ic_weather", "#F59E0B", "#FACC15", "cloud_up"),
    ("Calculator", "com.oneplus.calculator", "com.android.calculator2.Calculator", "ic_calculator", "#6366F1", "#3B82F6", "settings"),
    ("Gmail", "com.google.android.gm", "com.google.android.gm.ConversationListActivityGmail", "ic_gmail", "#EF4444", "#F43F5E", "mail"),
    ("Photos", "com.google.android.apps.photos", "com.google.android.apps.photos.home.HomeActivity", "ic_photos", "#F59E0B", "#3B82F6", "gallery"),
    ("Calendar", "com.google.android.calendar", "com.android.calendar.AllInOneActivity", "ic_calendar", "#2563EB", "#38BDF8", "calendar"),
    ("Telegram", "org.telegram.messenger", "org.telegram.ui.LaunchActivity", "ic_telegram", "#0EA5E9", "#2563EB", "chat_plane"),
    ("Spotify", "com.spotify.music", "com.spotify.music.MainActivity", "ic_spotify", "#10B981", "#22C55E", "music_disc"),
    ("Play Store", "com.android.vending", "com.android.vending.AssetBrowserActivity", "ic_play_store", "#2563EB", "#10B981", "bag"),
]

# 4 frameless multi-layer glassmorphic variants: (suffix, label)
VARIANTS = [
    ("", "Classic Frost"),
    ("_v2", "Orb Layer"),
    ("_v3", "Neon Halo"),
    ("_v5", "Dual Offset"),
]


# ---------------------------------------------------------------------------
# Color & Math helpers
# ---------------------------------------------------------------------------
def hex_to_rgb(h):
    h = h.lstrip("#")
    return (float(int(h[0:2], 16)), float(int(h[2:4], 16)), float(int(h[4:6], 16)))


def clamp01(v):
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def smoothstep(e0, e1, x):
    t = (x - e0) / (e1 - e0)
    if t <= 0.0:
        return 0.0
    if t >= 1.0:
        return 1.0
    return t * t * (3.0 - 2.0 * t)


def lerp(a, b, t):
    return a + (b - a) * t


def smin(a, b, k):
    h = max(k - abs(a - b), 0.0) / k
    return min(a, b) - h * h * k * 0.25


def grad_rgb(c1, c2, t):
    t = clamp01(t)
    return (c1[0] + (c2[0] - c1[0]) * t, c1[1] + (c2[1] - c1[1]) * t, c1[2] + (c2[2] - c1[2]) * t)


# ---------------------------------------------------------------------------
# Signed Distance Functions
# ---------------------------------------------------------------------------
def sd_circle(x, y, cx, cy, r):
    return math.hypot(x - cx, y - cy) - r


def sd_rbox(x, y, cx, cy, hw, hh, r):
    dx = abs(x - cx) - hw + r
    dy = abs(y - cy) - hh + r
    mx = dx if dx > 0.0 else 0.0
    my = dy if dy > 0.0 else 0.0
    m = dx if dx > dy else dy
    return math.hypot(mx, my) + (m if m < 0.0 else 0.0) - r


def sd_seg(px, py, ax, ay, bx, by):
    pax, pay = px - ax, py - ay
    bax, bay = bx - ax, by - ay
    denom = bax * bax + bay * bay
    if denom < 1e-9:
        return math.hypot(pax, pay)
    h = (pax * bax + pay * bay) / denom
    h = 0.0 if h < 0.0 else (1.0 if h > 1.0 else h)
    return math.hypot(pax - bax * h, pay - bay * h)


def sd_tri_eq(px, py, ax, ay, bx, by, cx, cy):
    d1 = sd_seg(px, py, ax, ay, bx, by)
    d2 = sd_seg(px, py, bx, by, cx, cy)
    d3 = sd_seg(px, py, cx, cy, ax, ay)
    d = min(d1, d2, d3)
    s1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
    s2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
    s3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
    has_neg = (s1 < 0) or (s2 < 0) or (s3 < 0)
    has_pos = (s1 > 0) or (s2 > 0) or (s3 > 0)
    return -d if not (has_neg and has_pos) else d


def sd_cloud(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    c1 = sd_circle(lx, ly, -0.34, 0.14, 0.34)
    c2 = sd_circle(lx, ly, 0.34, 0.17, 0.31)
    c3 = sd_circle(lx, ly, -0.02, -0.14, 0.38)
    base = sd_rbox(lx, ly, 0.0, 0.24, 0.44, 0.22, 0.14)
    return smin(smin(c1, c2, 0.08), smin(c3, base, 0.10), 0.08) * s


def sd_folder_back(x, y):
    body = sd_rbox(x, y, 0.50, 0.52, 0.35, 0.26, 0.085)
    tab = sd_rbox(x, y, 0.31, 0.25, 0.15, 0.09, 0.055)
    return smin(body, tab, 0.045)


def sd_folder_front(x, y):
    return sd_rbox(x, y, 0.50, 0.60, 0.37, 0.24, 0.085)


def sd_chat_bubble(x, y, cx, cy, hw, hh, r, tail_right=False):
    body = sd_rbox(x, y, cx, cy, hw, hh, r)
    if tail_right:
        tail = sd_tri_eq(x, y, cx + hw * 0.40, cy + hh * 0.65,
                         cx + hw * 0.78, cy + hh * 0.50,
                         cx + hw * 0.68, cy + hh * 1.24) - 0.016
    else:
        tail = sd_tri_eq(x, y, cx - hw * 0.40, cy + hh * 0.65,
                         cx - hw * 0.78, cy + hh * 0.50,
                         cx - hw * 0.68, cy + hh * 1.24) - 0.016
    return smin(body, tail, 0.025)


def sd_shield(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    if ly < 0.0:
        d = sd_rbox(lx, ly, 0.0, 0.05, 0.66, 0.66, 0.20)
    else:
        width = 0.66 * (1.0 - smoothstep(0.0, 0.92, ly) * 0.88)
        d = max(abs(lx) - width, ly - 0.76)
        if ly > 0.62:
            d = smin(d, sd_circle(lx, ly, 0.0, 0.60, 0.16), 0.05)
    top_arch = -ly - 0.64 + (lx * lx) * 0.18
    return max(d, top_arch) * s


def sd_bookmark_notch(x, y, cx, cy, hw, hh, r):
    body = sd_rbox(x, y, cx, cy, hw, hh, r)
    notch = sd_tri_eq(x, y, cx - hw * 0.72, cy + hh + 0.06,
                      cx + hw * 0.72, cy + hh + 0.06,
                      cx, cy + hh * 0.56) - 0.025
    return max(body, -notch)


def sd_teardrop_pin(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    circ = sd_circle(lx, ly, 0.0, -0.18, 0.52)
    tip = sd_tri_eq(lx, ly, -0.44, 0.06, 0.44, 0.06, 0.0, 0.84) - 0.06
    return smin(circ, tip, 0.08) * s


def sd_arc(x, y, cx, cy, radius, thickness, a_min, a_max):
    ang = math.atan2(y - cy, x - cx)
    a_c = a_min if ang < a_min else (a_max if ang > a_max else ang)
    px = cx + math.cos(a_c) * radius
    py = cy + math.sin(a_c) * radius
    return math.hypot(x - px, y - py) - thickness


# ---------------------------------------------------------------------------
# Fast Separable Gaussian Blur
# ---------------------------------------------------------------------------
def _box_blur_h(src, dst, w, h, r):
    inv = 1.0 / (2 * r + 1)
    for y in range(h):
        row = y * w * 4
        sr = src[row] * (r + 1)
        sg = src[row + 1] * (r + 1)
        sb = src[row + 2] * (r + 1)
        sa = src[row + 3] * (r + 1)
        for i in range(1, r + 1):
            idx = row + (i if i < w else w - 1) * 4
            sr += src[idx]; sg += src[idx + 1]; sb += src[idx + 2]; sa += src[idx + 3]
        for x in range(w):
            o = row + x * 4
            dst[o] = sr * inv; dst[o + 1] = sg * inv; dst[o + 2] = sb * inv; dst[o + 3] = sa * inv
            lx = x - r; rx = x + r + 1
            li = row + (lx if lx > 0 else 0) * 4
            ri = row + (rx if rx < w else w - 1) * 4
            sr += src[ri] - src[li]; sg += src[ri + 1] - src[li + 1]
            sb += src[ri + 2] - src[li + 2]; sa += src[ri + 3] - src[li + 3]


def _box_blur_v(src, dst, w, h, r):
    inv = 1.0 / (2 * r + 1)
    stride = w * 4
    for x in range(w):
        col = x * 4
        sr = src[col] * (r + 1)
        sg = src[col + 1] * (r + 1)
        sb = src[col + 2] * (r + 1)
        sa = src[col + 3] * (r + 1)
        for i in range(1, r + 1):
            idx = (i if i < h else h - 1) * stride + col
            sr += src[idx]; sg += src[idx + 1]; sb += src[idx + 2]; sa += src[idx + 3]
        for y in range(h):
            o = y * stride + col
            dst[o] = sr * inv; dst[o + 1] = sg * inv; dst[o + 2] = sb * inv; dst[o + 3] = sa * inv
            ly = y - r; ry = y + r + 1
            li = (ly if ly > 0 else 0) * stride + col
            ri = (ry if ry < h else h - 1) * stride + col
            sr += src[ri] - src[li]; sg += src[ri + 1] - src[li + 1]
            sb += src[ri + 2] - src[li + 2]; sa += src[ri + 3] - src[li + 3]


def gaussian_blur_rgba(buf, w, h, r, passes=2):
    n = w * h * 4
    pre = [0.0] * n
    for i in range(0, n, 4):
        a = buf[i + 3]
        pre[i] = buf[i] * a; pre[i + 1] = buf[i + 1] * a; pre[i + 2] = buf[i + 2] * a; pre[i + 3] = a
    tmp = [0.0] * n
    for _ in range(passes):
        _box_blur_h(pre, tmp, w, h, r)
        _box_blur_v(tmp, pre, w, h, r)
    for i in range(0, n, 4):
        a = pre[i + 3]
        if a > 1e-4:
            inv_a = 1.0 / a
            pre[i] *= inv_a; pre[i + 1] *= inv_a; pre[i + 2] *= inv_a
        else:
            pre[i] = pre[i + 1] = pre[i + 2] = 0.0
    return pre


def sample_bilinear(buf, w, h, x, y):
    fx = x * (w - 1); fy = y * (h - 1)
    x0 = 0 if fx < 0 else (w - 2 if fx >= w - 1 else int(fx))
    y0 = 0 if fy < 0 else (h - 2 if fy >= h - 1 else int(fy))
    tx = fx - x0; ty = fy - y0
    i00 = (y0 * w + x0) * 4
    i10 = i00 + 4; i01 = i00 + w * 4; i11 = i01 + 4
    itx = 1.0 - tx; ity = 1.0 - ty
    w00 = itx * ity; w10 = tx * ity; w01 = itx * ty; w11 = tx * ty
    return (
        buf[i00] * w00 + buf[i10] * w10 + buf[i01] * w01 + buf[i11] * w11,
        buf[i00 + 1] * w00 + buf[i10 + 1] * w10 + buf[i01 + 1] * w01 + buf[i11 + 1] * w11,
        buf[i00 + 2] * w00 + buf[i10 + 2] * w10 + buf[i01 + 2] * w01 + buf[i11 + 2] * w11,
        buf[i00 + 3] * w00 + buf[i10 + 3] * w10 + buf[i01 + 3] * w01 + buf[i11 + 3] * w11,
    )


def blend_over(dr, dg, db, da, sr, sg, sb, sa):
    if sa <= 0.0005:
        return dr, dg, db, da
    inv_sa = 1.0 - sa
    oa = sa + da * inv_sa
    if oa < 1e-5:
        return 0.0, 0.0, 0.0, 0.0
    inv_oa = 1.0 / oa
    return (
        (sr * sa + dr * da * inv_sa) * inv_oa,
        (sg * sa + dg * da * inv_sa) * inv_oa,
        (sb * sa + db * da * inv_sa) * inv_oa,
        oa,
    )


# ---------------------------------------------------------------------------
# Brand-Faithful Archetype Evaluators
# ---------------------------------------------------------------------------
def eval_back_layer(arch, x, y, c1, c2):
    r, g, b = grad_rgb(c1, c2, (x + y) * 0.5)
    if arch == "chrome":
        # Authentic 3-color Chrome outer ring behind frosted blue center lens
        d = sd_circle(x, y, 0.50, 0.50, 0.34)
        a = 1.0 - smoothstep(-AA, AA, d)
        ang = math.atan2(y - 0.50, x - 0.50)
        if ang < -0.52 and ang > -2.62:
            return 239.0, 68.0, 68.0, a   # Chrome Red
        elif ang >= -0.52 and ang < 1.57:
            return 250.0, 204.0, 21.0, a  # Chrome Yellow
        else:
            return 34.0, 197.0, 94.0, a   # Chrome Green
    elif arch == "google_g":
        # Multi-color Google arc
        d = abs(sd_circle(x, y, 0.52, 0.48, 0.25)) - 0.075
        if x > 0.58 and -0.10 < (y - 0.48) < 0.02:
            d = 1.0
        a = 1.0 - smoothstep(-AA, AA, d)
        ang = math.atan2(y - 0.48, x - 0.52)
        if ang < -0.6:
            return 239.0, 68.0, 68.0, a
        elif ang < 0.7:
            return 59.0, 130.0, 246.0, a
        elif ang < 2.2:
            return 34.0, 197.0, 94.0, a
        else:
            return 250.0, 204.0, 21.0, a
    elif arch == "drive":
        # Classic Drive 3-ribbon triangle
        d = sd_tri_eq(x, y, 0.50, 0.18, 0.18, 0.74, 0.82, 0.74) - 0.045
        a = 1.0 - smoothstep(-AA, AA, d)
        if y > 0.58:
            return 59.0, 130.0, 246.0, a  # Blue bottom
        elif x < 0.50:
            return 34.0, 197.0, 94.0, a   # Green left
        else:
            return 250.0, 204.0, 21.0, a  # Yellow right
    elif arch == "youtube":
        # Iconic rounded-rectangle YouTube red pill behind frosted play triangle
        d = sd_rbox(x, y, 0.53, 0.46, 0.34, 0.23, 0.095)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "yt_music":
        # Red circular music disc
        d = sd_circle(x, y, 0.53, 0.46, 0.30)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "insta":
        # Iconic Instagram sunset gradient rounded square
        d = sd_rbox(x, y, 0.54, 0.45, 0.30, 0.30, 0.10)
        a = 1.0 - smoothstep(-AA, AA, d)
        ir, ig, ib = grad_rgb((245.0, 158.0, 11.0), (168.0, 85.0, 247.0), smoothstep(0.15, 0.85, (x + (1.0 - y)) * 0.5))
        return ir, ig, ib, a
    elif arch == "reddit":
        # Snoo head + ears + antenna backplate
        head = sd_rbox(x, y, 0.56, 0.49, 0.28, 0.21, 0.18)
        e1 = sd_circle(x, y, 0.30, 0.42, 0.068)
        e2 = sd_circle(x, y, 0.82, 0.42, 0.068)
        ant = sd_seg(x, y, 0.56, 0.28, 0.64, 0.16) - 0.022
        ball = sd_circle(x, y, 0.68, 0.16, 0.042)
        d = min(head, e1, e2, ant, ball)
        return 255.0, 69.0, 0.0, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "github":
        # Smooth slate-indigo rounded card behind git/octo nodes
        d = sd_circle(x, y, 0.56, 0.45, 0.30)
        return r, g, b, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "linkedin":
        d = sd_rbox(x, y, 0.57, 0.44, 0.28, 0.28, 0.085)
        return r, g, b, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "folder":
        d = sd_folder_back(x, y)
        br, bg, bb = grad_rgb(c2, c1, smoothstep(0.18, 0.56, y))
        return br, bg, bb, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "mail":
        d = sd_rbox(x, y, 0.50, 0.39, 0.25, 0.24, 0.07)
        br, bg, bb = grad_rgb(c1, c2, smoothstep(0.18, 0.60, y))
        return br, bg, bb, 1.0 - smoothstep(-AA, AA, d)
    elif arch in ("chat_dots", "chat_wa", "chat_plane", "chat_fb"):
        d = sd_chat_bubble(x, y, 0.40, 0.41, 0.24, 0.19, 0.095, tail_right=False)
        return r, g, b, 1.0 - smoothstep(-AA, AA, d)
    elif arch in ("bookmark_plus", "bookmark_lines"):
        d = sd_rbox(x, y, 0.60, 0.40, 0.23, 0.23, 0.075)
        return r, g, b, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "calendar":
        d = sd_rbox(x, y, 0.50, 0.49, 0.29, 0.30, 0.095)
        br, bg, bb = grad_rgb(c1, c2, smoothstep(0.20, 0.55, x))
        return br, bg, bb, 1.0 - smoothstep(-AA, AA, d)
    elif arch in ("cloud_dl", "cloud_up"):
        d = sd_circle(x, y, 0.62, 0.37, 0.20)
        br, bg, bb = grad_rgb(c2, c1, smoothstep(0.20, 0.54, y))
        return br, bg, bb, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "play":
        d = sd_tri_eq(x, y, 0.36, 0.20, 0.36, 0.72, 0.84, 0.46) - 0.065
        return r, g, b, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "music_disc":
        d = sd_circle(x, y, 0.60, 0.42, 0.26)
        return r, g, b, 1.0 - smoothstep(-AA, AA, d)
    elif arch == "camera":
        body = sd_rbox(x, y, 0.50, 0.46, 0.33, 0.24, 0.10)
        bump = sd_rbox(x, y, 0.40, 0.22, 0.10, 0.06, 0.03)
        return r, g, b, 1.0 - smoothstep(-AA, AA, smin(body, bump, 0.03))
    elif arch == "gallery":
        card = sd_rbox(x, y, 0.50, 0.45, 0.33, 0.26, 0.085)
        a = 1.0 - smoothstep(-AA, AA, card)
        br, bg, bb = grad_rgb(c1, c2, smoothstep(0.20, 0.70, x))
        sa = 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.35, 0.36, 0.075))
        if sa > 0.001:
            br, bg, bb, _ = blend_over(br, bg, bb, 1.0, 255.0, 212.0, 62.0, sa)
        return br, bg, bb, a
    elif arch in ("shield_check", "shield_cross"):
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_shield(x, y, 0.57, 0.44, 0.36))
    elif arch == "wallet":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.58, 0.40, 0.30, 0.20, 0.07))
    elif arch == "bag":
        body = sd_rbox(x, y, 0.55, 0.52, 0.27, 0.25, 0.075)
        handle = abs(sd_circle(x, y, 0.55, 0.28, 0.13)) - 0.026
        if y > 0.30:
            handle = 1.0
        return r, g, b, 1.0 - smoothstep(-AA, AA, min(body, handle))
    elif arch == "browser":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.58, 0.42, 0.28))
    elif arch == "search":
        ring = abs(sd_circle(x, y, 0.58, 0.39, 0.175)) - 0.044
        handle = sd_seg(x, y, 0.70, 0.51, 0.84, 0.65) - 0.044
        return r, g, b, 1.0 - smoothstep(-AA, AA, min(ring, handle))
    elif arch == "ai":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.57, 0.44, 0.27))
    elif arch == "map_pin":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.55, 0.52, 0.30, 0.25, 0.08))
    elif arch == "remote":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.58, 0.46, 0.19, 0.33, 0.12))
    elif arch == "contacts":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.58, 0.48, 0.27, 0.24, 0.075))
    elif arch == "clock":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.58, 0.43, 0.27))
    elif arch == "mic":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.58, 0.38, 0.14, 0.22, 0.13))
    elif arch in ("settings", "code"):
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.58, 0.43, 0.26, 0.26, 0.09))
    elif arch == "game":
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.57, 0.44, 0.31, 0.21, 0.14))
    else:
        return r, g, b, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.57, 0.44, 0.27, 0.27, 0.10))


def eval_back_accent(arch, x, y):
    if arch == "mail":
        a = 0.0
        for i, ly in enumerate((0.26, 0.325, 0.39, 0.455)):
            hw = 0.135 if i < 3 else 0.085
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.365 + hw, ly, hw, 0.015, 0.014)))
        return 255.0, 255.0, 255.0, a * 0.94
    elif arch == "contacts":
        a = 0.0
        for i, ly in enumerate((0.40, 0.47, 0.54)):
            hw = 0.095 if i < 2 else 0.06
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.59 + hw, ly, hw, 0.014, 0.013)))
        return 255.0, 255.0, 255.0, a * 0.92
    elif arch == "calendar":
        r1 = sd_rbox(x, y, 0.36, 0.20, 0.032, 0.075, 0.03)
        r2 = sd_rbox(x, y, 0.64, 0.20, 0.032, 0.075, 0.03)
        return 248.0, 250.0, 255.0, (1.0 - smoothstep(-AA, AA, min(r1, r2))) * 0.96
    return 0.0, 0.0, 0.0, 0.0


def eval_front_sd(arch, x, y):
    if arch == "chrome":
        return sd_circle(x, y, 0.50, 0.50, 0.165)
    elif arch == "google_g":
        return sd_circle(x, y, 0.44, 0.56, 0.24)
    elif arch == "drive":
        return sd_tri_eq(x, y, 0.46, 0.30, 0.20, 0.78, 0.74, 0.78) - 0.045
    elif arch == "youtube":
        return sd_rbox(x, y, 0.46, 0.54, 0.31, 0.22, 0.095)
    elif arch == "yt_music":
        return sd_circle(x, y, 0.46, 0.55, 0.26)
    elif arch == "insta":
        return sd_rbox(x, y, 0.45, 0.55, 0.27, 0.27, 0.095)
    elif arch == "reddit":
        return sd_rbox(x, y, 0.45, 0.56, 0.27, 0.20, 0.16)
    elif arch == "github":
        return sd_circle(x, y, 0.44, 0.56, 0.28)
    elif arch == "linkedin":
        return sd_rbox(x, y, 0.43, 0.56, 0.27, 0.27, 0.085)
    elif arch == "folder":
        return sd_folder_front(x, y)
    elif arch == "mail":
        box = sd_rbox(x, y, 0.50, 0.62, 0.36, 0.21, 0.075)
        dip_y = 0.46 + max(0.0, (0.28 - abs(x - 0.50)) * 0.42)
        return max(box, dip_y - y) if y < dip_y else box
    elif arch in ("chat_dots", "chat_wa", "chat_plane", "chat_fb"):
        return sd_chat_bubble(x, y, 0.56, 0.57, 0.27, 0.21, 0.10, tail_right=True)
    elif arch in ("bookmark_plus", "bookmark_lines"):
        return sd_bookmark_notch(x, y, 0.41, 0.55, 0.23, 0.27, 0.075)
    elif arch == "calendar":
        return sd_rbox(x, y, 0.50, 0.60, 0.29, 0.23, 0.085)
    elif arch in ("cloud_dl", "cloud_up"):
        return sd_cloud(x, y, 0.44, 0.56, 0.42)
    elif arch == "play":
        return sd_tri_eq(x, y, 0.26, 0.26, 0.26, 0.80, 0.75, 0.53) - 0.068
    elif arch == "music_disc":
        return sd_circle(x, y, 0.42, 0.58, 0.27)
    elif arch == "camera":
        return sd_circle(x, y, 0.50, 0.53, 0.22)
    elif arch == "gallery":
        card = sd_rbox(x, y, 0.50, 0.53, 0.33, 0.24, 0.085)
        peak1 = (y - (0.68 - max(0.0, 0.26 - abs(x - 0.38)) * 0.85))
        peak2 = (y - (0.66 - max(0.0, 0.28 - abs(x - 0.66)) * 0.95))
        return max(card, -min(peak1, peak2))
    elif arch in ("shield_check", "shield_cross"):
        return sd_shield(x, y, 0.44, 0.56, 0.36)
    elif arch == "wallet":
        return sd_rbox(x, y, 0.42, 0.58, 0.30, 0.20, 0.075)
    elif arch == "bag":
        return sd_rbox(x, y, 0.43, 0.61, 0.27, 0.22, 0.08)
    elif arch == "browser":
        return sd_circle(x, y, 0.43, 0.57, 0.28)
    elif arch == "search":
        return sd_rbox(x, y, 0.42, 0.58, 0.27, 0.135, 0.10)
    elif arch == "ai":
        lx, ly = (x - 0.44) / 0.32, (y - 0.56) / 0.32
        return (abs(lx) ** 0.58 + abs(ly) ** 0.58 - 0.96) * 0.24
    elif arch == "map_pin":
        return sd_teardrop_pin(x, y, 0.45, 0.53, 0.34)
    elif arch == "remote":
        return sd_rbox(x, y, 0.43, 0.55, 0.19, 0.31, 0.12)
    elif arch == "contacts":
        return smin(sd_circle(x, y, 0.34, 0.40, 0.125), sd_rbox(x, y, 0.34, 0.67, 0.20, 0.145, 0.13), 0.03)
    elif arch == "clock":
        return sd_circle(x, y, 0.43, 0.57, 0.28)
    elif arch == "mic":
        return sd_rbox(x, y, 0.44, 0.55, 0.18, 0.25, 0.16)
    elif arch in ("settings", "code"):
        return sd_rbox(x, y, 0.43, 0.57, 0.26, 0.26, 0.095)
    elif arch == "game":
        return sd_rbox(x, y, 0.43, 0.58, 0.30, 0.20, 0.14)
    else:
        return sd_rbox(x, y, 0.43, 0.56, 0.27, 0.27, 0.10)


def eval_front_glyph(arch, x, y, c1, c2):
    r, g, b = 255.0, 255.0, 255.0
    a = 0.0
    if arch == "chrome":
        d = sd_circle(x, y, 0.50, 0.50, 0.10)
        return 59.0, 130.0, 246.0, (1.0 - smoothstep(-AA, AA, d)) * 0.96
    elif arch == "google_g":
        ring = sd_arc(x, y, 0.44, 0.56, 0.115, 0.026, 0.18, 5.55 - 2 * math.pi)
        # Simpler G arc
        dx, dy = x - 0.44, y - 0.56
        ang = math.atan2(dy, dx)
        if ang > -0.75 and ang < 0.05:
            d_ring = 1.0
        else:
            d_ring = abs(math.hypot(dx, dy) - 0.115) - 0.025
        bar = sd_rbox(x, y, 0.49, 0.56, 0.070, 0.024, 0.014)
        a = 1.0 - smoothstep(-AA, AA, min(d_ring, bar))
    elif arch in ("youtube", "yt_music", "play"):
        cx, cy = (0.46, 0.54) if arch in ("youtube", "yt_music") else (0.44, 0.53)
        d = sd_tri_eq(x, y, cx - 0.08, cy - 0.105, cx - 0.08, cy + 0.105, cx + 0.11, cy) - 0.022
        a = 1.0 - smoothstep(-AA, AA, d)
    elif arch == "insta":
        box = abs(sd_rbox(x, y, 0.45, 0.55, 0.15, 0.15, 0.052)) - 0.022
        lens = abs(sd_circle(x, y, 0.45, 0.55, 0.075)) - 0.022
        dot = sd_circle(x, y, 0.545, 0.455, 0.022)
        a = 1.0 - smoothstep(-AA, AA, min(box, lens, dot))
    elif arch == "reddit":
        e1 = sd_circle(x, y, 0.37, 0.54, 0.032)
        e2 = sd_circle(x, y, 0.53, 0.54, 0.032)
        smile = sd_arc(x, y, 0.45, 0.56, 0.085, 0.018, 0.55, 2.59)
        a = 1.0 - smoothstep(-AA, AA, min(e1, e2, smile))
    elif arch == "github":
        n1 = sd_circle(x, y, 0.38, 0.48, 0.038)
        n2 = sd_circle(x, y, 0.38, 0.64, 0.038)
        n3 = sd_circle(x, y, 0.52, 0.56, 0.038)
        s1 = sd_seg(x, y, 0.38, 0.48, 0.38, 0.64) - 0.016
        s2 = sd_seg(x, y, 0.38, 0.56, 0.52, 0.56) - 0.016
        a = 1.0 - smoothstep(-AA, AA, min(n1, n2, n3, s1, s2))
    elif arch == "linkedin":
        idot = sd_circle(x, y, 0.34, 0.46, 0.026)
        istem = sd_rbox(x, y, 0.34, 0.585, 0.022, 0.082, 0.012)
        nl = sd_rbox(x, y, 0.44, 0.585, 0.022, 0.082, 0.012)
        nr = sd_rbox(x, y, 0.54, 0.595, 0.022, 0.072, 0.012)
        nt = sd_rbox(x, y, 0.49, 0.52, 0.062, 0.022, 0.012)
        a = 1.0 - smoothstep(-AA, AA, min(idot, istem, nl, nr, nt))
    elif arch == "chat_dots":
        for dx in (0.45, 0.56, 0.67):
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, dx, 0.57, 0.032)))
    elif arch == "chat_wa":
        d_arc = sd_arc(x, y, 0.605, 0.525, 0.115, 0.028, 1.72, 2.98)
        a = 1.0 - smoothstep(-AA, AA, d_arc)
    elif arch == "chat_plane":
        d = sd_tri_eq(x, y, 0.44, 0.47, 0.44, 0.67, 0.69, 0.57) - 0.015
        a = 1.0 - smoothstep(-AA, AA, d)
    elif arch == "chat_fb":
        stem = sd_rbox(x, y, 0.55, 0.58, 0.022, 0.125, 0.012)
        top = sd_rbox(x, y, 0.59, 0.475, 0.052, 0.022, 0.012)
        bar = sd_rbox(x, y, 0.56, 0.56, 0.055, 0.020, 0.010)
        a = 1.0 - smoothstep(-AA, AA, min(stem, top, bar))
    elif arch == "bookmark_plus":
        h = sd_rbox(x, y, 0.41, 0.53, 0.088, 0.024, 0.020)
        v = sd_rbox(x, y, 0.41, 0.53, 0.024, 0.088, 0.020)
        a = 1.0 - smoothstep(-AA, AA, min(h, v))
    elif arch == "bookmark_lines":
        for i, ly in enumerate((0.44, 0.52, 0.60)):
            hw = 0.095 if i < 2 else 0.06
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.315 + hw, ly, hw, 0.018, 0.016)))
    elif arch == "calendar":
        bar = sd_rbox(x, y, 0.50, 0.49, 0.075, 0.018, 0.014)
        ab = 1.0 - smoothstep(-AA, AA, bar)
        top_o = abs(sd_circle(x, y, 0.50, 0.605, 0.044)) - 0.016
        bot_o = abs(sd_circle(x, y, 0.50, 0.695, 0.050)) - 0.017
        an = 1.0 - smoothstep(-AA, AA, min(top_o, bot_o))
        if ab > an:
            return c1[0], c1[1], c1[2], ab * 0.92
        return 30.0, 41.0, 59.0, an * 0.92
    elif arch == "cloud_dl":
        stem = sd_rbox(x, y, 0.46, 0.64, 0.022, 0.075, 0.016)
        head = sd_tri_eq(x, y, 0.36, 0.68, 0.56, 0.68, 0.46, 0.80) - 0.014
        return c1[0], c1[1], c1[2], (1.0 - smoothstep(-AA, AA, min(stem, head))) * 0.95
    elif arch == "cloud_up":
        stem = sd_rbox(x, y, 0.46, 0.68, 0.022, 0.070, 0.016)
        head = sd_tri_eq(x, y, 0.36, 0.64, 0.56, 0.64, 0.46, 0.52) - 0.014
        return c1[0], c1[1], c1[2], (1.0 - smoothstep(-AA, AA, min(stem, head))) * 0.95
    elif arch == "music_disc":
        n1 = sd_circle(x, y, 0.36, 0.64, 0.044)
        n2 = sd_circle(x, y, 0.48, 0.61, 0.044)
        s1 = sd_rbox(x, y, 0.394, 0.55, 0.013, 0.09, 0.008)
        s2 = sd_rbox(x, y, 0.514, 0.52, 0.013, 0.09, 0.008)
        bm = sd_rbox(x, y, 0.454, 0.445, 0.072, 0.022, 0.012)
        a = 1.0 - smoothstep(-AA, AA, min(n1, n2, s1, s2, bm))
    elif arch == "camera":
        ring = abs(sd_circle(x, y, 0.50, 0.53, 0.115)) - 0.024
        core = sd_circle(x, y, 0.50, 0.53, 0.048)
        a = 1.0 - smoothstep(-AA, AA, min(ring, core))
    elif arch == "shield_check":
        s1 = sd_seg(x, y, 0.34, 0.55, 0.42, 0.63) - 0.024
        s2 = sd_seg(x, y, 0.42, 0.63, 0.55, 0.48) - 0.024
        a = 1.0 - smoothstep(-AA, AA, min(s1, s2))
    elif arch == "shield_cross":
        h = sd_rbox(x, y, 0.44, 0.55, 0.095, 0.028, 0.020)
        v = sd_rbox(x, y, 0.44, 0.55, 0.028, 0.095, 0.020)
        a = 1.0 - smoothstep(-AA, AA, min(h, v))
    elif arch == "wallet":
        stripe = sd_rbox(x, y, 0.42, 0.52, 0.23, 0.022, 0.014)
        chip = sd_rbox(x, y, 0.27, 0.63, 0.055, 0.036, 0.016)
        a = 1.0 - smoothstep(-AA, AA, min(stripe, chip))
    elif arch == "bag":
        d1 = sd_circle(x, y, 0.36, 0.56, 0.024)
        d2 = sd_circle(x, y, 0.50, 0.56, 0.024)
        smile = sd_arc(x, y, 0.43, 0.61, 0.095, 0.019, 0.42, 2.72)
        a = 1.0 - smoothstep(-AA, AA, min(d1, d2, smile))
    elif arch == "browser":
        ring = abs(sd_circle(x, y, 0.43, 0.57, 0.155)) - 0.020
        eq = sd_rbox(x, y, 0.43, 0.57, 0.15, 0.016, 0.010)
        mer = sd_rbox(x, y, 0.43, 0.57, 0.016, 0.15, 0.010)
        a = 1.0 - smoothstep(-AA, AA, min(ring, eq, mer))
    elif arch == "search":
        for dx in (0.31, 0.42, 0.53):
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, dx, 0.58, 0.024)))
        return c1[0], c1[1], c1[2], a * 0.80
    elif arch == "clock":
        ring = abs(sd_circle(x, y, 0.43, 0.57, 0.165)) - 0.020
        h1 = sd_seg(x, y, 0.43, 0.57, 0.43, 0.47) - 0.020
        h2 = sd_seg(x, y, 0.43, 0.57, 0.51, 0.57) - 0.020
        a = 1.0 - smoothstep(-AA, AA, min(ring, h1, h2))
    elif arch == "map_pin":
        a = 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.45, 0.47, 0.072))
    elif arch == "remote":
        pwr = abs(sd_circle(x, y, 0.43, 0.37, 0.050)) - 0.016
        d1 = sd_circle(x, y, 0.43, 0.55, 0.028)
        d2 = sd_circle(x, y, 0.35, 0.62, 0.022)
        d3 = sd_circle(x, y, 0.51, 0.62, 0.022)
        d4 = sd_circle(x, y, 0.43, 0.69, 0.022)
        a = 1.0 - smoothstep(-AA, AA, min(pwr, d1, d2, d3, d4))
    elif arch == "mic":
        g1 = sd_rbox(x, y, 0.44, 0.46, 0.075, 0.016, 0.012)
        g2 = sd_rbox(x, y, 0.44, 0.54, 0.075, 0.016, 0.012)
        g3 = sd_rbox(x, y, 0.44, 0.62, 0.075, 0.016, 0.012)
        a = 1.0 - smoothstep(-AA, AA, min(g1, g2, g3))
    elif arch == "settings":
        outer = abs(sd_circle(x, y, 0.43, 0.57, 0.115)) - 0.032
        inner = sd_circle(x, y, 0.43, 0.57, 0.042)
        a = 1.0 - smoothstep(-AA, AA, min(outer, inner))
    elif arch == "code":
        l1 = sd_seg(x, y, 0.38, 0.50, 0.30, 0.57) - 0.022
        l2 = sd_seg(x, y, 0.30, 0.57, 0.38, 0.64) - 0.022
        r1 = sd_seg(x, y, 0.48, 0.50, 0.56, 0.57) - 0.022
        r2 = sd_seg(x, y, 0.56, 0.57, 0.48, 0.64) - 0.022
        a = 1.0 - smoothstep(-AA, AA, min(l1, l2, r1, r2))
    elif arch == "game":
        h = sd_rbox(x, y, 0.32, 0.58, 0.065, 0.022, 0.014)
        v = sd_rbox(x, y, 0.32, 0.58, 0.022, 0.065, 0.014)
        b1 = sd_circle(x, y, 0.51, 0.55, 0.028)
        b2 = sd_circle(x, y, 0.57, 0.61, 0.028)
        a = 1.0 - smoothstep(-AA, AA, min(h, v, b1, b2))
    return r, g, b, a * 0.94


# ---------------------------------------------------------------------------
# PNG Writer
# ---------------------------------------------------------------------------
def write_png(path, width, height, rgba_bytes):
    def chunk(tag, data):
        return struct.pack("!I", len(data)) + tag + data + struct.pack("!I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)
        raw.extend(rgba_bytes[y * stride:(y + 1) * stride])
    ihdr = struct.pack("!IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=5)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", ihdr))
        f.write(chunk(b"IDAT", idat))
        f.write(chunk(b"IEND", b""))


# ---------------------------------------------------------------------------
# Single-Pass Multi-Variant Renderer (generates all 5 variants per app!)
# ---------------------------------------------------------------------------
def _sd_squircle(x, y, cx, cy, r):
    dx = abs(x - cx) / r
    dy = abs(y - cy) / r
    return (pow(dx, 3.6) + pow(dy, 3.6) - 1.0) * (r * 0.34)


def _sd_diamond(x, y, cx, cy, hw, r):
    lx, ly = (x - cx), (y - cy)
    rx = (lx + ly) * 0.70710678
    ry = (ly - lx) * 0.70710678
    return sd_rbox(rx, ry, 0.0, 0.0, hw, hw, r)


def render_app_variants(task):
    dname, c1_hex, c2_hex, arch = task
    c1 = hex_to_rgb(c1_hex)
    c2 = hex_to_rgb(c2_hex)
    inv_scale = 1.0 / SCALE_FACTOR

    # Pre-render blurred back layer for v1 (Layered Glass) AND orb blur for v2 (Orb Glass)
    bw = bh = BLUR_SIZE
    back_lo = [0.0] * (bw * bh * 4)
    orb_lo = [0.0] * (bw * bh * 4)
    for py in range(bh):
        y = ((py + 0.5) / bh - 0.5) * inv_scale + 0.5
        for px in range(bw):
            x = ((px + 0.5) / bw - 0.5) * inv_scale + 0.5
            r, g, b, a = eval_back_layer(arch, x, y, c1, c2)
            ar, ag, ab, aa = eval_back_accent(arch, x, y)
            if aa > 0.001:
                r, g, b, a = blend_over(r, g, b, a, ar, ag, ab, aa)
            i = (py * bw + px) * 4
            back_lo[i] = r; back_lo[i + 1] = g; back_lo[i + 2] = b; back_lo[i + 3] = a

            # Vibrant circular orb offset top-right for Orb Glass (v2)
            od = sd_circle(x, y, 0.62, 0.38, 0.25)
            oa = 1.0 - smoothstep(-AA, AA, od)
            orr, org, orb_b = grad_rgb(c1, c2, (x + y) * 0.5)
            orb_lo[i] = orr; orb_lo[i + 1] = org; orb_lo[i + 2] = orb_b; orb_lo[i + 3] = oa

    blur_frost = gaussian_blur_rgba(back_lo, bw, bh, r=9, passes=2)
    blur_shadow = gaussian_blur_rgba(back_lo, bw, bh, r=12, passes=2)
    blur_orb = gaussian_blur_rgba(orb_lo, bw, bh, r=10, passes=2)

    S = SIZE
    bufs = [bytearray(S * S * 4) for _ in range(5)]

    for py in range(S):
        vy = (py + 0.5) / S
        y = (vy - 0.5) * inv_scale + 0.5
        frost_fade = smoothstep(0.30, 0.86, y)
        sy = vy - 0.042

        for px in range(S):
            vx = (px + 0.5) / S
            x = (vx - 0.5) * inv_scale + 0.5
            sx = vx - 0.014

            shr, shg, shb, sha = sample_bilinear(blur_shadow, bw, bh, sx, sy)
            bfr, bfg, bfb, bfa = sample_bilinear(blur_frost, bw, bh, x, y)
            ofr, ofg, ofb, ofa = sample_bilinear(blur_orb, bw, bh, x, y)

            # Shared crisp back layer & front SDF (for v1 & v2)
            br, bg, bb, ba = eval_back_layer(arch, x, y, c1, c2)
            if ba > 0.001:
                ar, ag, ab, aa = eval_back_accent(arch, x, y)
                if aa > 0.001:
                    br, bg, bb, ba = blend_over(br, bg, bb, ba, ar, ag, ab, aa)

            df = eval_front_sd(arch, x, y)
            fa = 1.0 - smoothstep(-AA, AA, df)
            if fa > 0.001:
                tl_bias = clamp01(0.58 + (0.48 - x) * 1.15 + (0.48 - y) * 1.15)
                rim = (1.0 - smoothstep(0.0, 0.006, abs(df))) * tl_bias
            else:
                rim = 0.0

            gr, gg, gb, ga = eval_front_glyph(arch, x, y, c1, c2)
            # Centered glyph sample for uniform tiles (v3, v4, v5)
            # Shift slightly to center common motif glyphs nicely
            gx = x
            gy = y
            gcr, gcg, gcb, gca = gr, gg, gb, ga

            # Precompute gradient color
            g1r, g1g, g1b = grad_rgb(c1, c2, (vx + vy) * 0.5)
            idx = (py * S + px) * 4

            # ---- v1 (0): Layered Glass (reference-matched 2-layer object) ----
            dr, dg, db, da = shr, shg, shb, sha * 0.36
            if ba > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, br, bg, bb, ba)
            if fa > 0.001:
                ice_r = lerp(244.0, bfr, bfa * 0.90)
                ice_g = lerp(247.0, bfg, bfa * 0.90)
                ice_b = lerp(255.0, bfb, bfa * 0.90)
                milk = clamp01(0.32 + frost_fade * 0.42 - bfa * 0.16)
                if arch == "calendar":
                    milk = clamp01(0.72 + frost_fade * 0.24 - bfa * 0.14)
                elif arch == "folder":
                    milk = clamp01(0.22 + frost_fade * 0.62)
                fr = lerp(lerp(ice_r, 255.0, milk), 255.0, rim * 0.90)
                fg = lerp(lerp(ice_g, 255.0, milk), 255.0, rim * 0.90)
                fb = lerp(lerp(ice_b, 255.0, milk), 255.0, rim * 0.90)
                dr, dg, db, da = blend_over(dr, dg, db, da, fr, fg, fb, fa * clamp01(0.76 + frost_fade * 0.16 + bfa * 0.06))
            if ga > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, gr, gg, gb, ga)
            o0 = bufs[0]
            o0[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            o0[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            o0[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            o0[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

            # ---- v2 (1): Orb Glass (vibrant circular orb behind frosted brand silhouette!) ----
            od = sd_circle(x, y, 0.62, 0.38, 0.25)
            oa = 1.0 - smoothstep(-AA, AA, od)
            dr, dg, db, da = ofr, ofg, ofb, ofa * 0.38
            if oa > 0.001:
                orr, org, orb_b = grad_rgb(c1, c2, (x + y) * 0.5)
                dr, dg, db, da = blend_over(dr, dg, db, da, orr, org, orb_b, oa)
            if fa > 0.001:
                ice_r = lerp(246.0, ofr, ofa * 0.88)
                ice_g = lerp(248.0, ofg, ofa * 0.88)
                ice_b = lerp(255.0, ofb, ofa * 0.88)
                milk = clamp01(0.28 + frost_fade * 0.44 - ofa * 0.14)
                fr = lerp(lerp(ice_r, 255.0, milk), 255.0, rim * 0.94)
                fg = lerp(lerp(ice_g, 255.0, milk), 255.0, rim * 0.94)
                fb = lerp(lerp(ice_b, 255.0, milk), 255.0, rim * 0.94)
                dr, dg, db, da = blend_over(dr, dg, db, da, fr, fg, fb, fa * clamp01(0.78 + ofa * 0.14))
            if ga > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, gr, gg, gb, ga)
            o1 = bufs[1]
            o1[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            o1[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            o1[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            o1[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

            # ---- v3 (2): Neon Halo (frameless layer with punchy glowing halo & crisp luminous rim) ----
            dr, dg, db, da = lerp(g1r, 255.0, 0.08), lerp(g1g, 255.0, 0.08), lerp(g1b, 255.0, 0.08), sha * 0.62
            if ba > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, br, bg, bb, ba)
            if fa > 0.001:
                ice_r = lerp(240.0, bfr, clamp01(bfa * 1.15))
                ice_g = lerp(244.0, bfg, clamp01(bfa * 1.15))
                ice_b = lerp(255.0, bfb, clamp01(bfa * 1.15))
                milk = clamp01(0.24 + frost_fade * 0.36 - bfa * 0.20)
                fr = lerp(lerp(ice_r, 255.0, milk), lerp(g1r, 255.0, 0.65), rim * 0.96)
                fg = lerp(lerp(ice_g, 255.0, milk), lerp(g1g, 255.0, 0.65), rim * 0.96)
                fb = lerp(lerp(ice_b, 255.0, milk), lerp(g1b, 255.0, 0.65), rim * 0.96)
                dr, dg, db, da = blend_over(dr, dg, db, da, fr, fg, fb, fa * clamp01(0.76 + bfa * 0.16))
            if ga > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, gr, gg, gb, ga)
            o2 = bufs[2]
            o2[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            o2[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            o2[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            o2[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

            # ---- v4 (3): Smoked Frost (frameless dark smoked-glass front layer over punchy backplate) ----
            dr, dg, db, da = shr, shg, shb, sha * 0.48
            if ba > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, br, bg, bb, ba)
            if fa > 0.001:
                sr = lerp(18.0, bfr, bfa * 0.65)
                sg = lerp(24.0, bfg, bfa * 0.65)
                sb = lerp(38.0, bfb, bfa * 0.65)
                fr = lerp(sr, lerp(g1r, 255.0, 0.55), rim * 0.85)
                fg = lerp(sg, lerp(g1g, 255.0, 0.55), rim * 0.85)
                fb = lerp(sb, lerp(g1b, 255.0, 0.55), rim * 0.85)
                dr, dg, db, da = blend_over(dr, dg, db, da, fr, fg, fb, fa * clamp01(0.82 + frost_fade * 0.12))
            if ga > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, 255.0, 255.0, 255.0, ga * 0.96)
            o3 = bufs[3]
            o3[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            o3[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            o3[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            o3[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

            # ---- v5 (4): Dual Offset (frameless 2-layer with swapped punchy gradient & airy frost) ----
            dr, dg, db, da = c2[0], c2[1], c2[2], sha * 0.44
            if ba > 0.001:
                sbr, sbg, sbb = grad_rgb(c2, c1, (vx + vy) * 0.5)
                dr, dg, db, da = blend_over(dr, dg, db, da, sbr, sbg, sbb, ba)
            if fa > 0.001:
                ice_r = lerp(248.0, lerp(bfr, c2[0], 0.45), bfa * 0.80)
                ice_g = lerp(250.0, lerp(bfg, c2[1], 0.45), bfa * 0.80)
                ice_b = lerp(255.0, lerp(bfb, c2[2], 0.45), bfa * 0.80)
                milk = clamp01(0.42 + frost_fade * 0.40 - bfa * 0.16)
                fr = lerp(lerp(ice_r, 255.0, milk), 255.0, rim * 0.95)
                fg = lerp(lerp(ice_g, 255.0, milk), 255.0, rim * 0.95)
                fb = lerp(lerp(ice_b, 255.0, milk), 255.0, rim * 0.95)
                dr, dg, db, da = blend_over(dr, dg, db, da, fr, fg, fb, fa * clamp01(0.80 + frost_fade * 0.14))
            if ga > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, gr, gg, gb, ga)
            o4 = bufs[4]
            o4[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            o4[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            o4[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            o4[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

    for vi, (suffix, _) in enumerate(VARIANTS):
        write_png(os.path.join(DRAWABLE_DIR, f"{dname}{suffix}.png"), S, S, bufs[vi])
    return dname


def main():
    tasks = [("ic_launcher_pack", "#8B5CF6", "#EC4899", "bookmark_plus")]
    for _, _, _, dname, c1, c2, arch in APPS:
        tasks.append((dname, c1, c2, arch))

    if "--chunk" in sys.argv:
        ci = int(sys.argv[sys.argv.index("--chunk") + 1])
        cn = int(sys.argv[sys.argv.index("--chunks") + 1])
        my_tasks = tasks[ci::cn]
        for t in my_tasks:
            render_app_variants(t)
        print(f"  worker {ci}/{cn} finished {len(my_tasks)} apps ({len(my_tasks)*5} icons)")
        return

    workers = max(1, min(6, (os.cpu_count() or 2)))
    print(f"Rendering {len(tasks)} apps x 5 variants = {len(tasks)*5} icons at {SIZE}x{SIZE} (+10% scale) using {workers} workers...")
    procs = []
    script = os.path.abspath(__file__)
    for i in range(workers):
        procs.append(subprocess.Popen([sys.executable, script, "--chunk", str(i), "--chunks", str(workers)]))
    for p in procs:
        rc = p.wait()
        if rc != 0:
            raise SystemExit(rc)

    # Write Android icon pack XML manifests
    appfilter_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    drawable_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <version>3</version>']
    icon_pack_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <string-array name="icon_pack" translatable="false">']

    # Group by variant categories in drawable.xml so launchers let users browse all 5!
    for _, vlabel in VARIANTS:
        suffix = next(s for s, l in VARIANTS if l == vlabel)
        drawable_lines.append(f'    <category title="{vlabel}" />')
        for _, _, _, dname, _, _, _ in APPS:
            drawable_lines.append(f'    <item drawable="{dname}{suffix}" />')

    for name, pkg, act, dname, _, _, _ in APPS:
        appfilter_lines.append(f'    <!-- {name} -->')
        appfilter_lines.append(f'    <item component="ComponentInfo{{{pkg}/{act}}}" drawable="{dname}" />')
        icon_pack_lines.append(f'        <item>{dname}</item>')

    appfilter_lines.append("</resources>")
    drawable_lines.append("</resources>")
    icon_pack_lines.extend(["    </string-array>", "</resources>"])

    with open(os.path.join(XML_DIR, "appfilter.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(appfilter_lines) + "\n")
    with open(os.path.join(XML_DIR, "drawable.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(drawable_lines) + "\n")
    with open(os.path.join(VALUES_DIR, "icon_pack.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(icon_pack_lines) + "\n")

    print(f"Done! Generated {len(APPS)} x 5 = {len(APPS)*5} glassmorphic icons + XML manifests.")


if __name__ == "__main__":
    main()
