"""Extra designs drawn by art.py: (file name, name in the app, listed after, shape, plate, back colours, drawing).

Drawings use a 100 x 100 box; the plate fills it. '#fff' parts turn into the back colour on white frost.
"""
BLUE, RED, YEL, GRN = "#4285F4", "#EA4335", "#FBBC05", "#34A853"


def g(i, a, b, x2=1, y2=1):
    return f'<linearGradient id="{i}" x2="{x2}" y2="{y2}"><stop stop-color="{a}"/><stop offset="1" stop-color="{b}"/></linearGradient>'


def big(body, s=2.3, o=12):
    """A drawing made for a 24 x 24 box."""
    return f'<g transform="translate(50 50) scale({s}) translate({-o} {-o})">{body}</g>'


PHONE = "M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"
HEAD = "M12 3a9 9 0 0 0-9 9v7a2 2 0 0 0 2 2h4v-8H5v-1a7 7 0 0 1 14 0v1h-4v8h4a2 2 0 0 0 2-2v-7a9 9 0 0 0-9-9z"
NOTE = "M12 3v10.55A4 4 0 1 0 14 17V7h4V3z"
STAR = "M50 15C53 38 62 47 85 50C62 53 53 62 50 85C47 62 38 53 15 50C38 47 47 38 50 15Z"
PLAY = "M38 27.5a4.5 4.5 0 0 1 6.8-3.9l33 22.4a4.6 4.6 0 0 1 0 7.8l-33 22.4a4.5 4.5 0 0 1-6.8-3.9z"
G = (f'<path fill="{BLUE}" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>'
     f'<path fill="{GRN}" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>'
     f'<path fill="{YEL}" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z"/>'
     f'<path fill="{RED}" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>')
LENS = (f'<g fill="none" stroke-width="7.5" stroke-linecap="round"><path stroke="{RED}" d="M25 43V34a9 9 0 0 1 9-9h9"/><path stroke="{YEL}" d="M57 25h9a9 9 0 0 1 9 9v9"/>'
        f'<path stroke="{GRN}" d="M25 57v9a9 9 0 0 0 9 9h9"/></g><circle cx="50" cy="50" r="11.5" fill="{BLUE}"/><circle cx="70" cy="70" r="5.5" fill="{BLUE}"/>')
HILLS = '<path d="M20 70 38 44a5 5 0 0 1 8 0l9 13 5-6a5 5 0 0 1 8 0l13 19a5 5 0 0 1-4 8H24a5 5 0 0 1-4-8z" fill="{0}"/><circle cx="66" cy="33" r="8.5" fill="{1}"/>'
PIN = "M50 14a25 25 0 0 0-25 25c0 19 19 27 25 47 6-20 25-28 25-47a25 25 0 0 0-25-25z"
ROCKET = ('<g transform="rotate(42 50 50)"><path d="M50 12C65 25 67 46 62 63H38C33 46 35 25 50 12Z" fill="{0}"/><path d="M35 46 24 62v12l14-9zM65 46 76 62v12l-14-9z" fill="{1}"/>'
          '<circle cx="50" cy="38" r="7" fill="{2}"/><path d="M42 67h16c0 9-5 14-8 21-3-7-8-12-8-21z" fill="{3}"/></g>')
