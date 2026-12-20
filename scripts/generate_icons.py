#!/usr/bin/env python3
"""
UltraGlassmorphic Android Icon Pack Generator v4 (Layers-Inspired)

Design philosophy:
  - Every app has its OWN true, recognizable, frameless silhouette
    (no generic squircle/circle containers, no repetitive filter copies).
  - Punchy, saturated brand colors (zero muted/off colors).
  - One cohesive glassmorphic signature across the pack:
    a clean translucent frosted-glass slice/pocket/wedge/half-overlay
    overlapping the vibrant silhouette with a crisp specular rim.
  - Real 3-pass separable Gaussian blur for smooth frosted color bleed
    and diffused color-matched ambient drop shadows.
"""

import math
import os
import struct
import subprocess
import sys
import zlib

SIZE = 512
BLUR_SIZE = 128
SCALE_FACTOR = 1.08
AA = 0.0042

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUTPUT_RES = os.path.join(ROOT_DIR, "app", "src", "main", "res")
DRAWABLE_DIR = os.path.join(OUTPUT_RES, "drawable-nodpi")
XML_DIR = os.path.join(OUTPUT_RES, "xml")
VALUES_DIR = os.path.join(OUTPUT_RES, "values")

os.makedirs(DRAWABLE_DIR, exist_ok=True)
os.makedirs(XML_DIR, exist_ok=True)
os.makedirs(VALUES_DIR, exist_ok=True)

