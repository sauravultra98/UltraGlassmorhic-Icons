#!/usr/bin/env python3
"""
Generate UltraGlassmorphic Android Icon Pack assets (pure Python, zero dependencies):
- 192x192px glassmorphic PNG icons in app/src/main/res/drawable-nodpi/
- app/src/main/res/xml/appfilter.xml
- app/src/main/res/xml/drawable.xml
- app/src/main/res/values/icon_pack.xml
"""

import math
import os
import struct
import zlib

SIZE = 512
OUTPUT_RES = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app", "src", "main", "res"
)
DRAWABLE_DIR = os.path.join(OUTPUT_RES, "drawable-nodpi")
XML_DIR = os.path.join(OUTPUT_RES, "xml")
VALUES_DIR = os.path.join(OUTPUT_RES, "values")

os.makedirs(DRAWABLE_DIR, exist_ok=True)
os.makedirs(XML_DIR, exist_ok=True)
os.makedirs(VALUES_DIR, exist_ok=True)

# (App Name, Package, Activity, Drawable Name, Color1, Color2, Motif)
APPS = [
    ("1DM+", "idm.internet.download.manager.plus", "acr.browser.lightning.activity.MainActivityLauncher", "ic_1dm_plus", "#2563EB", "#06B6D4", "download"),
    ("Notes", "com.oneplus.note", "com.nearme.note.main.MainActivity", "ic_notes", "#F59E0B", "#F97316", "notes"),
    ("Teams", "com.microsoft.teams", "com.microsoft.skype.teams.Launcher", "ic_teams", "#6366F1", "#4F46E5", "chat"),
    ("Flipkart", "com.flipkart.android", "com.flipkart.android.GoldIconAlias", "ic_flipkart", "#2563EB", "#FACC15", "shopping"),
    ("Recorder", "com.oneplus.soundrecorder", "com.soundrecorder.browsefile.BrowseFile", "ic_recorder", "#EF4444", "#F43F5E", "music"),
    ("IR Remote", "com.oplus.consumerIRApp", "com.oplus.consumerIRApp.navigation.LauncherActivity", "ic_ir_remote", "#0EA5E9", "#3B82F6", "remote"),
    ("Tata 1mg", "com.aranoah.healthkart.plus", "com.aranoah.healthkart.plus.startup.splash.SplashActivity", "ic_tata_1mg", "#F97316", "#EF4444", "shield"),
    ("Uber", "com.ubercab", "com.ubercab.presidio.app.core.root.RootActivity", "ic_uber", "#1E293B", "#475569", "map"),
    ("Ultra Player", "com.sauravultra.ultramx", "com.sauravultra.ultramx.ui.MainActivity", "ic_ultra_player", "#8B5CF6", "#EC4899", "video"),
    ("YouTube Morphe", "app.morphe.android.youtube", "app.morphe.android.youtube.morphe_black_1", "ic_youtube_morphe", "#EF4444", "#DC2626", "video"),
    ("YT Studio", "com.google.android.apps.youtube.creator", "com.google.android.apps.youtube.creator.main.MainActivity", "ic_yt_studio", "#EF4444", "#F97316", "video"),
    ("exteraGram", "com.exteragram.messenger", "com.exteragram.messenger.DefaultIcon", "ic_exteragram", "#0EA5E9", "#2563EB", "chat"),
    ("MiXplorer", "com.mixplorer", "com.mixplorer.activities.BrowseActivity", "ic_mixplorer", "#F59E0B", "#EA580C", "folder"),
    ("Secure VPN", "com.fast.free.unblock.secure.vpn", "com.signallab.secure.activity.SplashActivity", "ic_secure_vpn", "#10B981", "#059669", "shield"),
    ("Instagram", "com.instagram.android", "com.instagram.android.activity.MainTabActivity", "ic_instagram", "#EC4899", "#F59E0B", "camera"),
    ("Alchemicon Pack", "com.kaanelloed.iconerationiconpack", "com.kaanelloed.iconerationiconpack.MainActivity", "ic_alchemicon", "#8B5CF6", "#6366F1", "layers"),
    ("Amazon", "in.amazon.mShop.android.shopping", "com.amazon.mShop.home.HomeActivity", "ic_amazon", "#F59E0B", "#0EA5E9", "shopping"),
    ("Edge", "com.microsoft.emmx", "com.microsoft.ruby.Main", "ic_edge", "#0EA5E9", "#10B981", "browser"),
    ("LinkedIn", "com.linkedin.android", "com.linkedin.android.authenticator.LaunchActivityDefault", "ic_linkedin", "#0284C7", "#1D4ED8", "contacts"),
    ("YT Music Morphe", "app.morphe.android.apps.youtube.music", "app.morphe.android.apps.youtube.music.morphe_black_1", "ic_yt_music_morphe", "#EF4444", "#EC4899", "music"),
    ("myTE", "com.accenture.global.myte", "com.accenture.global.myte.MainActivity", "ic_myte", "#8B5CF6", "#A855F7", "clock"),
    ("Unified Gallery", "com.unifiedgallery.app", "com.unifiedgallery.unified_gallery.MainActivity", "ic_unified_gallery", "#3B82F6", "#10B981", "gallery"),
    ("Outlook", "com.microsoft.office.outlook", "com.microsoft.office.outlook.MainActivity", "ic_outlook", "#0284C7", "#38BDF8", "mail"),
    ("UMANG", "in.gov.umang.negd.g2c", "in.gov.umang.negd.g2c.kotlin.ui.splash.UmangLauncherActivity", "ic_umang", "#F97316", "#10B981", "shield"),
    ("MicroG RE", "app.revanced.android.gms", "org.microg.gms.ui.SettingsActivityLauncher", "ic_microg_re", "#3B82F6", "#6366F1", "settings"),
    ("Naukri", "naukriApp.appModules.login", "com.naukri.splash.SplashActivity", "ic_naukri", "#2563EB", "#38BDF8", "search"),
    ("Icon Mixer", "com.iconforge.app", "com.iconforge.app.MainActivity", "ic_icon_mixer", "#EC4899", "#8B5CF6", "layers"),
    ("My LIC", "com.lic.customer.superapp", "com.lic.customer.superapp.MainActivity", "ic_my_lic", "#2563EB", "#FACC15", "shield"),
    ("Seal", "com.junkfood.seal", "com.junkfood.seal.MainActivity", "ic_seal", "#06B6D4", "#3B82F6", "download"),
    ("Camera", "com.meitu.meiyancamera", "com.android.camera.CameraLauncher", "ic_camera", "#F43F5E", "#FB7185", "camera"),
    ("OP Remote", "com.opremote.tv", "com.opremote.tv.MainActivity", "ic_op_remote", "#EF4444", "#F97316", "remote"),
    ("GitHub", "com.github.android", "com.github.android.main.MainActivity", "ic_github", "#334155", "#6366F1", "code"),
    ("Antigravity", "com.agy", "com.agy.ui.launcher.LauncherDarkActivity", "ic_antigravity", "#6366F1", "#06B6D4", "ai"),
    ("Google Opinion Rewards", "com.google.android.apps.paidtasks", "com.google.android.apps.paidtasks.activity.LaunchActivity", "ic_opinion_rewards", "#3B82F6", "#10B981", "wallet"),
    ("Company Portal", "com.microsoft.windowsintune.companyportal", "com.microsoft.windowsintune.companyportal.views.SplashActivity", "ic_company_portal", "#0284C7", "#6366F1", "shield"),
    ("iMobile", "com.csam.icici.bank.imobile", "com.icici.v3.activation.presentation.welcome.activity.WelcomeActivity", "ic_imobile", "#F97316", "#DC2626", "wallet"),
    ("OSee", "com.coloros.ocrscanner", "com.oplus.scanner.ui.main.CameraActivity", "ic_osee", "#0EA5E9", "#6366F1", "search"),
    ("ChatGPT", "com.openai.chatgpt", "com.openai.chatgpt.MainActivity", "ic_chatgpt", "#10B981", "#06B6D4", "ai"),
    ("Drive", "com.google.android.apps.docs", "com.google.android.apps.docs.app.NewMainProxyActivity", "ic_drive", "#3B82F6", "#10B981", "cloud"),
    ("Mobilism", "demigos.com.mobilism", "demigos.com.mobilism.UI.SplashActivity", "ic_mobilism", "#2563EB", "#4F46E5", "download"),
    ("Layers", "com.sreerag.layers", "com.sreerag.layers.MainActivity", "ic_layers", "#8B5CF6", "#EC4899", "layers"),
    ("Package Names", "com.csdroid.pkg", "com.csdroid.pkg.MainActivity", "ic_package_names", "#10B981", "#3B82F6", "code"),
    ("Reddit", "com.reddit.frontpage", "launcher.default", "ic_reddit", "#F97316", "#EF4444", "chat"),
    ("Authenticator", "com.azure.authenticator", "com.azure.authenticator.ui.LaunchActivity", "ic_authenticator", "#0284C7", "#2563EB", "shield"),
    ("JioMart", "com.jpl.jiomart", "com.jpl.jiomart.MainActivityDefault", "ic_jiomart", "#EF4444", "#2563EB", "shopping"),
    ("Zoom", "us.zoom.videomeetings", "com.zipow.videobox.LauncherActivity", "ic_zoom", "#2563EB", "#38BDF8", "video"),
    ("MediBuddy", "in.medibuddy", "in.medibuddy.ui.splash.SplashActivity", "ic_medibuddy", "#0EA5E9", "#10B981", "shield"),
    ("Tips", "com.oplus.tips", "com.oplus.tips.activity.MainActivity", "ic_tips", "#F59E0B", "#FBBF24", "notes"),
    ("Display & Font Tuner", "com.sauravultra.displaytuner", "com.sauravultra.displaytuner.MainActivity", "ic_display_tuner", "#6366F1", "#EC4899", "settings"),
    ("MovieBox", "com.community.oneroom", "com.transsion.subroom.activity.SplashActivity", "ic_moviebox", "#EF4444", "#8B5CF6", "video"),
    ("SmartQ", "com.thesmartq.smartq", "com.thesmartq.compass.DefaultMainActivityAlias", "ic_smartq", "#F97316", "#F59E0B", "shopping"),
    ("BHIM", "in.org.npci.upiapp", "in.org.npci.upiapp.HomeActivity", "ic_bhim", "#F97316", "#10B981", "wallet"),
    ("Mi Fitness", "com.xiaomi.wearable", "com.xiaomi.fitness.login.SplashActivity", "ic_mi_fitness", "#F97316", "#FB7185", "clock"),
    ("Firefox", "org.mozilla.firefox", "org.mozilla.firefox.App", "ic_firefox", "#F97316", "#EC4899", "browser"),
    ("BitChord", "com.music.bitchord", "com.music.bitchord.LauncherDefault", "ic_bitchord", "#8B5CF6", "#3B82F6", "music"),
    ("KineMaster", "com.nexstreaming.app.kinemasterfree", "com.kinemaster.app.screen.splash.SplashActivity", "ic_kinemaster", "#EF4444", "#F97316", "video"),
    ("Clashtasia", "com.phuongpn.mapsofcoc2017", "com.phuongpn.mapsofcoc2017.MainActivity", "ic_clashtasia", "#F59E0B", "#EF4444", "game"),
    ("MyJio", "com.jio.myjio", "com.jio.myjio.dashboard.activities.SplashActivity", "ic_myjio", "#2563EB", "#EF4444", "phone"),
    ("OS Updater", "com.arjanvlek.oxygenupdater", "com.oxygenupdater.activities.MainActivity", "ic_os_updater", "#EF4444", "#F43F5E", "download"),
    ("Workday", "com.workday.workdroidapp", "com.workday.workdroidapp.server.login.LauncherActivity", "ic_workday", "#2563EB", "#F59E0B", "calendar"),
    ("Morphe", "app.morphe.manager", "app.morphe.manager.MainActivity_Default", "ic_morphe", "#8B5CF6", "#6366F1", "layers"),
    ("Chalo", "app.zophop", "app.chalo.android.MainActivity", "ic_chalo", "#F97316", "#FACC15", "map"),
    ("Adobe Acrobat", "com.adobe.reader", "com.adobe.reader.AdobeReader", "ic_adobe_acrobat", "#EF4444", "#DC2626", "doc"),
    ("WhatsApp", "com.whatsapp", "com.whatsapp.Main", "ic_whatsapp", "#22C55E", "#10B981", "chat"),
    ("Clash of Clans", "com.supercell.clashofclans", "com.supercell.titan.GameApp", "ic_clash_of_clans", "#F59E0B", "#DC2626", "game"),
    ("Documents", "andes.oplus.documentsreader", "andes.oplus.documentsreader.launcher.activity.MainActivity", "ic_documents", "#3B82F6", "#6366F1", "doc"),
    ("Flow", "com.google.android.apps.labs.whisk", "com.google.android.apps.labs.whisk.MainActivity", "ic_flow", "#8B5CF6", "#EC4899", "ai"),
    ("Facebook", "com.facebook.katana", "com.facebook.katana.LoginActivity", "ic_facebook", "#2563EB", "#3B82F6", "chat"),
    ("Franco Kernel Manager", "com.franco.kernel", "com.franco.kernel.activities.MainActivity", "ic_fkm", "#10B981", "#059669", "settings"),
    ("Swiggy", "in.swiggy.android", "in.swiggy.android.HomeIcon", "ic_swiggy", "#F97316", "#EA580C", "shopping"),
    ("WPS Office", "cn.wps.moffice_eng", "cn.wps.moffice.documentmanager.PreStartActivity", "ic_wps_office", "#EF4444", "#F97316", "doc"),
    ("Kite", "com.zerodha.kite3", "com.zerodha.kite3.MainActivity", "ic_kite", "#F97316", "#3B82F6", "wallet"),
    ("Picsart", "com.picsart.studio", "com.socialin.android.photo.picsinphoto.MainPagerActivity", "ic_picsart", "#EC4899", "#8B5CF6", "gallery"),
    ("Truecaller", "com.truecaller", "com.truecaller.ui.TruecallerInit", "ic_truecaller", "#0EA5E9", "#2563EB", "phone"),
    ("PhoneWalls", "com.phonewalls.stockwallpapers", "com.phonewalls.stockwallpapers.SplashActivity", "ic_phonewalls", "#8B5CF6", "#06B6D4", "gallery"),
    ("ColorNote", "com.socialnmobile.dictapps.notepad.color.note", "com.socialnmobile.colornote.activity.Main", "ic_colornote", "#FACC15", "#F59E0B", "notes"),
    ("NoBroker", "com.nobroker.app", "com.nobroker.app.activities.DefaultLauncher", "ic_nobroker", "#EF4444", "#F43F5E", "map"),
    ("B612", "com.linecorp.b612.android", "com.linecorp.b612.android.activity.ActivityCamera", "ic_b612", "#EC4899", "#38BDF8", "camera"),
    ("Claude", "com.anthropic.claude", "com.anthropic.claude.mainactivity.MainActivity", "ic_claude", "#EA580C", "#F59E0B", "ai"),
    ("Meesho", "com.meesho.supply", "com.meesho.supply.default", "ic_meesho", "#EC4899", "#F43F5E", "shopping"),
    ("MX Player Pro", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer.pro.ActivityMediaList", "ic_mx_player_pro", "#2563EB", "#06B6D4", "video"),
    ("Contacts", "com.android.contacts", "com.android.contacts.PeopleActivityAlias", "ic_contacts", "#3B82F6", "#6366F1", "contacts"),
    ("Clone Phone", "com.oneplus.backuprestore", "com.oplus.phoneclone.PhoneCloneMainActivity", "ic_clone_phone", "#10B981", "#06B6D4", "phone"),
    ("Theme Store", "com.oplus.themestore", "com.nearme.themespace.activities.ThemeActivity", "ic_theme_store", "#EC4899", "#F59E0B", "layers"),
    ("Clock", "com.oneplus.deskclock", "com.oplus.alarmclock.AlarmClock", "ic_clock", "#3B82F6", "#0EA5E9", "clock"),
    ("Gemini", "com.google.android.apps.bard", "com.google.android.apps.bard.shellapp.BardEntryPointActivity", "ic_gemini", "#3B82F6", "#A855F7", "ai"),
    ("GPay", "com.google.android.apps.nbu.paisa.user", "com.google.nbu.paisa.flutter.gpay.app.LauncherActivity", "ic_gpay", "#3B82F6", "#22C55E", "wallet"),
    ("Maps", "com.google.android.apps.maps", "com.google.android.maps.MapsActivity", "ic_maps", "#22C55E", "#3B82F6", "map"),
    ("Messages", "com.google.android.apps.messaging", "com.google.android.apps.messaging.ui.ConversationListActivity", "ic_messages", "#2563EB", "#38BDF8", "chat"),
    ("Google", "com.google.android.googlequicksearchbox", "com.google.android.googlequicksearchbox.SearchActivity", "ic_google", "#3B82F6", "#EF4444", "search"),
    ("Lens", "com.google.ar.lens", "com.google.vr.apps.ornament.app.lens.LensLauncherActivity", "ic_lens", "#3B82F6", "#F59E0B", "camera"),
    ("Settings", "com.android.settings", "com.android.settings.Settings", "ic_settings", "#64748B", "#3B82F6", "settings"),
    ("Chrome", "com.android.chrome", "com.google.android.apps.chrome.Main", "ic_chrome", "#EF4444", "#22C55E", "browser"),
    ("Google Contacts", "com.google.android.contacts", "com.android.contacts.activities.PeopleActivity", "ic_google_contacts", "#2563EB", "#38BDF8", "contacts"),
]


def hex_to_rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))