WAVES = ('<g fill="none" stroke-width="11" stroke-linecap="round"><path stroke="{0}" d="M23 38C36 20 52 52 77 32"/><path stroke="{1}" d="M23 55C36 37 52 69 77 49"/><path stroke="{2}" d="M23 72C36 54 52 86 77 66"/></g>')
BURST = "".join(f'<path d="M50 43V{20 if i % 2 else 23}" transform="rotate({i * 36} 50 50)" stroke="{{0}}" stroke-width="7" stroke-linecap="round"/>' for i in range(10))
PROMPT = '<g fill="none" stroke-width="8.5" stroke-linecap="round" stroke-linejoin="round"><path stroke="{0}" d="M28 35 45 50 28 65"/><path stroke="{1}" d="M53 67h20"/></g>'
SCREEN = '<rect x="31" y="17" width="38" height="66" rx="9" fill="{0}"/><clipPath id="s"><rect x="35" y="21" width="30" height="58" rx="5.5"/></clipPath><g clip-path="url(#s)"><path fill="{1}" d="M35 21h30v58H35z"/><circle cx="56" cy="37" r="6.5" fill="{2}"/><path fill="{3}" d="M30 66 44 48l10 13 6-7 12 14v14H30z"/></g>'
BARS = "".join(f'<rect x="{23 + i * 12}" y="{50 - h / 2}" width="7.5" height="{h}" rx="3.75" fill="{{{i % 2}}}"/>' for i, h in enumerate((20, 40, 56, 34, 18)))
M = '<path fill="{0}" d="M24 24h13v52H24zM63 24h13v52H63z"/><path fill="{1}" d="M24 24h13.5L56 64H43z"/><path fill="{2}" d="M62.5 24H76L57 64H44z"/>'
W = "white"
C, S, V = "circle", "square", "pill"