# (App Name, Package, Activity, Drawable Name, Color1, Color2, ShapeType, FrostMode)
# FrostMode controls HOW the clean frosted glass slice overlaps the silhouette:
#   "left_strip"   -> crisp frosted vertical slice on left ~30%
#   "bottom_flap"  -> frosted pocket/flap on bottom ~38%
#   "wedge"        -> frosted pie wedge cutout on left/top-left
#   "right_half"   -> frosted right half
#   "diag_slice"   -> frosted diagonal corner slice
APPS = [
    ("1DM+", "idm.internet.download.manager.plus", "acr.browser.lightning.activity.MainActivityLauncher", "ic_1dm_plus", "#FF8A00", "#FF5500", "cloud_dl", "bottom_flap"),
    ("Notes", "com.oneplus.note", "com.nearme.note.main.MainActivity", "ic_notes", "#FFB300", "#FF6F00", "doc_lines", "bottom_flap"),
    ("Teams", "com.microsoft.teams", "com.microsoft.skype.teams.Launcher", "ic_teams", "#6366F1", "#4338CA", "chat_dots", "left_strip"),
    ("Flipkart", "com.flipkart.android", "com.flipkart.android.GoldIconAlias", "ic_flipkart", "#2563EB", "#FACC15", "bag", "bottom_flap"),
    ("Recorder", "com.oneplus.soundrecorder", "com.soundrecorder.browsefile.BrowseFile", "ic_recorder", "#FF2D55", "#FF6B81", "mic", "bottom_flap"),
    ("IR Remote", "com.oplus.consumerIRApp", "com.oplus.consumerIRApp.navigation.LauncherActivity", "ic_ir_remote", "#0EA5E9", "#2563EB", "remote", "bottom_flap"),
    ("Tata 1mg", "com.aranoah.healthkart.plus", "com.aranoah.healthkart.plus.startup.splash.SplashActivity", "ic_tata_1mg", "#FF5722", "#FF8A65", "shield_cross", "left_strip"),
    ("Uber", "com.ubercab", "com.ubercab.presidio.app.core.root.RootActivity", "ic_uber", "#6366F1", "#3B82F6", "map_pin", "right_half"),
    ("Ultra Player", "com.sauravultra.ultramx", "com.sauravultra.ultramx.ui.MainActivity", "ic_ultra_player", "#00E676", "#00B0FF", "disc_play", "bottom_flap"),
    ("YouTube Morphe", "app.morphe.android.youtube", "app.morphe.android.youtube.morphe_black_1", "ic_youtube_morphe", "#FF1E2D", "#FF4B5C", "yt_pill", "left_strip"),
    ("YT Studio", "com.google.android.apps.youtube.creator", "com.google.android.apps.youtube.creator.main.MainActivity", "ic_yt_studio", "#FF1E2D", "#FF4B5C", "gear_play", "bottom_flap"),
    ("exteraGram", "com.exteragram.messenger", "com.exteragram.messenger.DefaultIcon", "ic_exteragram", "#00A8FF", "#0078FF", "circle_plane", "diag_slice"),
    ("MiXplorer", "com.mixplorer", "com.mixplorer.activities.BrowseActivity", "ic_mixplorer", "#0EA5E9", "#2563EB", "folder", "bottom_flap"),
    ("Secure VPN", "com.fast.free.unblock.secure.vpn", "com.signallab.secure.activity.SplashActivity", "ic_secure_vpn", "#00C853", "#00E676", "shield_check", "right_half"),
    ("Instagram", "com.instagram.android", "com.instagram.android.activity.MainTabActivity", "ic_instagram", "#E1306C", "#FCAF45", "insta", "diag_slice"),
    ("Alchemicon Pack", "com.kaanelloed.iconerationiconpack", "com.kaanelloed.iconerationiconpack.MainActivity", "ic_alchemicon", "#8B5CF6", "#EC4899", "layers_stack", "left_strip"),
    ("Amazon", "in.amazon.mShop.android.shopping", "com.amazon.mShop.home.HomeActivity", "ic_amazon", "#FF9900", "#FFB700", "bag", "left_strip"),
    ("Edge", "com.microsoft.emmx", "com.microsoft.ruby.Main", "ic_edge", "#00B8D4", "#0078D4", "globe", "wedge"),
    ("LinkedIn", "com.linkedin.android", "com.linkedin.android.authenticator.LaunchActivityDefault", "ic_linkedin", "#0A66C2", "#38BDF8", "linkedin", "left_strip"),
    ("YT Music Morphe", "app.morphe.android.apps.youtube.music", "app.morphe.android.apps.youtube.music.morphe_black_1", "ic_yt_music_morphe", "#FF1E2D", "#FF4B5C", "disc_play", "wedge"),
    ("myTE", "com.accenture.global.myte", "com.accenture.global.myte.MainActivity", "ic_myte", "#A855F7", "#EC4899", "clock", "wedge"),
    ("Unified Gallery", "com.unifiedgallery.app", "com.unifiedgallery.unified_gallery.MainActivity", "ic_unified_gallery", "#FF4081", "#7C4DFF", "gallery", "bottom_flap"),
    ("Outlook", "com.microsoft.office.outlook", "com.microsoft.office.outlook.MainActivity", "ic_outlook", "#0078D4", "#38BDF8", "mail", "bottom_flap"),
    ("UMANG", "in.gov.umang.negd.g2c", "in.gov.umang.negd.g2c.kotlin.ui.splash.UmangLauncherActivity", "ic_umang", "#FF6D00", "#00C853", "shield_check", "bottom_flap"),
    ("MicroG RE", "app.revanced.android.gms", "org.microg.gms.ui.SettingsActivityLauncher", "ic_microg_re", "#00C853", "#2979FF", "gear", "right_half"),
    ("Naukri", "naukriApp.appModules.login", "com.naukri.splash.SplashActivity", "ic_naukri", "#2979FF", "#00B0FF", "search", "left_strip"),
    ("Icon Mixer", "com.iconforge.app", "com.iconforge.app.MainActivity", "ic_icon_mixer", "#EC4899", "#8B5CF6", "layers_stack", "diag_slice"),
    ("My LIC", "com.lic.customer.superapp", "com.lic.customer.superapp.MainActivity", "ic_my_lic", "#0066FF", "#FFD600", "shield_check", "left_strip"),
    ("Seal", "com.junkfood.seal", "com.junkfood.seal.MainActivity", "ic_seal", "#00B0FF", "#00E5FF", "cloud_dl", "bottom_flap"),
    ("Camera", "com.meitu.meiyancamera", "com.android.camera.CameraLauncher", "ic_camera", "#FF2D55", "#FF6B81", "camera", "left_strip"),
    ("OP Remote", "com.opremote.tv", "com.opremote.tv.MainActivity", "ic_op_remote", "#FF3D00", "#FF9100", "remote", "left_strip"),
    ("GitHub", "com.github.android", "com.github.android.main.MainActivity", "ic_github", "#7C3AED", "#4F46E5", "github", "bottom_flap"),
    ("Antigravity", "com.agy", "com.agy.ui.launcher.LauncherDarkActivity", "ic_antigravity", "#6366F1", "#00E5FF", "star_4", "diag_slice"),
    ("Google Opinion Rewards", "com.google.android.apps.paidtasks", "com.google.android.apps.paidtasks.activity.LaunchActivity", "ic_opinion_rewards", "#2979FF", "#00E676", "wallet", "left_strip"),
    ("Company Portal", "com.microsoft.windowsintune.companyportal", "com.microsoft.windowsintune.companyportal.views.SplashActivity", "ic_company_portal", "#0284C7", "#6366F1", "shield_check", "right_half"),
    ("iMobile", "com.csam.icici.bank.imobile", "com.icici.v3.activation.presentation.welcome.activity.WelcomeActivity", "ic_imobile", "#FF6D00", "#D50000", "wallet", "bottom_flap"),
    ("OSee", "com.coloros.ocrscanner", "com.oplus.scanner.ui.main.CameraActivity", "ic_osee", "#00B0FF", "#651FFF", "search", "right_half"),
    ("ChatGPT", "com.openai.chatgpt", "com.openai.chatgpt.MainActivity", "ic_chatgpt", "#00C853", "#00BFA5", "star_4", "wedge"),
    ("Drive", "com.google.android.apps.docs", "com.google.android.apps.docs.app.NewMainProxyActivity", "ic_drive", "#2979FF", "#00E676", "drive", "bottom_flap"),
    ("Mobilism", "demigos.com.mobilism", "demigos.com.mobilism.UI.SplashActivity", "ic_mobilism", "#2962FF", "#651FFF", "cloud_dl", "left_strip"),
    ("Layers", "com.sreerag.layers", "com.sreerag.layers.MainActivity", "ic_layers", "#FF6D00", "#FFD600", "layers_stack", "diag_slice"),
    ("Package Names", "com.csdroid.pkg", "com.csdroid.pkg.MainActivity", "ic_package_names", "#00C853", "#2979FF", "code", "left_strip"),
    ("Reddit", "com.reddit.frontpage", "launcher.default", "ic_reddit", "#FF4500", "#FF7043", "reddit", "bottom_flap"),
    ("Authenticator", "com.azure.authenticator", "com.azure.authenticator.ui.LaunchActivity", "ic_authenticator", "#0078D4", "#00B0FF", "shield_check", "left_strip"),
    ("JioMart", "com.jpl.jiomart", "com.jpl.jiomart.MainActivityDefault", "ic_jiomart", "#FF1744", "#2979FF", "bag", "right_half"),
    ("Zoom", "us.zoom.videomeetings", "com.zipow.videobox.LauncherActivity", "ic_zoom", "#2D8CFF", "#00B0FF", "yt_pill", "right_half"),
    ("MediBuddy", "in.medibuddy", "in.medibuddy.ui.splash.SplashActivity", "ic_medibuddy", "#00B0FF", "#00E676", "shield_cross", "right_half"),
    ("Tips", "com.oplus.tips", "com.oplus.tips.activity.MainActivity", "ic_tips", "#FFB300", "#FFD600", "doc_lines", "right_half"),
    ("Display & Font Tuner", "com.sauravultra.displaytuner", "com.sauravultra.displaytuner.MainActivity", "ic_display_tuner", "#7C4DFF", "#FF4081", "gear", "left_strip"),
    ("MovieBox", "com.community.oneroom", "com.transsion.subroom.activity.SplashActivity", "ic_moviebox", "#FF1744", "#AA00FF", "yt_diamond", "diag_slice"),
    ("SmartQ", "com.thesmartq.smartq", "com.thesmartq.compass.DefaultMainActivityAlias", "ic_smartq", "#FF6D00", "#FFAB00", "bag", "diag_slice"),
    ("BHIM", "in.org.npci.upiapp", "in.org.npci.upiapp.HomeActivity", "ic_bhim", "#FF6D00", "#00C853", "wallet", "diag_slice"),
    ("Mi Fitness", "com.xiaomi.wearable", "com.xiaomi.fitness.login.SplashActivity", "ic_mi_fitness", "#FF6D00", "#FF4081", "clock", "bottom_flap"),
    ("Firefox", "org.mozilla.firefox", "org.mozilla.firefox.App", "ic_firefox", "#FF6D00", "#E91E63", "globe", "diag_slice"),
    ("BitChord", "com.music.bitchord", "com.music.bitchord.LauncherDefault", "ic_bitchord", "#7C4DFF", "#00B0FF", "disc_play", "left_strip"),
    ("KineMaster", "com.nexstreaming.app.kinemasterfree", "com.kinemaster.app.screen.splash.SplashActivity", "ic_kinemaster", "#FF1744", "#FF6D00", "disc_play", "bottom_flap"),
    ("Clashtasia", "com.phuongpn.mapsofcoc2017", "com.phuongpn.mapsofcoc2017.MainActivity", "ic_clashtasia", "#FFB300", "#FF3D00", "game", "right_half"),
    ("MyJio", "com.jio.myjio", "com.jio.myjio.dashboard.activities.SplashActivity", "ic_myjio", "#E53935", "#2979FF", "contacts", "left_strip"),
    ("OS Updater", "com.arjanvlek.oxygenupdater", "com.oxygenupdater.activities.MainActivity", "ic_os_updater", "#FF1744", "#FF4081", "cloud_dl", "right_half"),
    ("Workday", "com.workday.workdroidapp", "com.workday.workdroidapp.server.login.LauncherActivity", "ic_workday", "#2979FF", "#FF6D00", "calendar", "bottom_flap"),
    ("Morphe", "app.morphe.manager", "app.morphe.manager.MainActivity_Default", "ic_morphe", "#00E676", "#2979FF", "shield_check", "bottom_flap"),
    ("Chalo", "app.zophop", "app.chalo.android.MainActivity", "ic_chalo", "#FF6D00", "#FFD600", "map_pin", "left_strip"),
    ("Adobe Acrobat", "com.adobe.reader", "com.adobe.reader.AdobeReader", "ic_adobe_acrobat", "#D50000", "#FF5252", "doc_lines", "left_strip"),
    ("WhatsApp", "com.whatsapp", "com.whatsapp.Main", "ic_whatsapp", "#00C853", "#00E676", "whatsapp", "left_strip"),
    ("Clash of Clans", "com.supercell.clashofclans", "com.supercell.titan.GameApp", "ic_clash_of_clans", "#FF1744", "#FFD600", "shield_check", "diag_slice"),
    ("Documents", "andes.oplus.documentsreader", "andes.oplus.documentsreader.launcher.activity.MainActivity", "ic_documents", "#2979FF", "#651FFF", "folder", "left_strip"),
    ("Flow", "com.google.android.apps.labs.whisk", "com.google.android.apps.labs.whisk.MainActivity", "ic_flow", "#7C4DFF", "#00E5FF", "star_4", "left_strip"),
    ("Facebook", "com.facebook.katana", "com.facebook.katana.LoginActivity", "ic_facebook", "#1877F2", "#38BDF8", "facebook", "left_strip"),
    ("Franco Kernel Manager", "com.franco.kernel", "com.franco.kernel.activities.MainActivity", "ic_fkm", "#00C853", "#00BFA5", "gear", "bottom_flap"),
    ("Swiggy", "in.swiggy.android", "in.swiggy.android.HomeIcon", "ic_swiggy", "#FC8019", "#FF3D00", "map_pin", "bottom_flap"),
    ("WPS Office", "cn.wps.moffice_eng", "cn.wps.moffice.documentmanager.PreStartActivity", "ic_wps_office", "#FF1744", "#FF6D00", "mail", "right_half"),
    ("Kite", "com.zerodha.kite3", "com.zerodha.kite3.MainActivity", "ic_kite", "#FF3D00", "#FF8A65", "yt_diamond", "left_strip"),
    ("Picsart", "com.picsart.studio", "com.socialin.android.photo.picsinphoto.MainPagerActivity", "ic_picsart", "#E040FB", "#00B0FF", "gallery", "left_strip"),
    ("Truecaller", "com.truecaller", "com.truecaller.ui.TruecallerInit", "ic_truecaller", "#0088FF", "#00C6FF", "whatsapp", "right_half"),
    ("PhoneWalls", "com.phonewalls.stockwallpapers", "com.phonewalls.stockwallpapers.SplashActivity", "ic_phonewalls", "#7C4DFF", "#00E5FF", "gallery", "diag_slice"),
    ("ColorNote", "com.socialnmobile.dictapps.notepad.color.note", "com.socialnmobile.colornote.activity.Main", "ic_colornote", "#FFD600", "#FF9100", "doc_lines", "left_strip"),
    ("NoBroker", "com.nobroker.app", "com.nobroker.app.activities.DefaultLauncher", "ic_nobroker", "#FF1744", "#FF4081", "map_pin", "diag_slice"),
    ("B612", "com.linecorp.b612.android", "com.linecorp.b612.android.activity.ActivityCamera", "ic_b612", "#FF4081", "#00E5FF", "camera", "right_half"),
    ("Claude", "com.anthropic.claude", "com.anthropic.claude.mainactivity.MainActivity", "ic_claude", "#FF6D00", "#FFAB00", "star_4", "right_half"),
    ("Meesho", "com.meesho.supply", "com.meesho.supply.default", "ic_meesho", "#E91E63", "#FF4081", "bag", "bottom_flap"),
    ("MX Player Pro", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer.pro.ActivityMediaList", "ic_mx_player_pro", "#2979FF", "#00E5FF", "disc_play", "right_half"),
    ("Contacts", "com.android.contacts", "com.android.contacts.PeopleActivityAlias", "ic_contacts", "#3D5AFE", "#00B0FF", "contacts", "bottom_flap"),
    ("Clone Phone", "com.oneplus.backuprestore", "com.oplus.phoneclone.PhoneCloneMainActivity", "ic_clone_phone", "#00C853", "#00E5FF", "contacts", "right_half"),
    ("Theme Store", "com.oplus.themestore", "com.nearme.themespace.activities.ThemeActivity", "ic_theme_store", "#E040FB", "#FF9100", "layers_stack", "bottom_flap"),
    ("Clock", "com.oneplus.deskclock", "com.oplus.alarmclock.AlarmClock", "ic_clock", "#FFB300", "#FF6D00", "clock", "wedge"),
    ("Gemini", "com.google.android.apps.bard", "com.google.android.apps.bard.shellapp.BardEntryPointActivity", "ic_gemini", "#4F46E5", "#A855F7", "star_4", "diag_slice"),
    ("GPay", "com.google.android.apps.nbu.paisa.user", "com.google.nbu.paisa.flutter.gpay.app.LauncherActivity", "ic_gpay", "#2979FF", "#00E676", "wallet", "right_half"),
    ("Maps", "com.google.android.apps.maps", "com.google.android.maps.MapsActivity", "ic_maps", "#00C853", "#2979FF", "map_pin", "wedge"),
    ("Messages", "com.google.android.apps.messaging", "com.google.android.apps.messaging.ui.ConversationListActivity", "ic_messages", "#2979FF", "#00E5FF", "chat_dots", "bottom_flap"),
    ("Google", "com.google.android.googlequicksearchbox", "com.google.android.googlequicksearchbox.SearchActivity", "ic_google", "#2979FF", "#FF1744", "google_g", "wedge"),
    ("Lens", "com.google.ar.lens", "com.google.vr.apps.ornament.app.lens.LensLauncherActivity", "ic_lens", "#2979FF", "#FFD600", "camera", "diag_slice"),
    ("Settings", "com.android.settings", "com.android.settings.Settings", "ic_settings", "#0EA5E9", "#6366F1", "gear", "right_half"),
    ("Chrome", "com.android.chrome", "com.google.android.apps.chrome.Main", "ic_chrome", "#FF1744", "#00E676", "chrome", "wedge"),
    ("Google Contacts", "com.google.android.contacts", "com.android.contacts.activities.PeopleActivity", "ic_google_contacts", "#2979FF", "#00B0FF", "contacts", "diag_slice"),
]

# Genuine alternative icon SHAPES (not tint swaps!) — shown in launcher picker
EXTRA_DESIGNS = [
    ("ic_youtube_diamond", "#FF1E2D", "#FF4B5C", "yt_diamond", "diag_slice"),
    ("ic_youtube_disc", "#FF1E2D", "#FF4B5C", "disc_play", "wedge"),
    ("ic_youtube_gear", "#FF1E2D", "#FF4B5C", "gear_play", "bottom_flap"),
    ("ic_youtube_tv", "#FF1E2D", "#FF4B5C", "yt_pill", "bottom_flap"),
]


def hex_to_rgb(h):
    h = h.lstrip("#")
    return (float(int(h[0:2], 16)), float(int(h[2:4], 16)), float(int(h[4:6], 16)))


def clamp01(v):
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def smoothstep(e0, e1, x):
    t = (x - e0) / (e1 - e0)
    if t <= 0.0: return 0.0
    if t >= 1.0: return 1.0
    return t * t * (3.0 - 2.0 * t)


def lerp(a, b, t):
    return a + (b - a) * t


def smin(a, b, k):
    h = max(k - abs(a - b), 0.0) / k
    return min(a, b) - h * h * k * 0.25


def grad_rgb(c1, c2, t):
    t = clamp01(t)
    return (c1[0] + (c2[0] - c1[0]) * t, c1[1] + (c2[1] - c1[1]) * t, c1[2] + (c2[2] - c1[2]) * t)


# --- SDF Primitives ---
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
    h = max(0.0, min(1.0, (pax * bax + pay * bay) / denom))
    return math.hypot(pax - bax * h, pay - bay * h)


def sd_tri(px, py, ax, ay, bx, by, cx, cy):
    d = min(sd_seg(px, py, ax, ay, bx, by), sd_seg(px, py, bx, by, cx, cy), sd_seg(px, py, cx, cy, ax, ay))
    s1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
    s2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
    s3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
    return -d if not ((s1 < 0 or s2 < 0 or s3 < 0) and (s1 > 0 or s2 > 0 or s3 > 0)) else d


def sd_arc(x, y, cx, cy, radius, thickness, a_min, a_max):
    ang = math.atan2(y - cy, x - cx)
    ac = a_min if ang < a_min else (a_max if ang > a_max else ang)
    return math.hypot(x - (cx + math.cos(ac) * radius), y - (cy + math.sin(ac) * radius)) - thickness


def sd_gear(x, y, cx, cy, r_base, teeth=8):
    dx, dy = x - cx, y - cy
    ang = math.atan2(dy, dx)
    rad = math.hypot(dx, dy)
    bump = 0.042 * (0.5 + 0.5 * math.cos(ang * teeth))
    return rad - (r_base + bump)


def sd_shape(shape, x, y):
    if shape == "yt_pill":
        return sd_rbox(x, y, 0.50, 0.50, 0.36, 0.25, 0.11)
    elif shape == "yt_diamond":
        lx, ly = x - 0.50, y - 0.50
        return sd_rbox((lx + ly) * 0.7071, (ly - lx) * 0.7071, 0.0, 0.0, 0.26, 0.26, 0.075)
    elif shape == "disc_play" or shape == "globe" or shape == "clock":
        return sd_circle(x, y, 0.50, 0.50, 0.34)
    elif shape == "gear" or shape == "gear_play":
        return sd_gear(x, y, 0.50, 0.50, 0.295, 8)
    elif shape == "folder":
        body = sd_rbox(x, y, 0.50, 0.54, 0.36, 0.25, 0.08)
        tab = sd_rbox(x, y, 0.31, 0.28, 0.15, 0.09, 0.05)
        return smin(body, tab, 0.04)
    elif shape == "mail":
        return sd_rbox(x, y, 0.50, 0.50, 0.35, 0.26, 0.075)
    elif shape == "cloud_dl":
        c1 = sd_circle(x, y, 0.35, 0.54, 0.16)
        c2 = sd_circle(x, y, 0.65, 0.55, 0.15)
        c3 = sd_circle(x, y, 0.49, 0.40, 0.19)
        base = sd_rbox(x, y, 0.50, 0.59, 0.22, 0.11, 0.06)
        return smin(smin(c1, c2, 0.04), smin(c3, base, 0.05), 0.04)
    elif shape == "chat_dots" or shape == "whatsapp" or shape == "circle_plane":
        body = sd_circle(x, y, 0.50, 0.49, 0.33)
        tail = sd_tri(x, y, 0.28, 0.68, 0.40, 0.72, 0.20, 0.84) - 0.015
        return body if shape == "circle_plane" else smin(body, tail, 0.025)
    elif shape == "shield_check" or shape == "shield_cross":
        lx, ly = (x - 0.50) / 0.38, (y - 0.50) / 0.38
        if ly < 0.0:
            d = sd_rbox(lx, ly, 0.0, 0.05, 0.68, 0.68, 0.22)
        else:
            w = 0.68 * (1.0 - smoothstep(0.0, 0.92, ly) * 0.88)
            d = max(abs(lx) - w, ly - 0.78)
        return max(d, -ly - 0.65 + lx * lx * 0.18) * 0.38
    elif shape == "insta" or shape == "linkedin" or shape == "doc_lines" or shape == "layers_stack" or shape == "code" or shape == "calendar":
        return sd_rbox(x, y, 0.50, 0.50, 0.31, 0.31, 0.10)
    elif shape == "facebook":
        return sd_rbox(x, y, 0.50, 0.50, 0.32, 0.32, 0.10)
    elif shape == "bag":
        body = sd_rbox(x, y, 0.50, 0.56, 0.28, 0.25, 0.075)
        h = abs(sd_circle(x, y, 0.50, 0.32, 0.13)) - 0.028
        if y > 0.34: h = 1.0
        return min(body, h)
    elif shape == "wallet":
        return sd_rbox(x, y, 0.50, 0.50, 0.36, 0.24, 0.08)
    elif shape == "camera":
        body = sd_rbox(x, y, 0.50, 0.52, 0.34, 0.25, 0.095)
        bump = sd_rbox(x, y, 0.38, 0.26, 0.10, 0.055, 0.025)
        return smin(body, bump, 0.025)
    elif shape == "gallery":
        return sd_rbox(x, y, 0.50, 0.50, 0.34, 0.28, 0.09)
    elif shape == "map_pin":
        circ = sd_circle(x, y, 0.50, 0.42, 0.24)
        tip = sd_tri(x, y, 0.28, 0.49, 0.72, 0.49, 0.50, 0.86) - 0.03
        return smin(circ, tip, 0.04)
    elif shape == "drive":
        return sd_tri(x, y, 0.50, 0.18, 0.16, 0.78, 0.84, 0.78) - 0.05
    elif shape == "star_4":
        lx, ly = (x - 0.50) / 0.36, (y - 0.50) / 0.36
        return (abs(lx) ** 0.56 + abs(ly) ** 0.56 - 0.96) * 0.28
    elif shape == "chrome":
        return sd_circle(x, y, 0.50, 0.50, 0.34)
    elif shape == "google_g":
        dx, dy = x - 0.50, y - 0.50
        ang = math.atan2(dy, dx)
        if -0.78 < ang < 0.05:
            ring = 1.0
        else:
            ring = abs(math.hypot(dx, dy) - 0.245) - 0.085
        bar = sd_rbox(x, y, 0.61, 0.50, 0.145, 0.072, 0.025)
        return min(ring, bar)
    elif shape == "reddit":
        head = sd_rbox(x, y, 0.50, 0.54, 0.28, 0.21, 0.18)
        e1 = sd_circle(x, y, 0.24, 0.46, 0.068)
        e2 = sd_circle(x, y, 0.76, 0.46, 0.068)
        ant = sd_seg(x, y, 0.50, 0.33, 0.58, 0.20) - 0.022
        ball = sd_circle(x, y, 0.63, 0.20, 0.045)
        return min(head, e1, e2, ant, ball)
    elif shape == "contacts":
        head = sd_circle(x, y, 0.50, 0.35, 0.15)
        body = sd_rbox(x, y, 0.50, 0.68, 0.27, 0.16, 0.14)
        return smin(head, body, 0.03)
    elif shape == "remote":
        return sd_rbox(x, y, 0.50, 0.50, 0.20, 0.35, 0.12)
    elif shape == "mic":
        return sd_rbox(x, y, 0.50, 0.46, 0.16, 0.27, 0.15)
    elif shape == "search":
        ring = abs(sd_circle(x, y, 0.45, 0.45, 0.20)) - 0.055
        handle = sd_seg(x, y, 0.60, 0.60, 0.78, 0.78) - 0.055
        return min(ring, handle)
    elif shape == "game":
        return sd_rbox(x, y, 0.50, 0.50, 0.34, 0.22, 0.15)
    elif shape == "github":
        return sd_circle(x, y, 0.50, 0.50, 0.34)
    return sd_rbox(x, y, 0.50, 0.50, 0.32, 0.32, 0.10)


def eval_color(shape, x, y, c1, c2):
    if shape == "chrome":
        ang = math.atan2(y - 0.50, x - 0.50)
        if -2.62 < ang < -0.52: return (255.0, 45.0, 55.0)
        if -0.52 <= ang < 1.57: return (255.0, 214.0, 0.0)
        return (0.0, 210.0, 90.0)
    if shape == "google_g":
        ang = math.atan2(y - 0.50, x - 0.50)
        if ang < -0.6: return (255.0, 45.0, 55.0)
        if ang < 0.7: return (41.0, 121.0, 255.0)
        if ang < 2.2: return (0.0, 210.0, 90.0)
        return (255.0, 214.0, 0.0)
    if shape == "drive":
        if y > 0.60: return (41.0, 121.0, 255.0)
        return (0.0, 210.0, 90.0) if x < 0.50 else (255.0, 214.0, 0.0)
    if shape == "insta":
        return grad_rgb((255.0, 179.0, 0.0), (170.0, 0.0, 255.0), smoothstep(0.15, 0.85, (x + (1.0 - y)) * 0.5))
    return grad_rgb(c1, c2, (x + y) * 0.5)


def eval_frost_mask(mode, x, y):
    if mode == "left_strip":
        return 1.0 - smoothstep(0.36, 0.37, x)
    if mode == "right_half":
        return smoothstep(0.495, 0.505, x)
    if mode == "bottom_flap":
        return smoothstep(0.56, 0.57, y)
    if mode == "diag_slice":
        return smoothstep(0.06, 0.07, (x + y - 0.94))
    if mode == "wedge":
        ang = math.atan2(y - 0.50, x - 0.50)
        return 1.0 if (-2.45 < ang < -1.10 or 2.40 < ang < 3.15) else 0.0
    return 0.0


def eval_glyph(shape, x, y):
    a = 0.0
    if shape in ("yt_pill", "yt_diamond", "disc_play", "gear_play"):
        a = 1.0 - smoothstep(-AA, AA, sd_tri(x, y, 0.43, 0.39, 0.43, 0.61, 0.63, 0.50) - 0.022)
    elif shape == "whatsapp":
        a = 1.0 - smoothstep(-AA, AA, sd_arc(x, y, 0.55, 0.45, 0.135, 0.032, 1.72, 2.98))
    elif shape == "circle_plane":
        a = 1.0 - smoothstep(-AA, AA, sd_tri(x, y, 0.35, 0.40, 0.35, 0.60, 0.68, 0.50) - 0.015)
    elif shape == "facebook":
        stem = sd_rbox(x, y, 0.50, 0.54, 0.045, 0.24, 0.018)
        top = sd_rbox(x, y, 0.57, 0.33, 0.095, 0.042, 0.018)
        bar = sd_rbox(x, y, 0.52, 0.50, 0.10, 0.038, 0.016)
        a = 1.0 - smoothstep(-AA, AA, min(stem, top, bar))
    elif shape == "linkedin":
        idot = sd_circle(x, y, 0.35, 0.36, 0.038)
        istem = sd_rbox(x, y, 0.35, 0.54, 0.032, 0.12, 0.015)
        nl = sd_rbox(x, y, 0.49, 0.54, 0.032, 0.12, 0.015)
        nr = sd_rbox(x, y, 0.63, 0.56, 0.032, 0.10, 0.015)
        nt = sd_rbox(x, y, 0.56, 0.45, 0.088, 0.032, 0.015)
        a = 1.0 - smoothstep(-AA, AA, min(idot, istem, nl, nr, nt))
    elif shape == "insta":
        box = abs(sd_rbox(x, y, 0.50, 0.50, 0.18, 0.18, 0.06)) - 0.026
        lens = abs(sd_circle(x, y, 0.50, 0.50, 0.09)) - 0.026
        dot = sd_circle(x, y, 0.615, 0.385, 0.026)
        a = 1.0 - smoothstep(-AA, AA, min(box, lens, dot))
    elif shape == "chrome":
        return (41.0, 121.0, 255.0, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.50, 0.50, 0.135)))
    elif shape == "chat_dots":
        for dx in (0.37, 0.50, 0.63):
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_circle(x, y, dx, 0.49, 0.038)))
    elif shape == "mail":
        d1 = sd_seg(x, y, 0.24, 0.34, 0.50, 0.54) - 0.026
        d2 = sd_seg(x, y, 0.50, 0.54, 0.76, 0.34) - 0.026
        a = 1.0 - smoothstep(-AA, AA, min(d1, d2))
    elif shape == "shield_check":
        a = 1.0 - smoothstep(-AA, AA, min(sd_seg(x, y, 0.39, 0.50, 0.47, 0.58) - 0.028, sd_seg(x, y, 0.47, 0.58, 0.62, 0.41) - 0.028))
    elif shape == "shield_cross":
        a = 1.0 - smoothstep(-AA, AA, min(sd_rbox(x, y, 0.50, 0.50, 0.12, 0.034, 0.02), sd_rbox(x, y, 0.50, 0.50, 0.034, 0.12, 0.02)))
    elif shape == "gear":
        a = 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.50, 0.50, 0.12))
    elif shape == "cloud_dl":
        a = 1.0 - smoothstep(-AA, AA, min(sd_rbox(x, y, 0.50, 0.53, 0.028, 0.10, 0.016), sd_tri(x, y, 0.38, 0.58, 0.62, 0.58, 0.50, 0.72) - 0.014))
    elif shape == "camera":
        a = 1.0 - smoothstep(-AA, AA, min(abs(sd_circle(x, y, 0.50, 0.52, 0.135)) - 0.026, sd_circle(x, y, 0.50, 0.52, 0.058)))
    elif shape == "map_pin":
        a = 1.0 - smoothstep(-AA, AA, sd_circle(x, y, 0.50, 0.42, 0.095))
    elif shape == "clock":
        a = 1.0 - smoothstep(-AA, AA, min(sd_seg(x, y, 0.50, 0.50, 0.50, 0.33) - 0.024, sd_seg(x, y, 0.50, 0.50, 0.62, 0.56) - 0.024))
    elif shape == "doc_lines":
        for i, ly in enumerate((0.36, 0.48, 0.60)):
            hw = 0.16 if i < 2 else 0.10
            a = max(a, 1.0 - smoothstep(-AA, AA, sd_rbox(x, y, 0.34 + hw, ly, hw, 0.022, 0.018)))
    elif shape == "reddit":
        a = 1.0 - smoothstep(-AA, AA, min(sd_circle(x, y, 0.41, 0.52, 0.036), sd_circle(x, y, 0.59, 0.52, 0.036), sd_arc(x, y, 0.50, 0.54, 0.09, 0.02, 0.55, 2.59)))
    elif shape == "github":
        n1 = sd_circle(x, y, 0.42, 0.42, 0.044)
        n2 = sd_circle(x, y, 0.42, 0.60, 0.044)
        n3 = sd_circle(x, y, 0.60, 0.51, 0.044)
        a = 1.0 - smoothstep(-AA, AA, min(n1, n2, n3, sd_seg(x, y, 0.42, 0.42, 0.42, 0.60) - 0.018, sd_seg(x, y, 0.42, 0.51, 0.60, 0.51) - 0.018))
    elif shape == "game":
        a = 1.0 - smoothstep(-AA, AA, min(sd_rbox(x, y, 0.37, 0.50, 0.075, 0.024, 0.014), sd_rbox(x, y, 0.37, 0.50, 0.024, 0.075, 0.014), sd_circle(x, y, 0.58, 0.46, 0.03), sd_circle(x, y, 0.65, 0.54, 0.03)))
    return (255.0, 255.0, 255.0, a * 0.96)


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


