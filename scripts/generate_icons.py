#!/usr/bin/env python3
"""
UltraGlassmorphic Android Icon Pack Generator (pure Python, zero dependencies)

Renders studio-quality 512x512px frameless glassmorphic PNG icons matching the
layered frosted-acrylic aesthetic:
  - Distinct custom silhouettes per app category (folder with tab, open envelope
    with letter, overlapping chat bubbles with smooth tails, notched bookmark
    card + backing card, binder-ring calendar, puffy cloud + glowing orb/arrow,
    rounded play triangle, camera body + lens ring, layered gallery peaks,
    curved shield, credit-card wallet, shopping bag with handle, globe/browser,
    search pill + magnifier, 4-point AI sparkle, location pin, remote, user
    silhouette, clock dial, gear/code, gamepad).
  - Real 3-pass separable Gaussian blur for BOTH frosted acrylic color bleed
    and diffused color-matched ambient drop shadows.
  - Crisp 3D rim highlights on the top-left glass edge and high-contrast inner glyphs.
  - Multiprocessing across CPU cores for fast generation.
"""

import math
import multiprocessing
import os
import struct
import zlib

SIZE = 512
BLUR_SIZE = 128  # 1/4 res separable Gaussian blur, bilinearly upsampled to 512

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
    ("Flipkart", "com.flipkart.android", "com.flipkart.android.GoldIconAlias", "ic_flipkart", "#2563EB", "#3B82F6", "bag"),
    ("Recorder", "com.oneplus.soundrecorder", "com.soundrecorder.browsefile.BrowseFile", "ic_recorder", "#EF4444", "#FB7185", "mic"),
    ("IR Remote", "com.oplus.consumerIRApp", "com.oplus.consumerIRApp.navigation.LauncherActivity", "ic_ir_remote", "#0EA5E9", "#3B82F6", "remote"),
    ("Tata 1mg", "com.aranoah.healthkart.plus", "com.aranoah.healthkart.plus.startup.splash.SplashActivity", "ic_tata_1mg", "#F97316", "#EF4444", "shield_cross"),
    ("Uber", "com.ubercab", "com.ubercab.presidio.app.core.root.RootActivity", "ic_uber", "#1E293B", "#475569", "map_pin"),
    ("Ultra Player", "com.sauravultra.ultramx", "com.sauravultra.ultramx.ui.MainActivity", "ic_ultra_player", "#8B5CF6", "#EC4899", "play"),
    ("YouTube Morphe", "app.morphe.android.youtube", "app.morphe.android.youtube.morphe_black_1", "ic_youtube_morphe", "#EF4444", "#DC2626", "play"),
    ("YT Studio", "com.google.android.apps.youtube.creator", "com.google.android.apps.youtube.creator.main.MainActivity", "ic_yt_studio", "#EF4444", "#F97316", "play"),
    ("exteraGram", "com.exteragram.messenger", "com.exteragram.messenger.DefaultIcon", "ic_exteragram", "#0EA5E9", "#2563EB", "chat_plane"),
    ("MiXplorer", "com.mixplorer", "com.mixplorer.activities.BrowseActivity", "ic_mixplorer", "#F59E0B", "#EA580C", "folder"),
    ("Secure VPN", "com.fast.free.unblock.secure.vpn", "com.signallab.secure.activity.SplashActivity", "ic_secure_vpn", "#10B981", "#22C55E", "shield_check"),
    ("Instagram", "com.instagram.android", "com.instagram.android.activity.MainTabActivity", "ic_instagram", "#EC4899", "#F59E0B", "camera_insta"),
    ("Alchemicon Pack", "com.kaanelloed.iconerationiconpack", "com.kaanelloed.iconerationiconpack.MainActivity", "ic_alchemicon", "#8B5CF6", "#6366F1", "bookmark_plus"),
    ("Amazon", "in.amazon.mShop.android.shopping", "com.amazon.mShop.home.HomeActivity", "ic_amazon", "#F59E0B", "#F97316", "bag"),
    ("Edge", "com.microsoft.emmx", "com.microsoft.ruby.Main", "ic_edge", "#0EA5E9", "#10B981", "browser"),
    ("LinkedIn", "com.linkedin.android", "com.linkedin.android.authenticator.LaunchActivityDefault", "ic_linkedin", "#0284C7", "#2563EB", "contacts"),
    ("YT Music Morphe", "app.morphe.android.apps.youtube.music", "app.morphe.android.apps.youtube.music.morphe_black_1", "ic_yt_music_morphe", "#EF4444", "#EC4899", "music_disc"),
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
    ("GitHub", "com.github.android", "com.github.android.main.MainActivity", "ic_github", "#334155", "#6366F1", "code"),
    ("Antigravity", "com.agy", "com.agy.ui.launcher.LauncherDarkActivity", "ic_antigravity", "#6366F1", "#06B6D4", "ai"),
    ("Google Opinion Rewards", "com.google.android.apps.paidtasks", "com.google.android.apps.paidtasks.activity.LaunchActivity", "ic_opinion_rewards", "#3B82F6", "#10B981", "wallet"),
    ("Company Portal", "com.microsoft.windowsintune.companyportal", "com.microsoft.windowsintune.companyportal.views.SplashActivity", "ic_company_portal", "#0284C7", "#6366F1", "shield_check"),
    ("iMobile", "com.csam.icici.bank.imobile", "com.icici.v3.activation.presentation.welcome.activity.WelcomeActivity", "ic_imobile", "#F97316", "#DC2626", "wallet"),
    ("OSee", "com.coloros.ocrscanner", "com.oplus.scanner.ui.main.CameraActivity", "ic_osee", "#0EA5E9", "#6366F1", "search"),
    ("ChatGPT", "com.openai.chatgpt", "com.openai.chatgpt.MainActivity", "ic_chatgpt", "#10B981", "#06B6D4", "ai"),
    ("Drive", "com.google.android.apps.docs", "com.google.android.apps.docs.app.NewMainProxyActivity", "ic_drive", "#3B82F6", "#22C55E", "cloud_up"),
    ("Mobilism", "demigos.com.mobilism", "demigos.com.mobilism.UI.SplashActivity", "ic_mobilism", "#2563EB", "#4F46E5", "cloud_dl"),
    ("Layers", "com.sreerag.layers", "com.sreerag.layers.MainActivity", "ic_layers", "#8B5CF6", "#EC4899", "bookmark_plus"),
    ("Package Names", "com.csdroid.pkg", "com.csdroid.pkg.MainActivity", "ic_package_names", "#10B981", "#3B82F6", "code"),
    ("Reddit", "com.reddit.frontpage", "launcher.default", "ic_reddit", "#F97316", "#EF4444", "chat_dots"),
    ("Authenticator", "com.azure.authenticator", "com.azure.authenticator.ui.LaunchActivity", "ic_authenticator", "#0284C7", "#2563EB", "shield_check"),
    ("JioMart", "com.jpl.jiomart", "com.jpl.jiomart.MainActivityDefault", "ic_jiomart", "#EF4444", "#2563EB", "bag"),
    ("Zoom", "us.zoom.videomeetings", "com.zipow.videobox.LauncherActivity", "ic_zoom", "#2563EB", "#38BDF8", "play"),
    ("MediBuddy", "in.medibuddy", "in.medibuddy.ui.splash.SplashActivity", "ic_medibuddy", "#0EA5E9", "#10B981", "shield_cross"),
    ("Tips", "com.oplus.tips", "com.oplus.tips.activity.MainActivity", "ic_tips", "#F59E0B", "#FBBF24", "bookmark_plus"),
    ("Display & Font Tuner", "com.sauravultra.displaytuner", "com.sauravultra.displaytuner.MainActivity", "ic_display_tuner", "#6366F1", "#EC4899", "settings"),
    ("MovieBox", "com.community.oneroom", "com.transsion.subroom.activity.SplashActivity", "ic_moviebox", "#EF4444", "#8B5CF6", "play"),
    ("SmartQ", "com.thesmartq.smartq", "com.thesmartq.compass.DefaultMainActivityAlias", "ic_smartq", "#F97316", "#F59E0B", "bag"),
    ("BHIM", "in.org.npci.upiapp", "in.org.npci.upiapp.HomeActivity", "ic_bhim", "#F97316", "#10B981", "wallet"),
    ("Mi Fitness", "com.xiaomi.wearable", "com.xiaomi.fitness.login.SplashActivity", "ic_mi_fitness", "#F97316", "#FB7185", "clock"),
    ("Firefox", "org.mozilla.firefox", "org.mozilla.firefox.App", "ic_firefox", "#F97316", "#EC4899", "browser"),
    ("BitChord", "com.music.bitchord", "com.music.bitchord.LauncherDefault", "ic_bitchord", "#8B5CF6", "#3B82F6", "music_disc"),
    ("KineMaster", "com.nexstreaming.app.kinemasterfree", "com.kinemaster.app.screen.splash.SplashActivity", "ic_kinemaster", "#EF4444", "#F97316", "play"),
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
    ("MX Player Pro", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer.pro.ActivityMediaList", "ic_mx_player_pro", "#2563EB", "#06B6D4", "play"),
    ("Contacts", "com.android.contacts", "com.android.contacts.PeopleActivityAlias", "ic_contacts", "#4F46E5", "#6366F1", "contacts"),
    ("Clone Phone", "com.oneplus.backuprestore", "com.oplus.phoneclone.PhoneCloneMainActivity", "ic_clone_phone", "#10B981", "#06B6D4", "contacts"),
    ("Theme Store", "com.oplus.themestore", "com.nearme.themespace.activities.ThemeActivity", "ic_theme_store", "#EC4899", "#F59E0B", "bookmark_plus"),
    ("Clock", "com.oneplus.deskclock", "com.oplus.alarmclock.AlarmClock", "ic_clock", "#3B82F6", "#0EA5E9", "clock"),
    ("Gemini", "com.google.android.apps.bard", "com.google.android.apps.bard.shellapp.BardEntryPointActivity", "ic_gemini", "#3B82F6", "#A855F7", "ai"),
    ("GPay", "com.google.android.apps.nbu.paisa.user", "com.google.nbu.paisa.flutter.gpay.app.LauncherActivity", "ic_gpay", "#3B82F6", "#22C55E", "wallet"),
    ("Maps", "com.google.android.apps.maps", "com.google.android.maps.MapsActivity", "ic_maps", "#22C55E", "#3B82F6", "map_pin"),
    ("Messages", "com.google.android.apps.messaging", "com.google.android.apps.messaging.ui.ConversationListActivity", "ic_messages", "#A855F7", "#EC4899", "chat_dots"),
    ("Google", "com.google.android.googlequicksearchbox", "com.google.android.googlequicksearchbox.SearchActivity", "ic_google", "#2563EB", "#38BDF8", "search"),
    ("Lens", "com.google.ar.lens", "com.google.vr.apps.ornament.app.lens.LensLauncherActivity", "ic_lens", "#3B82F6", "#F59E0B", "camera"),
    ("Settings", "com.android.settings", "com.android.settings.Settings", "ic_settings", "#475569", "#3B82F6", "settings"),
    ("Chrome", "com.android.chrome", "com.google.android.apps.chrome.Main", "ic_chrome", "#EF4444", "#22C55E", "browser"),
    ("Google Contacts", "com.google.android.contacts", "com.android.contacts.activities.PeopleActivity", "ic_google_contacts", "#3B82F6", "#6366F1", "contacts"),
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
    if e1 == e0:
        return 0.0 if x < e0 else 1.0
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
# Signed Distance Functions (normalized to [0, 1] x [0, 1])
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
    if h < 0.0:
        h = 0.0
    elif h > 1.0:
        h = 1.0
    return math.hypot(pax - bax * h, pay - bay * h)


def sd_tri_eq(px, py, ax, ay, bx, by, cx, cy):
    """Exact signed distance to triangle (ax,ay)-(bx,by)-(cx,cy), negative inside."""
    d1 = sd_seg(px, py, ax, ay, bx, by)
    d2 = sd_seg(px, py, bx, by, cx, cy)
    d3 = sd_seg(px, py, cx, cy, ax, ay)
    d = min(d1, d2, d3)
    # Cross products for inside test
    s1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
    s2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
    s3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
    has_neg = (s1 < 0) or (s2 < 0) or (s3 < 0)
    has_pos = (s1 > 0) or (s2 > 0) or (s3 > 0)
    inside = not (has_neg and has_pos)
    return -d if inside else d


def sd_cloud(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    c1 = sd_circle(lx, ly, -0.34, 0.14, 0.34)
    c2 = sd_circle(lx, ly, 0.34, 0.17, 0.31)
    c3 = sd_circle(lx, ly, -0.02, -0.14, 0.38)
    base = sd_rbox(lx, ly, 0.0, 0.24, 0.44, 0.22, 0.14)
    return smin(smin(c1, c2, 0.08), smin(c3, base, 0.10), 0.08) * s


def sd_folder_back(x, y):
    # Vibrant folder body with smooth top-left tab
    body = sd_rbox(x, y, 0.50, 0.52, 0.35, 0.26, 0.085)
    tab = sd_rbox(x, y, 0.31, 0.25, 0.15, 0.09, 0.055)
    # Smoothly flare tab into body
    return smin(body, tab, 0.045)


def sd_folder_front(x, y):
    # Slightly shorter frosted front pocket (matches reference bottom-middle)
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
    # Smooth heraldic shield with curved top and rounded point
    if ly < 0.0:
        d = sd_rbox(lx, ly, 0.0, 0.05, 0.66, 0.66, 0.20)
    else:
        # Taper smoothly toward bottom point
        width = 0.66 * (1.0 - smoothstep(0.0, 0.92, ly) * 0.88)
        d = abs(lx) - width
        d = max(d, ly - 0.76)
        # Round tip gently
        if ly > 0.62:
            d = smin(d, sd_circle(lx, ly, 0.0, 0.60, 0.16), 0.05)
    # Clip gently at top
    top_arch = -ly - 0.64 + (lx * lx) * 0.18
    return max(d, top_arch) * s


def sd_bookmark_notch(x, y, cx, cy, hw, hh, r):
    # Rounded card with smooth curved notch cut from bottom (reference bottom-right)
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


# ---------------------------------------------------------------------------
# Fast Separable Gaussian Blur (3-pass running-sum box blur on float RGBA)
# ---------------------------------------------------------------------------
def _box_blur_h(src, dst, w, h, r):
    inv = 1.0 / (2 * r + 1)
    for y in range(h):
        row = y * w * 4
        # Init accumulator with clamped left edge
        sr = src[row] * (r + 1)
        sg = src[row + 1] * (r + 1)
        sb = src[row + 2] * (r + 1)
        sa = src[row + 3] * (r + 1)
        for i in range(1, r + 1):
            idx = row + (i if i < w else w - 1) * 4
            sr += src[idx]
            sg += src[idx + 1]
            sb += src[idx + 2]
            sa += src[idx + 3]
        for x in range(w):
            o = row + x * 4
            dst[o] = sr * inv
            dst[o + 1] = sg * inv
            dst[o + 2] = sb * inv
            dst[o + 3] = sa * inv
            # Slide window
            lx = x - r
            rx = x + r + 1
            li = row + (lx if lx > 0 else 0) * 4
            ri = row + (rx if rx < w else w - 1) * 4
            sr += src[ri] - src[li]
            sg += src[ri + 1] - src[li + 1]
            sb += src[ri + 2] - src[li + 2]
            sa += src[ri + 3] - src[li + 3]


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
            sr += src[idx]
            sg += src[idx + 1]
            sb += src[idx + 2]
            sa += src[idx + 3]
        for y in range(h):
            o = y * stride + col
            dst[o] = sr * inv
            dst[o + 1] = sg * inv
            dst[o + 2] = sb * inv
            dst[o + 3] = sa * inv
            ly = y - r
            ry = y + r + 1
            li = (ly if ly > 0 else 0) * stride + col
            ri = (ry if ry < h else h - 1) * stride + col
            sr += src[ri] - src[li]
            sg += src[ri + 1] - src[li + 1]
            sb += src[ri + 2] - src[li + 2]
            sa += src[ri + 3] - src[li + 3]


def gaussian_blur_rgba(buf, w, h, r, passes=2):
    """In-place premultiplied RGBA Gaussian blur approximation."""
    n = w * h * 4
    # Premultiply alpha for halo-free blurring
    pre = [0.0] * n
    for i in range(0, n, 4):
        a = buf[i + 3]
        pre[i] = buf[i] * a
        pre[i + 1] = buf[i + 1] * a
        pre[i + 2] = buf[i + 2] * a
        pre[i + 3] = a
    tmp = [0.0] * n
    for _ in range(passes):
        _box_blur_h(pre, tmp, w, h, r)
        _box_blur_v(tmp, pre, w, h, r)
    # Unpremultiply safely
    for i in range(0, n, 4):
        a = pre[i + 3]
        if a > 1e-4:
            inv_a = 1.0 / a
            pre[i] *= inv_a
            pre[i + 1] *= inv_a
            pre[i + 2] *= inv_a
        else:
            pre[i] = pre[i + 1] = pre[i + 2] = 0.0
    return pre


def sample_bilinear(buf, w, h, x, y):
    fx = x * (w - 1)
    fy = y * (h - 1)
    x0 = int(fx)
    y0 = int(fy)
    if x0 < 0: x0 = 0
    elif x0 >= w - 1: x0 = w - 2
    if y0 < 0: y0 = 0
    elif y0 >= h - 1: y0 = h - 2
    tx = fx - x0
    ty = fy - y0
    i00 = (y0 * w + x0) * 4
    i10 = i00 + 4
    i01 = i00 + w * 4
    i11 = i01 + 4
    itx = 1.0 - tx
    ity = 1.0 - ty
    w00 = itx * ity
    w10 = tx * ity
    w01 = itx * ty
    w11 = tx * ty
    return (
        buf[i00] * w00 + buf[i10] * w10 + buf[i01] * w01 + buf[i11] * w11,
        buf[i00 + 1] * w00 + buf[i10 + 1] * w10 + buf[i01 + 1] * w01 + buf[i11 + 1] * w11,
        buf[i00 + 2] * w00 + buf[i10 + 2] * w10 + buf[i01 + 2] * w01 + buf[i11 + 2] * w11,
        buf[i00 + 3] * w00 + buf[i10 + 3] * w10 + buf[i01 + 3] * w01 + buf[i11 + 3] * w11,
    )


def blend_over(dr, dg, db, da, sr, sg, sb, sa):
    """Standard Porter-Duff src-over compositing."""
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
# Archetype Layer Evaluators
# Returns:
#   back(x, y, c1, c2) -> (r, g, b, a)   saturated back layer
#   front_sd(x, y)     -> float          SDF of frosted acrylic front layer (optional None)
#   front_tint(x, y, c1, c2) -> (white_mix, alpha_base, tint_rgb)
#   glyph(x, y, c1, c2) -> (r, g, b, a)  crisp detail layer on top of glass
#   extra_back(x, y, c1, c2) -> (r, g, b, a)  sharp accent placed between blur and front (optional)
# ---------------------------------------------------------------------------
AA = 0.0042  # Crisp anti-aliasing feather at 512px


def eval_back_layer(arch, x, y, c1, c2):
    r, g, b = grad_rgb(c1, c2, (x + y) * 0.5)
    if arch == "folder":
        d = sd_folder_back(x, y)
        a = 1.0 - smoothstep(-AA, AA, d)
        # Slightly brighter blue/amber top edge
        br, bg, bb = grad_rgb(c2, c1, smoothstep(0.18, 0.56, y))
        return br, bg, bb, a
    elif arch == "mail":
        # Vibrant rounded letter card rising out of the envelope (reference top-right!)
        d = sd_rbox(x, y, 0.50, 0.39, 0.25, 0.24, 0.07)
        a = 1.0 - smoothstep(-AA, AA, d)
        br, bg, bb = grad_rgb(c1, c2, smoothstep(0.18, 0.60, y))
        return br, bg, bb, a
    elif arch in ("chat_dots", "chat_wa", "chat_plane", "chat_fb"):
        d = sd_chat_bubble(x, y, 0.40, 0.41, 0.24, 0.19, 0.095, tail_right=False)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch in ("bookmark_plus", "bookmark_lines"):
        d = sd_rbox(x, y, 0.60, 0.40, 0.23, 0.23, 0.075)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "calendar":
        # Tall vibrant calendar body
        d = sd_rbox(x, y, 0.50, 0.49, 0.29, 0.30, 0.095)
        a = 1.0 - smoothstep(-AA, AA, d)
        br, bg, bb = grad_rgb(c1, c2, smoothstep(0.20, 0.55, x))
        return br, bg, bb, a
    elif arch in ("cloud_dl", "cloud_up"):
        # Glowing vibrant sun/orb peeking behind the right side of cloud (reference top-left!)
        d = sd_circle(x, y, 0.62, 0.37, 0.20)
        a = 1.0 - smoothstep(-AA, AA, d)
        br, bg, bb = grad_rgb(c2, c1, smoothstep(0.20, 0.54, y))
        return br, bg, bb, a
    elif arch == "play":
        # Smooth rounded play triangle offset top-right
        d = sd_tri_eq(x, y, 0.36, 0.20, 0.36, 0.72, 0.84, 0.46) - 0.065
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "music_disc":
        d = sd_circle(x, y, 0.60, 0.42, 0.26)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch in ("camera", "camera_insta"):
        # Vibrant rounded camera body + top flash bump
        body = sd_rbox(x, y, 0.50, 0.46, 0.33, 0.24, 0.10)
        bump = sd_rbox(x, y, 0.40, 0.22, 0.10, 0.06, 0.03)
        d = smin(body, bump, 0.03)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "gallery":
        # Vibrant sky card + sun peeking behind frosted mountain peaks
        card = sd_rbox(x, y, 0.50, 0.45, 0.33, 0.26, 0.085)
        a = 1.0 - smoothstep(-AA, AA, card)
        br, bg, bb = grad_rgb(c1, c2, smoothstep(0.20, 0.70, x))
        # Warm glowing sun dot inside upper-left sky
        ds = sd_circle(x, y, 0.35, 0.36, 0.075)
        sa = 1.0 - smoothstep(-AA, AA, ds)
        if sa > 0.001:
            br, bg, bb, _ = blend_over(br, bg, bb, 1.0, 255.0, 212.0, 62.0, sa)
        return br, bg, bb, a
    elif arch in ("shield_check", "shield_cross"):
        d = sd_shield(x, y, 0.57, 0.44, 0.36)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "wallet":
        d = sd_rbox(x, y, 0.58, 0.40, 0.30, 0.20, 0.07)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "bag":
        # Shopping bag body + handle arch
        body = sd_rbox(x, y, 0.55, 0.52, 0.27, 0.25, 0.075)
        handle = abs(sd_circle(x, y, 0.55, 0.28, 0.13)) - 0.026
        if y > 0.30:
            handle = 1.0
        d = min(body, handle)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "browser":
        d = sd_circle(x, y, 0.58, 0.42, 0.28)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "search":
        # Vibrant magnifier ring + angled handle (matches Pinterest reference search!)
        ring = abs(sd_circle(x, y, 0.58, 0.39, 0.175)) - 0.044
        handle = sd_seg(x, y, 0.70, 0.51, 0.84, 0.65) - 0.044
        d = min(ring, handle)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "ai":
        d = sd_circle(x, y, 0.57, 0.44, 0.27)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "map_pin":
        d = sd_rbox(x, y, 0.55, 0.52, 0.30, 0.25, 0.08)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "remote":
        d = sd_rbox(x, y, 0.58, 0.46, 0.19, 0.33, 0.12)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "contacts":
        # Vibrant rounded contact card offset right (matches reference contacts!)
        d = sd_rbox(x, y, 0.58, 0.48, 0.27, 0.24, 0.075)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "clock":
        d = sd_circle(x, y, 0.58, 0.43, 0.27)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "mic":
        cap = sd_rbox(x, y, 0.58, 0.38, 0.14, 0.22, 0.13)
        a = 1.0 - smoothstep(-AA, AA, cap)
        return r, g, b, a
    elif arch in ("settings", "code"):
        d = sd_rbox(x, y, 0.58, 0.43, 0.26, 0.26, 0.09)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    elif arch == "game":
        d = sd_rbox(x, y, 0.57, 0.44, 0.31, 0.21, 0.14)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a
    else:
        d = sd_rbox(x, y, 0.57, 0.44, 0.27, 0.27, 0.10)
        a = 1.0 - smoothstep(-AA, AA, d)
        return r, g, b, a


def eval_back_accent(arch, x, y, c1, c2):
    """Crisp white lines drawn on the letter/contact card BEFORE frosted glass overlaps it."""
    if arch == "mail":
        # Crisp white lines on the vibrant pink/blue letter peeking out of the envelope
        a = 0.0
        for i, ly in enumerate((0.26, 0.325, 0.39, 0.455)):
            hw = 0.135 if i < 3 else 0.085
            d = sd_rbox(x, y, 0.365 + hw, ly, hw, 0.015, 0.014)
            a = max(a, 1.0 - smoothstep(-AA, AA, d))
        return 255.0, 255.0, 255.0, a * 0.92
    elif arch == "contacts":
        a = 0.0
        for i, ly in enumerate((0.40, 0.47, 0.54)):
            hw = 0.095 if i < 2 else 0.06
            d = sd_rbox(x, y, 0.59 + hw, ly, hw, 0.014, 0.013)
            a = max(a, 1.0 - smoothstep(-AA, AA, d))
        return 255.0, 255.0, 255.0, a * 0.90
    elif arch == "calendar":
        # Two crisp frosted binder rings peeking at top of calendar
        r1 = sd_rbox(x, y, 0.36, 0.20, 0.032, 0.075, 0.03)
        r2 = sd_rbox(x, y, 0.64, 0.20, 0.032, 0.075, 0.03)
        a = 1.0 - smoothstep(-AA, AA, min(r1, r2))
        return 248.0, 250.0, 255.0, a * 0.96
    return 0.0, 0.0, 0.0, 0.0


def eval_front_sd(arch, x, y):
    if arch == "folder":
        return sd_folder_front(x, y)
    elif arch == "mail":
        # Open frosted envelope front pocket with crisp V-dip top edge (reference top-right!)
        box = sd_rbox(x, y, 0.50, 0.62, 0.36, 0.21, 0.075)
        # V-dip cutout opening at top center
        dip_y = 0.46 + max(0.0, (0.28 - abs(x - 0.50)) * 0.42)
        if y < dip_y:
            return max(box, dip_y - y)
        return box
    elif arch in ("chat_dots", "chat_wa", "chat_plane", "chat_fb"):
        return sd_chat_bubble(x, y, 0.56, 0.57, 0.27, 0.21, 0.10, tail_right=True)
    elif arch in ("bookmark_plus", "bookmark_lines"):
        return sd_bookmark_notch(x, y, 0.41, 0.55, 0.23, 0.27, 0.075)
    elif arch == "calendar":
        # Lower frosted white calendar sheet overlapping the vibrant top band
        return sd_rbox(x, y, 0.50, 0.60, 0.29, 0.23, 0.085)
    elif arch in ("cloud_dl", "cloud_up"):
        return sd_cloud(x, y, 0.44, 0.56, 0.42)
    elif arch == "play":
        return sd_tri_eq(x, y, 0.26, 0.26, 0.26, 0.80, 0.75, 0.53) - 0.068
    elif arch == "music_disc":
        return sd_circle(x, y, 0.42, 0.58, 0.27)
    elif arch in ("camera", "camera_insta"):
        return sd_circle(x, y, 0.50, 0.53, 0.22)
    elif arch == "gallery":
        # Smooth layered frosted mountain peaks sitting inside the bottom of the card
        card = sd_rbox(x, y, 0.50, 0.53, 0.33, 0.24, 0.085)
        peak1 = (y - (0.68 - max(0.0, 0.26 - abs(x - 0.38)) * 0.85))
        peak2 = (y - (0.66 - max(0.0, 0.28 - abs(x - 0.66)) * 0.95))
        peaks = min(peak1, peak2)
        return max(card, -peaks)
    elif arch in ("shield_check", "shield_cross"):
        return sd_shield(x, y, 0.44, 0.56, 0.36)
    elif arch == "wallet":
        return sd_rbox(x, y, 0.42, 0.58, 0.30, 0.20, 0.075)
    elif arch == "bag":
        return sd_rbox(x, y, 0.43, 0.61, 0.27, 0.22, 0.08)
    elif arch == "browser":
        return sd_circle(x, y, 0.43, 0.57, 0.28)
    elif arch == "search":
        # Frosted horizontal search bar overlapping the magnifier ring (reference!)
        return sd_rbox(x, y, 0.42, 0.58, 0.27, 0.135, 0.10)
    elif arch == "ai":
        # Smooth frosted 4-point sparkle
        lx, ly = (x - 0.44) / 0.32, (y - 0.56) / 0.32
        return (abs(lx) ** 0.58 + abs(ly) ** 0.58 - 0.96) * 0.24
    elif arch == "map_pin":
        return sd_teardrop_pin(x, y, 0.45, 0.53, 0.34)
    elif arch == "remote":
        return sd_rbox(x, y, 0.43, 0.55, 0.19, 0.31, 0.12)
    elif arch == "contacts":
        # Frosted user silhouette (head + shoulders) overlapping left edge of card
        head = sd_circle(x, y, 0.34, 0.40, 0.125)
        shoulders = sd_rbox(x, y, 0.34, 0.67, 0.20, 0.145, 0.13)
        return smin(head, shoulders, 0.03)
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
    """Crisp minimalist glyphs drawn directly on top of the frosted glass surface."""
    r, g, b = 255.0, 255.0, 255.0
    a = 0.0

    if arch == "chat_dots":
        for dx in (0.45, 0.56, 0.67):
            d = sd_circle(x, y, dx, 0.57, 0.032)
            a = max(a, 1.0 - smoothstep(-AA, AA, d))
    elif arch == "chat_wa":
        # Seamless smooth rounded phone handset curve inside frosted bubble
        cx, cy = 0.56, 0.57
        # Arc center shifted top-right; angular clip to lower-left quadrant
        dx, dy = x - (cx + 0.045), y - (cy - 0.045)
        ang = math.atan2(dy, dx)
        # Clamp angle to [1.72, 2.98] radians (lower-left arc) for smooth rounded caps
        a_clamped = 1.72 if ang < 1.72 else (2.98 if ang > 2.98 else ang)
        px = (cx + 0.045) + math.cos(a_clamped) * 0.115
        py = (cy - 0.045) + math.sin(a_clamped) * 0.115
        d_arc = math.hypot(x - px, y - py) - 0.028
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
            d = sd_rbox(x, y, 0.315 + hw, ly, hw, 0.018, 0.016)
            a = max(a, 1.0 - smoothstep(-AA, AA, d))
    elif arch == "calendar":
        # High-contrast dark-slate minimal date block inside frosted sheet
        r, g, b = 30.0, 41.0, 59.0
        # Top day bar (tinted accent)
        bar = sd_rbox(x, y, 0.50, 0.49, 0.075, 0.018, 0.014)
        ab = 1.0 - smoothstep(-AA, AA, bar)
        # Bold "8" figure (two stacked rings)
        top_o = abs(sd_circle(x, y, 0.50, 0.605, 0.044)) - 0.016
        bot_o = abs(sd_circle(x, y, 0.50, 0.695, 0.050)) - 0.017
        an = 1.0 - smoothstep(-AA, AA, min(top_o, bot_o))
        if ab > an:
            return c1[0], c1[1], c1[2], ab * 0.92
        return r, g, b, an * 0.92
    elif arch == "cloud_dl":
        # Clean downward arrow in vibrant color below cloud
        stem = sd_rbox(x, y, 0.46, 0.64, 0.022, 0.075, 0.016)
        head = sd_tri_eq(x, y, 0.36, 0.68, 0.56, 0.68, 0.46, 0.80) - 0.014
        a = 1.0 - smoothstep(-AA, AA, min(stem, head))
        return c1[0], c1[1], c1[2], a * 0.95
    elif arch == "cloud_up":
        stem = sd_rbox(x, y, 0.46, 0.68, 0.022, 0.070, 0.016)
        head = sd_tri_eq(x, y, 0.36, 0.64, 0.56, 0.64, 0.46, 0.52) - 0.014
        a = 1.0 - smoothstep(-AA, AA, min(stem, head))
        return c1[0], c1[1], c1[2], a * 0.95
    elif arch == "play":
        d = sd_tri_eq(x, y, 0.36, 0.42, 0.36, 0.64, 0.56, 0.53) - 0.022
        a = 1.0 - smoothstep(-AA, AA, d)
    elif arch == "music_disc":
        # Minimalist beamed note
        n1 = sd_circle(x, y, 0.36, 0.64, 0.044)
        n2 = sd_circle(x, y, 0.48, 0.61, 0.044)
        s1 = sd_rbox(x, y, 0.394, 0.55, 0.013, 0.09, 0.008)
        s2 = sd_rbox(x, y, 0.514, 0.52, 0.013, 0.09, 0.008)
        bm = sd_rbox(x, y, 0.454, 0.445, 0.072, 0.022, 0.012)
        a = 1.0 - smoothstep(-AA, AA, min(n1, n2, s1, s2, bm))
    elif arch in ("camera", "camera_insta"):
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
        # Sleek card stripe + chip dot
        stripe = sd_rbox(x, y, 0.42, 0.52, 0.23, 0.022, 0.014)
        chip = sd_rbox(x, y, 0.27, 0.63, 0.055, 0.036, 0.016)
        a = 1.0 - smoothstep(-AA, AA, min(stripe, chip))
    elif arch == "bag":
        # Crisp tag dot + smile curve
        d1 = sd_circle(x, y, 0.36, 0.55, 0.026)
        d2 = sd_circle(x, y, 0.50, 0.55, 0.026)
        bar = sd_rbox(x, y, 0.43, 0.65, 0.10, 0.018, 0.014)
        a = 1.0 - smoothstep(-AA, AA, min(d1, d2, bar))
    elif arch == "browser":
        ring = abs(sd_circle(x, y, 0.43, 0.57, 0.155)) - 0.020
        eq = sd_rbox(x, y, 0.43, 0.57, 0.15, 0.016, 0.010)
        mer = sd_rbox(x, y, 0.43, 0.57, 0.016, 0.15, 0.010)
        a = 1.0 - smoothstep(-AA, AA, min(ring, eq, mer))
    elif arch == "search":
        # 3 subtle dots inside the frosted search bar (reference!)
        for dx in (0.31, 0.42, 0.53):
            d = sd_circle(x, y, dx, 0.58, 0.024)
            a = max(a, 1.0 - smoothstep(-AA, AA, d))
        return c1[0], c1[1], c1[2], a * 0.78
    elif arch == "clock":
        ring = abs(sd_circle(x, y, 0.43, 0.57, 0.165)) - 0.020
        h1 = sd_seg(x, y, 0.43, 0.57, 0.43, 0.47) - 0.020
        h2 = sd_seg(x, y, 0.43, 0.57, 0.51, 0.57) - 0.020
        a = 1.0 - smoothstep(-AA, AA, min(ring, h1, h2))
    elif arch == "map_pin":
        hole = sd_circle(x, y, 0.45, 0.47, 0.072)
        a = 1.0 - smoothstep(-AA, AA, hole)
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
        # D-pad + 2 action dots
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
    idat = zlib.compress(bytes(raw), level=6)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", ihdr))
        f.write(chunk(b"IDAT", idat))
        f.write(chunk(b"IEND", b""))


# ---------------------------------------------------------------------------
# Main Per-Icon Renderer
# ---------------------------------------------------------------------------
def render_icon(task):
    dname, c1_hex, c2_hex, arch = task
    c1 = hex_to_rgb(c1_hex)
    c2 = hex_to_rgb(c2_hex)
    out_path = os.path.join(DRAWABLE_DIR, f"{dname}.png")

    # 1. Render back layer at BLUR_SIZE x BLUR_SIZE for real Gaussian blur
    bw = BLUR_SIZE
    bh = BLUR_SIZE
    back_lo = [0.0] * (bw * bh * 4)
    for py in range(bh):
        y = (py + 0.5) / bh
        for px in range(bw):
            x = (px + 0.5) / bw
            r, g, b, a = eval_back_layer(arch, x, y, c1, c2)
            # Composite crisp back accents (lines on letter/contact card)
            ar, ag, ab, aa = eval_back_accent(arch, x, y, c1, c2)
            if aa > 0.001:
                r, g, b, a = blend_over(r, g, b, a, ar, ag, ab, aa)
            i = (py * bw + px) * 4
            back_lo[i] = r
            back_lo[i + 1] = g
            back_lo[i + 2] = b
            back_lo[i + 3] = a

    # Soft diffused glow behind frosted glass (real Gaussian blur!)
    blur_frost = gaussian_blur_rgba(back_lo, bw, bh, r=9, passes=2)
    # Wider colored ambient shadow under entire icon
    blur_shadow = gaussian_blur_rgba(back_lo, bw, bh, r=12, passes=2)

    # 2. Composite crisp 512x512 RGBA output
    S = SIZE
    buf = bytearray(S * S * 4)

    for py in range(S):
        y = (py + 0.5) / S
        # Subtle vertical milkiness gradient (more translucent top, milkier bottom)
        frost_fade = smoothstep(0.32, 0.86, y)
        # Slightly shifted shadow sampling (light from top-left)
        sy = y - 0.045
        for px in range(S):
            x = (px + 0.5) / S
            sx = x - 0.015

            # Layer A: Soft color-matched ambient drop shadow
            shr, shg, shb, sha = sample_bilinear(blur_shadow, bw, bh, sx, sy)
            # Gentle warm/tinted ambient glow beneath icon
            dr, dg, db, da = shr, shg, shb, sha * 0.36

            # Layer B: Crisp saturated gradient backplate + back accents
            br, bg, bb, ba = eval_back_layer(arch, x, y, c1, c2)
            if ba > 0.001:
                ar, ag, ab, aa = eval_back_accent(arch, x, y, c1, c2)
                if aa > 0.001:
                    br, bg, bb, ba = blend_over(br, bg, bb, ba, ar, ag, ab, aa)
                dr, dg, db, da = blend_over(dr, dg, db, da, br, bg, bb, ba)

            # Layer C: Frosted translucent acrylic front layer
            df = eval_front_sd(arch, x, y)
            fa = 1.0 - smoothstep(-AA, AA, df)
            if fa > 0.001:
                # Real Gaussian-blurred backplate bleeding through the glass!
                bfr, bfg, bfb, bfa = sample_bilinear(blur_frost, bw, bh, x, y)

                # Blend blurred backplate over soft icy white base
                ice_r = lerp(244.0, bfr, bfa * 0.90)
                ice_g = lerp(247.0, bfg, bfa * 0.90)
                ice_b = lerp(255.0, bfb, bfa * 0.90)

                # Reference-matched frosting: vibrant bleed near overlap, milky white toward edges/bottom
                if arch == "calendar":
                    milk = 0.72 + frost_fade * 0.24 - bfa * 0.14
                    glass_alpha = 0.90 + frost_fade * 0.08
                elif arch == "folder":
                    milk = 0.22 + frost_fade * 0.62
                    glass_alpha = 0.80 + (1.0 - frost_fade) * 0.14
                elif arch == "mail":
                    milk = 0.32 + frost_fade * 0.38
                    glass_alpha = 0.70 + bfa * 0.16
                elif arch == "cloud_dl" or arch == "cloud_up":
                    milk = 0.42 + frost_fade * 0.44 - bfa * 0.20
                    glass_alpha = 0.78 + frost_fade * 0.16
                else:
                    milk = 0.34 + frost_fade * 0.42 - bfa * 0.16
                    glass_alpha = 0.74 + frost_fade * 0.16 + bfa * 0.06
                milk = clamp01(milk)
                glass_alpha = clamp01(glass_alpha)

                fr = lerp(ice_r, 255.0, milk)
                fg = lerp(ice_g, 255.0, milk)
                fb = lerp(ice_b, 255.0, milk)

                # Crisp ~1.5px top-left specular bevel rim (3D acrylic edge!)
                tl_bias = clamp01(0.55 + (0.48 - x) * 1.1 + (0.48 - y) * 1.1)
                rim = (1.0 - smoothstep(0.0, 0.0055, abs(df))) * tl_bias
                fr = lerp(fr, 255.0, rim * 0.88)
                fg = lerp(fg, 255.0, rim * 0.88)
                fb = lerp(fb, 255.0, rim * 0.88)

                # Subtle inner sheen gradient near bottom-right rim for depth
                br_bias = clamp01((x - 0.50) * 0.9 + (y - 0.50) * 0.9)
                inner_edge = (1.0 - smoothstep(0.0, 0.008, abs(df + 0.004))) * br_bias * 0.18
                fr = lerp(fr, c1[0] * 0.65 + 90.0, inner_edge)
                fg = lerp(fg, c1[1] * 0.65 + 90.0, inner_edge)
                fb = lerp(fb, c1[2] * 0.65 + 90.0, inner_edge)

                dr, dg, db, da = blend_over(dr, dg, db, da, fr, fg, fb, fa * glass_alpha)

            # Layer D: Crisp inner glyphs sitting cleanly on top of frosted glass
            gr, gg, gb, ga = eval_front_glyph(arch, x, y, c1, c2)
            if ga > 0.001:
                dr, dg, db, da = blend_over(dr, dg, db, da, gr, gg, gb, ga)

            idx = (py * S + px) * 4
            buf[idx] = 0 if dr < 0 else (255 if dr > 255 else int(dr + 0.5))
            buf[idx + 1] = 0 if dg < 0 else (255 if dg > 255 else int(dg + 0.5))
            buf[idx + 2] = 0 if db < 0 else (255 if db > 255 else int(db + 0.5))
            buf[idx + 3] = 0 if da < 0 else (255 if da > 1.0 else int(da * 255.0 + 0.5))

    write_png(out_path, S, S, buf)
    return dname


def main():
    import subprocess
    import sys

    tasks = [("ic_launcher_pack", "#8B5CF6", "#EC4899", "bookmark_plus")]
    for _, _, _, dname, c1, c2, arch in APPS:
        tasks.append((dname, c1, c2, arch))

    if "--chunk" in sys.argv:
        ci = int(sys.argv[sys.argv.index("--chunk") + 1])
        cn = int(sys.argv[sys.argv.index("--chunks") + 1])
        my_tasks = tasks[ci::cn]
        for t in my_tasks:
            render_icon(t)
        print(f"  worker {ci}/{cn} finished {len(my_tasks)} icons")
        return

    workers = max(1, min(6, (os.cpu_count() or 2)))
    print(f"Rendering {len(tasks)} icons at {SIZE}x{SIZE} using {workers} parallel processes...")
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
    drawable_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <version>1</version>', '    <category title="All" />']
    icon_pack_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <string-array name="icon_pack" translatable="false">']

    for name, pkg, act, dname, _, _, _ in APPS:
        appfilter_lines.append(f'    <!-- {name} -->')
        appfilter_lines.append(f'    <item component="ComponentInfo{{{pkg}/{act}}}" drawable="{dname}" />')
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

    print(f"Done! Generated {len(APPS)} studio-quality glassmorphic icons + XML manifests.")


if __name__ == "__main__":
    main()