DESIGNS = [
    ("gallery_alt", "Gallery 1", "gallery", S, W, ("#7A5CFF", "#2B6BFF"), g("a", "#8B6BFF", "#1F8BFF") + HILLS.format("url(#a)", "#FFA62B")),
    ("gallery_alt2", "Gallery 2", "gallery_alt", S, ("#FF9A5A", "#F02A8C"), ("#FF9A5A", "#E0207C"), HILLS.format("#fff", "#FFE27A")),
    ("photos_alt2", "Photos 2", "photos_alt", C, W, (BLUE, "#1F5FE0"), "".join(f'<path fill="{c}" d="M50 48V20a14 14 0 0 1 0 28z" transform="rotate({i * 90} 50 50)"/>' for i, c in enumerate((RED, BLUE, GRN, YEL)))),
    ("gemini_alt", "Gemini 1", "gemini", C, W, ("#5B8CFF", "#A05BFF"), g("a", "#3A8BFF", "#D05BD0") + f'<path fill="url(#a)" d="{STAR}"/>'),
    ("gemini_alt2", "Gemini 2", "gemini_alt", C, ("#2A2F45", "#0B0D18"), ("#3A4468", "#0B0D18"), f'<clipPath id="c"><path d="{STAR}"/></clipPath><filter id="f"><feGaussianBlur stdDeviation="5"/></filter><g clip-path="url(#c)"><path fill="{BLUE}" d="M0 0h100v100H0z"/><path fill="{RED}" d="M30 0h40v44H30z"/><path fill="{YEL}" d="M0 30h42v40H0z"/><path fill="{GRN}" d="M30 58h40v42H30z"/><circle cx="50" cy="50" r="10" fill="{BLUE}"/></g>'),
    ("ai_studio_alt", "AI Studio 1", "ai_studio", S, ("#6A5BFF", "#D04BE8"), ("#6A5BFF", "#C03BE0"), f'<path fill="#fff" d="{STAR}" transform="translate(2 10) scale(.86)"/><path fill="#FFE27A" d="{STAR}" transform="translate(58 10) scale(.30)"/>'),
    ("claude_code", "Claude Code", "claude", S, ("#E58A68", "#C2552F"), ("#E58A68", "#B84A26"), PROMPT.format("#fff", "#FFE3D6")),
    ("claude_code_alt", "Claude Code 1", "claude_code", S, W, ("#E58A68", "#B84A26"), PROMPT.format("#D06A45", "#2A2320")),
    ("claude_code_alt2", "Claude Code 2", "claude_code_alt", C, ("#3A3330", "#171311"), ("#E58A68", "#B84A26"), BURST.format("#E88A66")),
    ("edge_alt", "Edge 1", "edge", C, W, ("#35C1B0", "#0B62C8"), g("a", "#0C59A4", "#1BA0E8", 0, 1) + g("b", "#1FB6E8", "#5BE07A", 1, 0) + '<path fill="url(#a)" d="M19 52C19 70 33 82 50 82c12 0 22-5 27-13-22 8-36-2-34-16 1-6 5-9 8-10-10-9-32-6-32 9z"/><path fill="url(#b)" d="M19 50C20 32 33 18 51 18c18 0 31 13 31 27 0 12-9 18-19 18-7 0-10-3-10-5s4-4 4-9c0-8-8-13-17-13-10 0-18 6-21 14z"/>'),
    ("flow_alt", "Flow 1", "flow", C, W, ("#7A5CFF", "#FF5BA8"), g("a", "#3A8BFF", "#7A5CFF", 1, 0) + g("b", "#8A5CFF", "#F05BC0", 1, 0) + g("c", "#FF6A9A", "#FFB04A", 1, 0) + WAVES.format("url(#a)", "url(#b)", "url(#c)")),
    ("flow_alt2", "Flow 2", "flow_alt", S, ("#2C2F48", "#0D0E1A"), ("#5B4BE8", "#1A1740"), WAVES.format("#5BC8FF", "#B08BFF", "#FF8AC0")),
    ("wallpapers_alt", "Wallpapers 1", "wallpapers", S, W, ("#4F9BFF", "#7A3BFF"), g("a", "#6AC8FF", "#7A5CFF", 0, 1) + SCREEN.format("#23263A", "url(#a)", "#FFE07A", "#3B2BB8")),
    ("phonewalls_alt2", "PhoneWalls 2", "phonewalls_alt", S, ("#B06BFF", "#5B2BE8"), ("#B06BFF", "#5522D8"), g("a", "#FFB45A", "#F0408C", 0, 1) + SCREEN.format("#fff", "url(#a)", "#FFF0B0", "#8A1F7A")),
    ("lens_alt", "Google Lens 1", "lens", C, W, (BLUE, "#1F5FE0"), LENS),
    ("lens_alt2", "Google Lens 2", "lens_alt", S, ("#2A2F45", "#0B0D18"), ("#3A4468", "#0B0D18"), LENS),
    ("google_alt2", "Google 2", "google_alt", V, W, (BLUE, "#1F5FE0"), f'<g transform="translate(0 -20)">{big(G, 1.45)}</g><g transform="translate(25.5 46.5) scale(.49)">{LENS}</g>'),
    ("google_alt3", "Google 3", "google_alt2", C, W, (RED, "#C5221F"), big(G, 2.35)),
    ("maps_alt", "Maps 1", "maps", C, W, (GRN, "#188038"), f'<clipPath id="c"><path d="{PIN}"/></clipPath><g clip-path="url(#c)"><path fill="{GRN}" d="M0 0h100v100H0z"/><path fill="{BLUE}" d="M50 39 90-6H20z"/><path fill="{RED}" d="M50 39 12-8v52z"/><path fill="{YEL}" d="M50 39 14 38l18 32z"/></g><circle cx="50" cy="39" r="9.5" fill="#FFFFFF"/>'),
    ("drive_alt", "Drive 1", "drive", C, W, (YEL, "#F29900"), big(f'<path fill="{GRN}" d="M7.71 3.5 1.15 15l3.43 6 6.56-11.5z"/><path fill="{BLUE}" d="M9.73 15 6.3 21h13.12l3.43-6z"/><path fill="{YEL}" d="M22.28 14 15.42 2H8.58l6.85 12z"/>', 2.35)),
    ("phone_alt", "Phone 1", "phone", C, W, (BLUE, "#1F5FE0"), big(f'<clipPath id="c"><path d="{PHONE}"/></clipPath><g clip-path="url(#c)"><path fill="{BLUE}" d="M0 0h24v24H0z"/><path fill="{RED}" d="M0 0h12v7.4H0z"/><path fill="{YEL}" d="M0 7.4h9L13 13l-5 5z"/><path fill="{GRN}" d="M6 13.6 10.2 11.4 15 16.4 13.6 24 6 20z"/></g>', 2.5)),
    ("phone_alt2", "Phone 2", "phone_alt", S, ("#4BE08A", "#0E9F5A"), ("#4BE08A", "#0B8A4C"), big(f'<path fill="#fff" d="{PHONE}"/>', 2.5)),
    ("ultra_player_alt7", "Ultra Player 7", "ultra_player_alt6", C, W, ("#2F7BFF", "#0B3BD8"), g("a", "#FF4B4B", "#D8001E", 0, 1) + f'<path fill="#2F7BFF" d="{PLAY}" transform="translate(-9 0)"/><path fill="url(#a)" d="{PLAY}" transform="translate(1 0)" stroke="#FFFFFF" stroke-width="3"/>'),
    ("ultra_player_alt8", "Ultra Player 8", "ultra_player_alt7", C, ("#FF4B4B", "#C8001E"), ("#2F7BFF", "#0B3BD8"), f'<circle cx="50" cy="50" r="38" fill="none" stroke="#5BA0FF" stroke-width="6" stroke-linecap="round" stroke-dasharray="150 89" transform="rotate(-60 50 50)"/><path fill="#fff" d="{PLAY}" transform="translate(16 15) scale(.7)"/>'),
    ("rocket_player", "Rocket Player", "robinhood", C, ("#FF7A4A", "#D8203A"), ("#FF7A4A", "#C81A34"), ROCKET.format("#fff", "#FFD0C0", "#E0402F", "#FFD04A")),
    ("rocket_player_alt", "Rocket Player 1", "rocket_player", S, W, ("#3A7BFF", "#5B2BE8"), g("a", "#4F9BFF", "#4B2BE0", 0, 1) + ROCKET.format("url(#a)", "#FF4B5A", "#FFFFFF", "#FFA62B")),
    ("play_music_alt", "Google Music 1", "play_music", C, W, ("#FF8A2B", "#E8481A"), g("a", "#FFA62B", "#F0481F") + big(f'<path fill="url(#a)" d="{HEAD}"/>', 2.6) + f'<path fill="#F0481F" d="{PLAY}" transform="translate(27 34) scale(.42)"/>'),
    ("youtube_music_alt", "YouTube Music 1", "youtube_music", C, W, ("#FF3B3B", "#C4001A"), g("a", "#FF4B4B", "#D0001A") + f'<circle cx="50" cy="50" r="33" fill="url(#a)"/><circle cx="50" cy="50" r="22" fill="none" stroke="#FFFFFF" stroke-width="3.5"/><path fill="#FFFFFF" d="{PLAY}" transform="translate(29.500 31) scale(.38)"/>'),
    ("music_alt", "Music 1", "music", S, ("#FF5B7A", "#D81B60"), ("#FF5B7A", "#C8124F"), big(f'<path fill="#fff" d="{NOTE}"/>', 2.7)),
    ("music_alt2", "Music 2", "music_alt", C, W, ("#FF5BA8", "#7A3BFF"), g("a", "#FF4B8A", "#7A3BFF") + big(f'<path fill="url(#a)" d="{NOTE}"/>', 2.7)),
    ("bitchord_alt6", "BitChord 6", "bitchord_alt5", C, W, ("#8B5CF6", "#2B5BFF"), g("a", "#A05BFF", "#2B6BFF", 0, 1) + BARS.format("url(#a)", "#FF5BA0")),
    ("bitchord_alt7", "BitChord 7", "bitchord_alt6", S, ("#8B5CF6", "#2F3BE0"), ("#8B5CF6", "#2A30D0"), BARS.format("#fff", "#C8D8FF")),
    ("moviebox_alt", "MovieBox 1", "moviebox", S, ("#2A2A30", "#08080B"), ("#F02A3A", "#90000E"), M.format("#B8101C", "#F0202E", "#FF5A60")),
    ("moviebox_alt2", "MovieBox 2", "moviebox_alt", S, ("#F5303E", "#A80012"), ("#F5303E", "#90000E"), M.format("#fff", "#FFD0D4", "#fff")),
]