def sdf_rounded_rect(x, y, cx, cy, hw, hh, r):
    dx = abs(x - cx) - hw + r
    dy = abs(y - cy) - hh + r
    return math.hypot(max(dx, 0.0), max(dy, 0.0)) + min(max(dx, dy), 0.0) - r


def sdf_circle(x, y, cx, cy, r):
    return math.hypot(x - cx, y - cy) - r


def sdf_cloud(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    c1 = sdf_circle(lx, ly, -0.35, 0.12, 0.34)
    c2 = sdf_circle(lx, ly, 0.35, 0.16, 0.30)
    c3 = sdf_circle(lx, ly, 0.0, -0.15, 0.42)
    base = sdf_rounded_rect(lx, ly, 0.0, 0.25, 0.42, 0.20, 0.10)
    return min(c1, c2, c3, base) * s


def sdf_shield(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    # Shield: flat/slightly curved top, tapered bottom
    top = sdf_rounded_rect(lx, ly, 0.0, -0.15, 0.68, 0.45, 0.16)
    taper = max(abs(lx) * 1.05 + (ly - 0.10) * 0.85 - 0.68, -ly - 0.55)
    return max(min(top, taper), ly - 0.85) * s


def sdf_play_triangle(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    # Rounded equilateral-like play triangle pointing right
    d = max(-lx - 0.52, abs(ly) * 1.15 + lx * 0.68 - 0.45)
    return (d - 0.08) * s


def sdf_folder(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    tab = sdf_rounded_rect(lx, ly, -0.34, -0.42, 0.32, 0.16, 0.08)
    body = sdf_rounded_rect(lx, ly, 0.0, 0.08, 0.72, 0.48, 0.14)
    return min(tab, body) * s


def sdf_chat_bubble(x, y, cx, cy, s):
    lx, ly = (x - cx) / s, (y - cy) / s
    body = sdf_rounded_rect(lx, ly, 0.0, -0.05, 0.68, 0.50, 0.28)
    tail = sdf_circle(lx, ly, -0.38, 0.48, 0.18)
    return min(body, tail) * s


def clamp01(v):
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def smoothstep(edge0, edge1, x):
    t = clamp01((x - edge0) / (edge1 - edge0))
    return t * t * (3.0 - 2.0 * t)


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


def draw_glassmorphic_icon(c1, c2, motif, out_path):
    r1, g1, b1 = hex_to_rgb(c1)
    r2, g2, b2 = hex_to_rgb(c2)
    buf = bytearray(SIZE * SIZE * 4)

    is_circle_back = motif in ("music", "browser", "ai", "clock", "search")

    for py in range(SIZE):
        y = (py + 0.5) / SIZE
        for px in range(SIZE):
            x = (px + 0.5) / SIZE

            # Gradient color
            t = clamp01((x + y) * 0.5)
            gr = r1 + (r2 - r1) * t
            gg = g1 + (g2 - g1) * t
            gb = b1 + (b2 - b1) * t

            # 1. Frameless Backplate SDF (+10% larger scale)
            if motif in ("cloud", "download"):
                d_back = sdf_cloud(x, y, 0.57, 0.43, 0.42)
            elif motif == "shield":
                d_back = sdf_shield(x, y, 0.56, 0.44, 0.40)
            elif motif == "video":
                d_back = sdf_play_triangle(x, y, 0.56, 0.45, 0.42)
            elif motif == "folder":
                d_back = sdf_folder(x, y, 0.56, 0.44, 0.42)
            elif motif == "chat":
                d_back = sdf_chat_bubble(x, y, 0.57, 0.43, 0.40)
            elif motif in ("music", "browser", "ai", "clock", "search"):
                d_back = sdf_circle(x, y, 0.58, 0.42, 0.32)
            elif motif in ("wallet", "shopping"):
                d_back = sdf_rounded_rect(x, y, 0.56, 0.40, 0.35, 0.24, 0.10)
            elif motif in ("notes", "doc", "calendar"):
                d_back = sdf_rounded_rect(x, y, 0.56, 0.44, 0.27, 0.35, 0.10)
            else:
                d_back = sdf_rounded_rect(x, y, 0.57, 0.44, 0.32, 0.32, 0.14)

            # Soft diffused colored ambient shadow
            d_bshad = d_back + 0.025
            bshad_a = (1.0 - smoothstep(-0.02, 0.07, d_bshad)) * 0.30
            back_a = 1.0 - smoothstep(-0.006, 0.006, d_back)

            out_a = bshad_a * (1.0 - back_a) + back_a
            out_r, out_g, out_b = gr, gg, gb

            # 2. Frameless Frosted Glass Foreground SDF (+10% larger scale)
            if motif in ("cloud", "download"):
                d_glass = sdf_cloud(x, y, 0.44, 0.55, 0.42)
            elif motif == "shield":
                d_glass = sdf_shield(x, y, 0.44, 0.55, 0.40)
            elif motif == "video":
                d_glass = sdf_play_triangle(x, y, 0.45, 0.55, 0.42)
            elif motif == "folder":
                d_glass = sdf_folder(x, y, 0.44, 0.55, 0.42)
            elif motif == "chat":
                d_glass = sdf_chat_bubble(x, y, 0.44, 0.55, 0.40)
            elif motif in ("clock", "browser", "music", "ai"):
                d_glass = sdf_circle(x, y, 0.44, 0.56, 0.33)
            elif motif in ("wallet", "shopping"):
                d_glass = sdf_rounded_rect(x, y, 0.42, 0.58, 0.34, 0.23, 0.10)
            elif motif in ("notes", "doc", "calendar"):
                d_glass = sdf_rounded_rect(x, y, 0.44, 0.54, 0.27, 0.34, 0.10)
            else:
                d_glass = sdf_rounded_rect(x, y, 0.44, 0.55, 0.33, 0.33, 0.15)
            glass_a = 1.0 - smoothstep(-0.006, 0.006, d_glass)

            # Subtle diffused glass shadow
            d_gshad = d_glass + 0.02
            gshad_a = (1.0 - smoothstep(-0.02, 0.05, d_gshad)) * 0.14

            if gshad_a > 0.001 and glass_a < 0.999:
                sa = gshad_a * (1.0 - glass_a)
                out_r = out_r * (1.0 - sa)
                out_g = out_g * (1.0 - sa)
                out_b = out_b * (1.0 - sa)
                out_a = out_a + sa * (1.0 - out_a)

            if glass_a > 0.001:
                # Gradient-fade frosted acrylic: more translucent near backplate overlap, milkier toward bottom/outer edge
                fade = clamp01((y - 0.25) * 1.15)
                bleed = 1.0 - smoothstep(-0.06, 0.14, d_back)
                white_mix = clamp01(0.42 + fade * 0.46 - bleed * 0.18)

                bleed_r = gr * bleed + 245.0 * (1.0 - bleed)
                bleed_g = gg * bleed + 247.0 * (1.0 - bleed)
                bleed_b = gb * bleed + 252.0 * (1.0 - bleed)

                frost_r = bleed_r * (1.0 - white_mix) + 255.0 * white_mix
                frost_g = bleed_g * (1.0 - white_mix) + 255.0 * white_mix
                frost_b = bleed_b * (1.0 - white_mix) + 255.0 * white_mix
                frost_a = clamp01(0.76 + fade * 0.18 + bleed * 0.06)

                # Crisp ~1.5px white specular highlight along the top-left rim
                tl_weight = clamp01(0.45 + (0.5 - x) * 0.8 + (0.5 - y) * 0.8)
                border = (1.0 - smoothstep(0.0, 0.006, abs(d_glass))) * tl_weight
                frost_r = frost_r * (1.0 - border * 0.78) + 255.0 * (border * 0.78)
                frost_g = frost_g * (1.0 - border * 0.78) + 255.0 * (border * 0.78)
                frost_b = frost_b * (1.0 - border * 0.78) + 255.0 * (border * 0.78)

                out_r = out_r * (1.0 - glass_a) + frost_r * glass_a
                out_g = out_g * (1.0 - glass_a) + frost_g * glass_a
                out_b = out_b * (1.0 - glass_a) + frost_b * glass_a
                out_a = out_a * (1.0 - glass_a) + frost_a * glass_a

            # 3. Brand-specific / distinct minimalist white glyph inside glass (centered at 0.44, 0.55)
            gx, gy = x - 0.44, y - 0.55
            glyph_a = 0.0
            dname_key = os.path.splitext(os.path.basename(out_path))[0]

            if dname_key in ("ic_youtube_morphe", "ic_yt_studio", "ic_yt_music_morphe", "ic_ultra_player", "ic_mx_player_pro", "ic_moviebox", "ic_kinemaster"):
                # Rounded play button
                if -0.07 <= gx <= 0.10 and abs(gy) <= (0.10 - gx) * 0.65:
                    glyph_a = 1.0
            elif dname_key in ("ic_whatsapp",):
                # Speech bubble ring + phone handset curve
                bub = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.115)) - 0.014
                hand = abs(sdf_circle(gx, gy, 0.01, 0.01, 0.055)) - 0.014
                if gx + gy > 0.01:
                    hand = 1.0
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(bub, hand))
            elif dname_key in ("ic_instagram",):
                # Rounded square + lens + top-right dot
                box = abs(sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.11, 0.11, 0.04)) - 0.014
                lens = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.048)) - 0.014
                dot = sdf_circle(gx, gy, 0.065, -0.065, 0.014)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(box, lens, dot))
            elif dname_key in ("ic_exteragram",):
                # Paper plane triangle
                if -0.11 <= gx <= 0.11 and abs(gy) <= (0.11 - gx) * 0.55:
                    glyph_a = 1.0
            elif dname_key in ("ic_facebook",):
                # Minimalist 'f'
                stem = sdf_rounded_rect(gx, gy, -0.01, 0.01, 0.016, 0.11, 0.008)
                top = sdf_rounded_rect(gx, gy, 0.025, -0.09, 0.045, 0.016, 0.008)
                bar = sdf_rounded_rect(gx, gy, 0.01, -0.01, 0.045, 0.014, 0.006)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(stem, top, bar))
            elif dname_key in ("ic_linkedin",):
                # 'in'
                i_dot = sdf_circle(gx, gy, -0.065, -0.075, 0.018)
                i_stem = sdf_rounded_rect(gx, gy, -0.065, 0.02, 0.016, 0.065, 0.008)
                n_l = sdf_rounded_rect(gx, gy, 0.01, 0.02, 0.016, 0.065, 0.008)
                n_r = sdf_rounded_rect(gx, gy, 0.085, 0.03, 0.016, 0.055, 0.008)
                n_top = sdf_rounded_rect(gx, gy, 0.048, -0.03, 0.045, 0.016, 0.008)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(i_dot, i_stem, n_l, n_r, n_top))
            elif dname_key in ("ic_reddit",):
                # Antenna + head + eyes
                head = abs(sdf_rounded_rect(gx, gy, 0.0, 0.02, 0.105, 0.07, 0.065)) - 0.013
                e1 = sdf_circle(gx, gy, -0.042, 0.015, 0.016)
                e2 = sdf_circle(gx, gy, 0.042, 0.015, 0.016)
                ant = sdf_rounded_rect(gx, gy, 0.0, -0.075, 0.011, 0.03, 0.005)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(head, e1, e2, ant))
            elif dname_key in ("ic_google", "ic_gpay"):
                # 'G' ring + crossbar
                ring = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.095)) - 0.02
                if gx > 0.02 and -0.04 < gy < 0.0:
                    ring = 1.0
                bar = sdf_rounded_rect(gx, gy, 0.045, 0.01, 0.05, 0.018, 0.008)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(ring, bar))
            elif dname_key in ("ic_chrome",):
                # Concentric rings
                outer = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.105)) - 0.016
                inner = sdf_circle(gx, gy, 0.0, 0.0, 0.042)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(outer, inner))
            elif dname_key in ("ic_github",):
                # Git branch / octocat-style nodes
                n1 = sdf_circle(gx, gy, -0.055, -0.06, 0.028)
                n2 = sdf_circle(gx, gy, -0.055, 0.06, 0.028)
                n3 = sdf_circle(gx, gy, 0.055, 0.0, 0.028)
                s1 = sdf_rounded_rect(gx, gy, -0.055, 0.0, 0.012, 0.06, 0.006)
                s2 = sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.055, 0.012, 0.006)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(n1, n2, n3, s1, s2))
            elif dname_key in ("ic_chatgpt", "ic_claude", "ic_gemini", "ic_antigravity", "ic_flow"):
                # 4-point AI sparkle
                d = abs(gx) ** 0.55 + abs(gy) ** 0.55 - 0.36
                glyph_a = 1.0 - smoothstep(-0.015, 0.015, d)
            elif motif in ("notes", "doc"):
                for i, dy in enumerate((-0.08, 0.0, 0.08)):
                    hw = 0.13 if i < 2 else 0.08
                    d = sdf_rounded_rect(gx, gy, -0.13 + hw, dy, hw, 0.014, 0.014)
                    glyph_a = max(glyph_a, 1.0 - smoothstep(-0.006, 0.006, d))
            elif motif == "mail":
                # Envelope V-flap
                d_box = abs(sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.14, 0.095, 0.02)) - 0.012
                d_v1 = abs(gy - (abs(gx) * 0.65 - 0.04)) - 0.012
                if abs(gx) < 0.13 and gy < 0.05:
                    glyph_a = max(1.0 - smoothstep(-0.006, 0.006, d_box), 1.0 - smoothstep(-0.006, 0.006, d_v1))
                else:
                    glyph_a = 1.0 - smoothstep(-0.006, 0.006, d_box)
            elif motif == "chat":
                for dx in (-0.085, 0.0, 0.085):
                    d = sdf_circle(gx, gy, dx, 0.0, 0.024)
                    glyph_a = max(glyph_a, 1.0 - smoothstep(-0.006, 0.006, d))
            elif motif == "video":
                # Play triangle
                if -0.07 <= gx <= 0.10 and abs(gy) <= (0.10 - gx) * 0.65:
                    glyph_a = 1.0
            elif motif == "music":
                # Music note (two heads + stem + beam)
                d1 = sdf_circle(gx, gy, -0.06, 0.07, 0.036)
                d2 = sdf_circle(gx, gy, 0.06, 0.05, 0.036)
                s1 = sdf_rounded_rect(gx, gy, -0.032, -0.01, 0.011, 0.08, 0.005)
                s2 = sdf_rounded_rect(gx, gy, 0.088, -0.03, 0.011, 0.08, 0.005)
                beam = sdf_rounded_rect(gx, gy, 0.028, -0.095, 0.07, 0.016, 0.006)
                d = min(d1, d2, s1, s2, beam)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, d)
            elif motif == "search":
                d_ring = abs(sdf_circle(gx, gy, -0.025, -0.025, 0.075)) - 0.014
                # Handle
                hx, hy = gx - 0.055, gy - 0.055
                d_h = sdf_rounded_rect((hx + hy) * 0.707, (hy - hx) * 0.707, 0.0, 0.0, 0.065, 0.014, 0.01)
                glyph_a = max(1.0 - smoothstep(-0.006, 0.006, d_ring), 1.0 - smoothstep(-0.006, 0.006, d_h))
            elif motif == "download":
                stem = sdf_rounded_rect(gx, gy, 0.0, -0.03, 0.015, 0.085, 0.008)
                a1 = sdf_rounded_rect((gx + gy - 0.03) * 0.707, (gy - gx - 0.03) * 0.707, 0.0, 0.02, 0.055, 0.014, 0.008)
                a2 = sdf_rounded_rect((gx - gy + 0.03) * 0.707, (gy + gx - 0.03) * 0.707, 0.0, 0.02, 0.055, 0.014, 0.008)
                base = sdf_rounded_rect(gx, gy, 0.0, 0.105, 0.10, 0.013, 0.006)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(stem, a1, a2, base))
            elif motif == "ai":
                # 4-point sparkle
                d = abs(gx) ** 0.55 + abs(gy) ** 0.55 - 0.36
                glyph_a = 1.0 - smoothstep(-0.015, 0.015, d)
            elif motif == "camera":
                body = abs(sdf_rounded_rect(gx, gy, 0.0, 0.01, 0.13, 0.09, 0.03)) - 0.013
                lens = abs(sdf_circle(gx, gy, 0.0, 0.01, 0.048)) - 0.013
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(body, lens))
            elif motif == "gallery":
                # Mountain + sun
                sun = sdf_circle(gx, gy, -0.06, -0.05, 0.026)
                m1 = max(gy - 0.08, abs(gx - 0.02) * 1.1 + gy - 0.06)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(sun, m1))
            elif motif == "clock":
                ring = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.10)) - 0.014
                h1 = sdf_rounded_rect(gx, gy, 0.0, -0.035, 0.012, 0.045, 0.006)
                h2 = sdf_rounded_rect(gx, gy, 0.03, 0.0, 0.04, 0.012, 0.006)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(ring, h1, h2))
            elif motif == "shield":
                # Checkmark inside ring
                ring = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.10)) - 0.013
                c1 = sdf_rounded_rect((gx + gy) * 0.707, (gy - gx) * 0.707, -0.02, 0.02, 0.035, 0.012, 0.006)
                c2 = sdf_rounded_rect((gx - gy) * 0.707, (gy + gx) * 0.707, 0.025, 0.0, 0.065, 0.012, 0.006)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(ring, c1, c2))
            elif motif == "folder":
                tab = sdf_rounded_rect(gx, gy, -0.06, -0.075, 0.06, 0.025, 0.012)
                body = sdf_rounded_rect(gx, gy, 0.0, 0.015, 0.13, 0.085, 0.025)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(tab, body))
            elif motif == "calendar":
                box = abs(sdf_rounded_rect(gx, gy, 0.0, 0.01, 0.11, 0.10, 0.025)) - 0.012
                bar = sdf_rounded_rect(gx, gy, 0.0, -0.055, 0.11, 0.02, 0.005)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(box, bar))
            elif motif in ("wallet", "shopping"):
                card = abs(sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.13, 0.085, 0.025)) - 0.013
                stripe = sdf_rounded_rect(gx, gy, 0.0, -0.03, 0.125, 0.015, 0.004)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(card, stripe))
            elif motif in ("phone", "contacts"):
                head = sdf_circle(gx, gy, 0.0, -0.05, 0.042)
                shoulders = sdf_rounded_rect(gx, gy, 0.0, 0.06, 0.085, 0.045, 0.04)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(head, shoulders))
            elif motif == "map":
                pin = abs(sdf_circle(gx, gy, 0.0, -0.02, 0.075)) - 0.014
                dot = sdf_circle(gx, gy, 0.0, -0.02, 0.026)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(pin, dot))
            elif motif == "code":
                # < > brackets
                l1 = sdf_rounded_rect((gx + gy) * 0.707, (gy - gx) * 0.707, -0.05, -0.05, 0.045, 0.012, 0.006)
                r1 = sdf_rounded_rect((gx - gy) * 0.707, (gy + gx) * 0.707, 0.05, 0.05, 0.045, 0.012, 0.006)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(l1, r1))
            elif motif == "settings":
                outer = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.085)) - 0.022
                inner = sdf_circle(gx, gy, 0.0, 0.0, 0.03)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(outer, inner))
            elif motif == "browser":
                globe = abs(sdf_circle(gx, gy, 0.0, 0.0, 0.10)) - 0.013
                eq = sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.095, 0.011, 0.005)
                mer = sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.011, 0.095, 0.005)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(globe, eq, mer))
            elif motif == "layers":
                s1 = sdf_rounded_rect(gx, gy, -0.02, -0.02, 0.08, 0.08, 0.02)
                s2 = abs(sdf_rounded_rect(gx, gy, 0.03, 0.03, 0.08, 0.08, 0.02)) - 0.012
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(s1, s2))
            elif motif == "cloud":
                c1_d = sdf_circle(gx, gy, -0.045, 0.01, 0.055)
                c2_d = sdf_circle(gx, gy, 0.045, 0.02, 0.045)
                c3_d = sdf_circle(gx, gy, 0.0, -0.03, 0.06)
                glyph_a = 1.0 - smoothstep(-0.006, 0.006, min(c1_d, c2_d, c3_d))
            else:
                d1 = sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.085, 0.014, 0.014)
                d2 = sdf_rounded_rect(gx, gy, 0.0, 0.0, 0.014, 0.085, 0.014)
                glyph_a = max(
                    1.0 - smoothstep(-0.006, 0.006, d1),
                    1.0 - smoothstep(-0.006, 0.006, d2),
                )

            if glyph_a > 0.001:
                ga = glyph_a * 0.92
                out_r = out_r * (1.0 - ga) + 255.0 * ga
                out_g = out_g * (1.0 - ga) + 255.0 * ga
                out_b = out_b * (1.0 - ga) + 255.0 * ga
                out_a = max(out_a, ga)

            idx = (py * SIZE + px) * 4
            buf[idx] = int(clamp01(out_r / 255.0) * 255)
            buf[idx + 1] = int(clamp01(out_g / 255.0) * 255)
            buf[idx + 2] = int(clamp01(out_b / 255.0) * 255)
            buf[idx + 3] = int(clamp01(out_a) * 255)

    write_png(out_path, SIZE, SIZE, buf)


def main():
    draw_glassmorphic_icon("#6366F1", "#EC4899", "layers", os.path.join(DRAWABLE_DIR, "ic_launcher_pack.png"))

    appfilter_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    drawable_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <version>1</version>', '    <category title="All" />']
    icon_pack_lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", '    <string-array name="icon_pack" translatable="false">']

    for name, pkg, act, dname, c1, c2, motif in APPS:
        out_png = os.path.join(DRAWABLE_DIR, f"{dname}.png")
        draw_glassmorphic_icon(c1, c2, motif, out_png)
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

    print(f"Generated {len(APPS)} glassmorphic icons + appfilter.xml + drawable.xml + icon_pack.xml")


if __name__ == "__main__":
    main()