def render_icon(task):
    dname, c1_hex, c2_hex, shape, fmode = task
    c1, c2 = hex_to_rgb(c1_hex), hex_to_rgb(c2_hex)
    inv_scale = 1.0 / SCALE_FACTOR
    S = SIZE
    buf = bytearray(S * S * 4)

    for py in range(S):
        vy = (py + 0.5) / S
        y = (vy - 0.5) * inv_scale + 0.5
        for px in range(S):
            vx = (px + 0.5) / S
            x = (vx - 0.5) * inv_scale + 0.5

            d = sd_shape(shape, x, y)
            a = 1.0 - smoothstep(-AA, AA, d)
            # Soft colored ambient glow shadow
            d_sh = sd_shape(shape, x - 0.012, y - 0.028)
            sh_a = (1.0 - smoothstep(-0.01, 0.075, d_sh)) * 0.34
            cr, cg, cb = eval_color(shape, x, y, c1, c2)

            dr, dg, db, da = cr, cg, cb, sh_a
            if a > 0.001:
                fm = eval_frost_mask(fmode, x, y)
                if fm > 0.001:
                    # Clean translucent frosted glass slice over punchy color
                    fr = lerp(cr, 255.0, 0.62)
                    fg = lerp(cg, 255.0, 0.62)
                    fb = lerp(cb, 255.0, 0.65)
                    # Crisp rim highlight on frosted glass
                    tl = clamp01(0.55 + (0.48 - x) * 1.1 + (0.48 - y) * 1.1)
                    rim = (1.0 - smoothstep(0.0, 0.007, abs(d))) * tl
                    fr = lerp(fr, 255.0, rim * 0.85)
                    fg = lerp(fg, 255.0, rim * 0.85)
                    fb = lerp(fb, 255.0, rim * 0.85)
                    cr = lerp(cr, fr, fm)
                    cg = lerp(cg, fg, fm)
                    cb = lerp(cb, fb, fm)
                # Subtle top-left bevel highlight across whole silhouette
                tl_all = clamp01(0.45 + (0.46 - x) * 0.9 + (0.46 - y) * 0.9)
                edge = (1.0 - smoothstep(0.0, 0.006, abs(d))) * tl_all * 0.55
                cr = lerp(cr, 255.0, edge)
                cg = lerp(cg, 255.0, edge)
                cb = lerp(cb, 255.0, edge)

                inv_a = 1.0 - a
                oa = a + da * inv_a
                dr = (cr * a + dr * da * inv_a) / oa
                dg = (cg * a + dg * da * inv_a) / oa
                db = (cb * a + db * da * inv_a) / oa
                da = oa

            gr, gg, gb, ga = eval_glyph(shape, x, y)
            if ga > 0.001:
                inv_g = 1.0 - ga
                oa = ga + da * inv_g
                dr = (gr * ga + dr * da * inv_g) / oa
                dg = (gg * ga + dg * da * inv_g) / oa
                db = (gb * ga + db * da * inv_g) / oa
                da = oa

            idx = (py * S + px) * 4
            buf[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            buf[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            buf[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            buf[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

    write_png(os.path.join(DRAWABLE_DIR, f"{dname}.png"), S, S, buf)


def main():
    tasks = [("ic_launcher_pack", "#7C3AED", "#EC4899", "layers_stack", "diag_slice")]
    for _, _, _, dname, c1, c2, shape, fmode in APPS:
        tasks.append((dname, c1, c2, shape, fmode))
    for dname, c1, c2, shape, fmode in EXTRA_DESIGNS:
        tasks.append((dname, c1, c2, shape, fmode))

    if "--chunk" in sys.argv:
        ci = int(sys.argv[sys.argv.index("--chunk") + 1])
        cn = int(sys.argv[sys.argv.index("--chunks") + 1])
        for t in tasks[ci::cn]:
            render_icon(t)
        return

    workers = max(1, min(6, (os.cpu_count() or 2)))
    print(f"Rendering {len(tasks)} Layers-inspired punchy glassmorphic icons using {workers} workers...")
    script = os.path.abspath(__file__)
    procs = [subprocess.Popen([sys.executable, script, "--chunk", str(i), "--chunks", str(workers)]) for i in range(workers)]
    for p in procs:
        if p.wait() != 0:
            raise SystemExit(1)

    appfilter_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    drawable_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <version>4</version>', '    <category title="All" />']
    icon_pack_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <string-array name="icon_pack" translatable="false">']

    for name, pkg, act, dname, _, _, _, _ in APPS:
        appfilter_lines.append(f'    <!-- {name} -->')
        appfilter_lines.append(f'    <item component="ComponentInfo{{{pkg}/{act}}}" drawable="{dname}" />')
        drawable_lines.append(f'    <item drawable="{dname}" />')
        icon_pack_lines.append(f'        <item>{dname}</item>')
    for dname, _, _, _, _ in EXTRA_DESIGNS:
        drawable_lines.append(f'    <item drawable="{dname}" />')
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

    print(f"Done! Generated {len(tasks)} crisp Layers-inspired glassmorphic icons.")


if __name__ == "__main__":
    main()
