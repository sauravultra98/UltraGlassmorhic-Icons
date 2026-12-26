"""Layered glass icons without a white plate: vivid shapes, sheets of frosted glass, then the symbol.

Drawn by `python scripts/art.py glass` as single-style alternates (gallery_alt, youtube_alt2, ...).
"""
import re

import numpy as np
from PIL import Image, ImageDraw
from art import N, XX, YY, DRAW, disc, rbox, ramp, over, frost, rim, save, drawing, rgb, soft
from designs import big, G, STAR, PLAY, NOTE, BLUE, RED, YEL, GRN, WAVES, LENS


def lg(i, *stops, x1=0, y1=0, x2=1, y2=1):
    return f'<linearGradient id="{i}" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">' + "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in stops) + "</linearGradient>"


def star(cx, cy, s, fill, extra=""):
    return f'<path d="{STAR}" fill="{fill}" transform="translate({cx - 50 * s} {cy - 50 * s}) scale({s})" {extra}/>'


def play(cx, cy, s, fill, extra=""):
    return f'<path d="{PLAY}" fill="{fill}" transform="translate({cx - 56 * s} {cy - 50 * s}) scale({s})" {extra}/>'


PETALS = "".join(f'<ellipse cx="50" cy="35" rx="9.500" ry="16" fill="{c}" opacity=".88" transform="rotate({i * 45} 50 50)"/>' for i, c in enumerate(("#FF3B4E", "#FF8A1F", "#FFC81F", "#3DDC6B", "#17C8D8", "#2F7BFF", "#7A4BFF", "#F03BB8")))
NOTES = "M38 70a9.500 8 0 1 1-4-6.500V34a4 4 0 0 1 3-3.900l28-7a4 4 0 0 1 5 3.900v36a9.500 8 0 1 1-6-7.400V40l-26 6.500z"
MULTI = f'<clipPath id="c"><path d="{STAR}"/></clipPath><g transform="translate(5 5) scale(.9)"><g clip-path="url(#c)"><path fill="{BLUE}" d="M0 0h100v100H0z"/><path fill="{RED}" d="M26 0h48v43H26z"/><path fill="{YEL}" d="M0 28h43v44H0z"/><path fill="{GRN}" d="M26 57h48v43H26z"/><circle cx="52" cy="50" r="11" fill="{BLUE}"/></g></g>'
U = N / 100
C = lambda x, y, r: (disc(x * U, y * U, r * U), x, y, r)
B = lambda x, y, w, h, q: (rbox(x * U, y * U, w * U, h * U, q * U), x, y, max(w, h))
low = lambda s, y: (s[0] * np.clip(YY - y * U, 0, 1), s[1], s[2] + s[3] / 2, s[3])


def solid(cv, s, a, b):
    m, x, y, r = s
    cv = over(cv, m, ramp(x * U, y * U, r * U, rgb(a), rgb(b)))
    cv = over(cv, m * np.clip((y * U - YY) / (r * U), 0, 1), (1, 1, 1), 0.18)
    return rim(cv, m, x * U, y * U, r * U, 0.7)


def pane(cv, s, tint="#FFFFFF", body=0.34, blur=30):
    m, x, y, r = s
    return frost(cv, m, x * U, y * U, r * U, rgb(tint), body, blur)


def svg(cv, body, s=None):
    new = drawing(cv, body, N / 2, N / 2, N / 2)
    return new if s is None else cv * (1 - s[0][..., None]) + new * s[0][..., None]


def hill(pts):
    im = Image.new("L", (N, N))
    ImageDraw.Draw(im).polygon([(x * U, y * U) for x, y in pts], fill=255)
    a = np.asarray(im).astype(np.float32) / 255
    return np.clip((soft(a, 26) - 0.5) * 14 + 0.5, 0, 1)      # rounded peaks


def draw(n):
    cv = np.zeros((N, N, 4), np.float32)
    sq, ci = B(50, 50, 40, 40, 17), C(50, 50, 43)
    if n == "gallery_1":
        cv = solid(cv, sq, "#FFB52E", "#FF2E7E")
        cv = solid(cv, C(60, 36, 12), "#FFF27A", "#FFC21F")
        cv = pane(cv, (hill([(-14, 104), (34, 40), (84, 104)]) * sq[0], 36, 72, 30), "#8A6BFF", 0.52)
        cv = pane(cv, (hill([(34, 104), (70, 56), (112, 104)]) * sq[0], 68, 80, 26), "#FFFFFF", 0.40)
    elif n == "gallery_2":
        cv = drawing(cv, PETALS, N / 2, N / 2, N * 0.66)
        cv = pane(cv, C(50, 50, 13), "#FFFFFF", 0.50)
    elif n == "gallery_3":
        cv = solid(cv, B(61, 39, 31, 31, 13), "#FF7AB8", "#F01F7A")
        front = B(41, 59, 34, 34, 14)
        cv = pane(cv, front, "#FFFFFF", 0.42)
        cv = svg(cv, lg("a", (0, "#35C8FF"), (1, "#2450FF"), x2=0) + '<path fill="url(#a)" d="M12 86 32 58a5 5 0 0 1 8 0l10 14 5-6a5 5 0 0 1 8 0l16 20v8H12z"/><circle cx="55" cy="44" r="6" fill="#FFC21F"/>', B(41, 59, 30, 30, 11))
    elif n == "gemini_1":
        cv = svg(cv, lg("a", (0, "#19C2FF"), (.5, "#5B5BFF"), (1, "#FF4FA8")) + star(46, 52, 1.22, "url(#a)"))
        cv = pane(cv, C(74, 27, 14), "#FFFFFF", 0.34)
        cv = svg(cv, star(74, 27, .27, "#FFFFFF"))
    elif n == "gemini_2":
        cv = solid(cv, ci, "#2C3354", "#0A0C18")
        cv = svg(cv, f'<g transform="translate(-2 -2) scale(1.04)">{MULTI.replace(chr(34) + "c" + chr(34), chr(34) + "cc" + chr(34)).replace("#c)", "#cc)")}</g>')
    elif n == "gemini_3":
        cv = solid(cv, C(62, 38, 31), "#FF6AC2", "#7A2BFF")
        cv = pane(cv, C(41, 59, 34), "#3F7BFF", 0.46)
        cv = svg(cv, star(41, 59, .66, "#FFFFFF"))
    elif n == "youtube_1":
        cv = solid(cv, B(50, 50, 44, 32, 15), "#FF4B4B", "#E00020")
        cv = pane(cv, C(50, 50, 19), "#FFFFFF", 0.26)
        cv = svg(cv, play(51.5, 50, .38, "#FFFFFF"))
    elif n == "youtube_2":
        cv = solid(cv, ci, "#FF5050", "#D8001E")
        cv = pane(cv, low(ci, 54), "#FFFFFF", 0.28)
        cv = svg(cv, play(52.5, 50, .66, "#FFFFFF"))
    elif n == "youtube_3":
        cv = solid(cv, B(58, 40, 34, 25, 12), "#FF4B4B", "#D8001E")
        cv = pane(cv, B(43, 60, 35, 26, 12), "#FFFFFF", 0.55)
        cv = svg(cv, lg("a", (0, "#FF4B4B"), (1, "#D8001E"), x2=0) + play(44.5, 60, .50, "url(#a)"))
    elif n == "music_1":
        cv = solid(cv, sq, "#FF5A8A", "#7A2BFF")
        cv = pane(cv, low(sq, 54), "#FFFFFF", 0.24)
        cv = svg(cv, f'<path fill="#FFFFFF" d="{NOTES}"/>')
    elif n == "music_2":
        cv = solid(cv, C(62, 50, 32), "#34384C", "#0B0C14")
        cv = svg(cv, '<g fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width=".9"><circle cx="62" cy="50" r="27"/><circle cx="62" cy="50" r="22"/><circle cx="62" cy="50" r="17"/></g><circle cx="62" cy="50" r="10" fill="#FF3B5E"/><circle cx="62" cy="50" r="2.500" fill="#FFFFFF"/>')
        cv = pane(cv, B(36, 50, 29, 33, 11), "#FF6A8A", 0.50, 24)
        cv = svg(cv, f'<g transform="translate(-1 11) scale(.76)"><path fill="#FFFFFF" d="{NOTES}"/></g>')
    elif n == "music_3":
        cv = svg(cv, lg("a", (0, "#FFC02E"), (1, "#FF3B5E"), x2=0) + '<path d="M17 62V50a33 33 0 0 1 66 0v12" fill="none" stroke="url(#a)" stroke-width="10" stroke-linecap="round"/>')
        for x in (22, 78):
            cv = solid(cv, B(x + (3 if x < 50 else -3), 69, 9, 17, 8), "#FF6A3B", "#E8145A")
            cv = pane(cv, B(x - (3 if x < 50 else -3), 69, 9, 14, 8), "#FFFFFF", 0.42, 20)
    elif n == "ultra_player_1":
        cv = solid(cv, C(62, 40, 31), "#3FA0FF", "#0B3BE8")
        cv = pane(cv, C(43, 58, 34), "#FF2B44", 0.62)
        cv = svg(cv, play(45, 58, .52, "#FFFFFF"))
    elif n == "ultra_player_2":
        cv = solid(cv, (ci[0] * (XX < N / 2), 50, 50, 43), "#4FA8FF", "#0B3BE8")
        cv = solid(cv, (ci[0] * (XX >= N / 2), 50, 50, 43), "#FF5B5B", "#D8001E")
        cv = pane(cv, C(50, 50, 27), "#FFFFFF", 0.24, 40)
        cv = svg(cv, play(52, 50, .52, "#FFFFFF"))
    elif n == "bitchord_1":
        cv = solid(cv, sq, "#B45BFF", "#3A2BF0")
        cv = pane(cv, low(sq, 54), "#FFFFFF", 0.22)
        cv = svg(cv, "".join(f'<rect x="{22.5 + i * 12}" y="{50 - h / 2}" width="7.500" height="{h}" rx="3.750" fill="#FFFFFF"/>' for i, h in enumerate((20, 40, 58, 32, 16))))
    elif n == "bitchord_2":
        cv = solid(cv, C(62, 39, 31), "#FF6AB8", "#F01F6A")
        cv = pane(cv, C(42, 59, 34), "#6A3BFF", 0.58)
        cv = svg(cv, f'<g transform="translate(-8 9)">{big(f"<path fill={chr(34)}#FFFFFF{chr(34)} d={chr(34)}{NOTE}{chr(34)}/>", 2.3)}</g>')
    return cv


# drawing name -> file name
NAMES = {"gallery_1": "gallery_alt", "gallery_2": "gallery_alt2", "gallery_3": "gallery_alt3",
         "gemini_1": "gemini_alt", "gemini_2": "gemini_alt2", "gemini_3": "gemini_alt3",
         "youtube_1": "youtube_alt", "youtube_2": "youtube_alt2", "youtube_3": "youtube_alt3",
         "music_1": "music_alt", "music_2": "music_alt2", "music_3": "music_alt3",
         "ultra_player_1": "ultra_player_alt7", "ultra_player_2": "ultra_player_alt8",
         "bitchord_1": "bitchord_alt6", "bitchord_2": "bitchord_alt7"}


# ------------------------------------------------------------------ 5.3.2 additions
BLOSSOM = "".join(f'<rect x="40" y="23" width="20" height="35" rx="10" transform="rotate({i * 60} 50 50)"/>' for i in range(6))
ARROWS = '<path fill="#FF8A1F" d="M0 0l9 12-9 12z"/><path fill="#22B35E" d="M8 0l9 12-9 12z"/>'


def text(x, y, s, size, fill="#FFFFFF", weight=700):
    return f'<text x="{x}" y="{y}" font-family="Roboto" font-weight="{weight}" font-size="{size}" fill="{fill}" text-anchor="middle">{s}</text>'


def keys(x0, y0, w, h, colours):
    """Three rows of keys and a space bar inside the box."""
    out, kw, kh = "", (w - 6 * 2) / 7, (h - 5 * 2.2) / 4
    for r in range(3):
        for c in range(7 - (r == 2) * 2):
            x = x0 + 2 + c * (kw + 2) + (r == 2) * (kw + 2)
            out += f'<rect x="{x:.2f}" y="{y0 + 2 + r * (kh + 2.2):.2f}" width="{kw:.2f}" height="{kh:.2f}" rx="1.600" fill="{colours[(r * 7 + c) % len(colours)]}"/>'
    return out + f'<rect x="{x0 + 2 + 2 * (kw + 2):.2f}" y="{y0 + 2 + 3 * (kh + 2.2):.2f}" width="{3 * kw + 4:.2f}" height="{kh:.2f}" rx="1.600" fill="{colours[0]}"/>'


def phone(cv, top, bottom, visor, glyph):
    body = B(50, 50, 27, 45, 14)
    cv = solid(cv, body, top, bottom)
    cv = pane(cv, low(body, 50), "#FFFFFF", 0.42, 34)                 # frosted glass: the colour shows through, blurred
    cv = solid(cv, B(50, 19, 20, 5.8, 5.8), *visor)
    cv = svg(cv, '<circle cx="41" cy="19" r="3.300" fill="#05070F"/><circle cx="41" cy="19" r="1.600" fill="#2F5BD8"/>'
                 '<circle cx="51.500" cy="19" r="3.300" fill="#05070F"/><circle cx="51.500" cy="19" r="1.600" fill="#2F5BD8"/>'
                 '<circle cx="61" cy="19" r="1.700" fill="#FFF4D6"/>')
    return svg(cv, glyph)


def oneplus(cv, top, bottom, logo, lenses):
    """The back of a OnePlus 15 or 15R: a small square camera island in the top left corner and the 1+ mark."""
    body = B(50, 50, 27, 45, 14)
    cv = solid(cv, body, top, bottom)
    cv = pane(cv, low(body, 50), "#FFFFFF", 0.38, 34)
    island = B(37, 23, 10, 10, 4.500)
    cv = pane(cv, island, "#FFFFFF", 0.22, 20)
    dots = [(33.200, 19.200), (40.800, 19.200), (33.200, 26.800)][:lenses]
    body_ = "".join(f'<circle cx="{x}" cy="{y}" r="2.900" fill="#0A0B10"/><circle cx="{x}" cy="{y}" r="1.400" fill="#2F5BD8"/>' for x, y in dots)
    flash = (40.800, 26.800) if lenses == 3 else (40.800, 19.200 if lenses == 1 else 26.800)
    cv = svg(cv, body_ + f'<circle cx="{flash[0]}" cy="{flash[1]}" r="1.100" fill="#FFF4D6"/>')
    return svg(cv, f'<rect x="41.500" y="58" width="17" height="17" rx="3.500" fill="none" stroke="{logo}" stroke-width="2.200"/>' + text(48.600, 71.500, "1", 12, logo) + text(54.400, 66, "+", 8, logo))


CAM_LENS = ('<circle cx="50" cy="{y}" r="{r}" fill="#1C1F26"/><circle cx="50" cy="{y}" r="{k}" fill="#4A5A70"/>'
            '<path d="M44.500 {y}m-0.500 -4a8 8 0 0 1 9 -3" stroke="#AFC3DA" stroke-width="2.400" fill="none" stroke-linecap="round"/>')


def draw2(n):

    cv = np.zeros((N, N, 4), np.float32)
    sq, ci = B(50, 50, 40, 40, 17), C(50, 50, 43)
    if n in ("bhim_alt6", "bhim_alt7"):               # a card like the GPay icon, with a glass label
        navy = n == "bhim_alt6"
        card = B(57, 42, 37, 25, 8)
        cv = solid(cv, card, "#3346A8" if navy else "#FFA24A", "#141C55" if navy else "#F0601A")
        cv = svg(cv, f'<rect x="18" y="27" width="80" height="8" fill="{"#0B1240" if navy else "#B8400A"}" opacity=".75"/><g transform="translate(73 41) scale(.9)">{ARROWS if navy else ARROWS.replace("#FF8A1F", "#FFFFFF")}</g>', card)
        label = B(36, 63, 28, 14, 7)
        cv = pane(cv, label, "#FFFFFF" if navy else "#1FAF5A", 0.40 if navy else 0.55)
        cv = svg(cv, text(36, 68.200, "BHIM" if navy else "UPI", 14))
    elif n == "camera_alt12":                         # the Pixel phone with a blue G
        mono = re.sub(r'fill="[^"]*"', 'fill="#3B6FF0"', G)
        cv = phone(cv, "#8FB2FF", "#3D6BF0", ("#24347E", "#0B1240"), f'<g transform="translate(0 14)">{big(mono, 1.3)}</g>')
    elif n == "camera_alt13":
        cv = phone(cv, "#5A5F6E", "#16181F", ("#0A0B10", "#000000"), '<circle cx="50" cy="64" r="9" fill="none" stroke="#1B1D26" stroke-width="3.500"/><circle cx="50" cy="64" r="4.800" fill="#F01F36"/>')
    elif n == "camera_alt14":
        cv = phone(cv, "#FFC2AA", "#FF6A4A", ("#3A1E1A", "#170A08"), '<circle cx="50" cy="64" r="9.500" fill="#1C1E28"/><circle cx="50" cy="64" r="5.500" fill="#2F5BD8"/><circle cx="47.600" cy="61.600" r="1.700" fill="#FFFFFF"/><circle cx="59" cy="56" r="2.300" fill="#F01F36"/>')
    elif n == "camera_alt17":                         # a round lens: a teal ring with a grey slice, a dark glass lens
        cv = solid(cv, ci, "#2DD4AA", "#0B8F6E")
        cv = svg(cv, '<path d="M50 50L71.500 12.800A43 43 0 0 1 50 93z" fill="#B9BEC6"/>', ci)
        cv = pane(cv, C(50, 50, 27), "#16181E", 0.80)
        cv = svg(cv, '<circle cx="50" cy="50" r="13" fill="none" stroke="#FFFFFF" stroke-width="4.500"/><circle cx="50" cy="50" r="5.500" fill="#22C9A0"/>')
    elif n == "camera_alt18":                         # a Pixel style phone: blue top, camera bar, G on a grey frosted lower half
        body = B(50, 50, 27, 45, 14)
        cv = solid(cv, body, "#9DBBFF", "#4F7DF5")
        cv = pane(cv, low(body, 52), "#C8CCD4", 0.70, 34)
        cv = solid(cv, B(50, 22, 21, 6.500, 6.500), "#2A3A8A", "#101A55")
        mono = re.sub(r'fill="[^"]*"', 'fill="#3B6FF0"', G)
        cv = svg(cv, f'<g transform="translate(0 4)">{big(mono, 1.0)}</g>')
    elif n == "camera_alt19":                         # a light square with a grey frosted right half, a lens and a red dot
        cv = solid(cv, sq, "#F2F5FA", "#C9D2DE")
        half = (sq[0] * np.clip(XX - 51 * U, 0, 1), 70, 50, 40)
        cv = pane(cv, half, "#8E96A3", 0.55)
        cv = svg(cv, '<circle cx="50" cy="45" r="16" fill="#1C1F26"/><circle cx="50" cy="45" r="11" fill="#4A5A70"/>'
                     '<path d="M44 41a8 8 0 0 1 10-3" stroke="#AFC3DA" stroke-width="2.500" fill="none" stroke-linecap="round"/><circle cx="50" cy="71" r="2.800" fill="#F0303E"/>')
    elif n == "camera_alt15":                         # OnePlus backs
        cv = oneplus(cv, "#3FA383", "#0E4A38", "#FFFFFF", 2)      # 15R: two cameras
    elif n == "camera_alt16":
        cv = oneplus(cv, "#FF4B52", "#C4000F", "#FFFFFF", 3)      # 15: three cameras
    elif n == "seal_alt":
                             # YouTube downloaders: red, play and a download arrow
        cv = solid(cv, B(58, 40, 32, 24, 11), "#FF4B4B", "#D8001E")
        cv = svg(cv, play(66, 38, .26, "#FFFFFF"))
        cv = pane(cv, C(40, 62, 23), "#FFFFFF", 0.42)
        cv = svg(cv, '<path d="M40 50v17M32 60l8 8 8-8M30 74h20" stroke="#FFFFFF" stroke-width="4.500" fill="none" stroke-linecap="round" stroke-linejoin="round"/>')
    elif n == "newpipe_alt":
        cv = solid(cv, ci, "#FF5050", "#D8001E")
        cv = pane(cv, low(ci, 58), "#FFFFFF", 0.30)
        cv = svg(cv, play(53, 38, .44, "#FFFFFF") + '<path d="M50 63v12M43 70l7 7 7-7" stroke="#FFFFFF" stroke-width="4.500" fill="none" stroke-linecap="round" stroke-linejoin="round"/>')
    elif n == "snaptube_alt":
        cv = solid(cv, sq, "#FF5A7A", "#E0102B")
        cv = svg(cv, play(52.500, 38, .40, "#FFFFFF"))
        cv = pane(cv, B(50, 67, 26, 11, 11), "#FFFFFF", 0.50)
        cv = svg(cv, '<path d="M50 61v12M44 68l6 6 6-6" stroke="#E0102B" stroke-width="4" fill="none" stroke-linecap="round" stroke-linejoin="round"/>')
    elif n == "gboard_alt":                           # a frosted keycap with the G, and a frosted keypad
        cv = solid(cv, sq, "#4A90FF", "#1A4FD0")
        cv = pane(cv, B(50, 47, 24, 24, 9), "#FFFFFF", 0.50)
        cv = svg(cv, f'<g transform="translate(0 -3)">{big(G, 1.35)}</g><rect x="36" y="76" width="28" height="4.500" rx="2.250" fill="#FFFFFF" opacity=".9"/>')
    elif n == "gboard_alt2":
        cv = solid(cv, C(62, 38, 31), "#FF6A5A", "#E0102B")
        cv = pane(cv, C(41, 59, 34), "#3F7BFF", 0.55)
        cv = svg(cv, "".join(f'<rect x="{25 + c * 11.500}" y="{45 + r * 10}" width="8.500" height="7" rx="2" fill="#FFFFFF"/>' for r in range(2) for c in range(3)) + '<rect x="25" y="65" width="31.500" height="7" rx="2" fill="#FFFFFF"/>')
    elif n == "tata_1mg_alt":                         # a capsule behind, 1mg on the glass
        cv = svg(cv, lg("a", (0, "#FF9A4A"), (1, "#F0412B")) + '<rect x="44" y="12" width="26" height="56" rx="13" fill="url(#a)" transform="rotate(35 57 40)"/>')
        cv = pane(cv, C(43, 60, 31), "#FFFFFF", 0.48)
        cv = svg(cv, text(43, 67, "1mg", 20, "#F0412B"))
    elif n == "morphe_alt":
        cv = solid(cv, C(62, 38, 31), "#FF5A5A", "#E0102B")
        cv = pane(cv, C(41, 59, 34), "#3B7BFF", 0.58)
        cv = svg(cv, '<path d="M27 72V47l14 14 14-14v25" stroke="#FFFFFF" stroke-width="6.500" fill="none" stroke-linecap="round" stroke-linejoin="round"/>')
    elif n == "chatgpt_alt":
        cv = solid(cv, ci, "#2BD394", "#0E8A5A")
        cv = pane(cv, low(ci, 56), "#FFFFFF", 0.26)
        cv = svg(cv, f'<g fill="none" stroke="#FFFFFF" stroke-width="4.200">{BLOSSOM}</g>')
    elif n == "chatgpt_alt2":
        cv = solid(cv, C(62, 38, 31), "#3A3F4E", "#0D0F14")
        cv = pane(cv, C(41, 59, 34), "#10A37F", 0.58)
        cv = svg(cv, f'<g transform="translate(41 59) scale(.62) translate(-50 -50)" fill="none" stroke="#FFFFFF" stroke-width="6">{BLOSSOM}</g>')
    elif n == "copilot_alt":
        cv = svg(cv, lg("a", (0, "#2FD4FF"), (1, "#2B5BFF")) + lg("b", (0, "#FF7AC8"), (1, "#FF8A2B"))
                 + '<rect x="17" y="20" width="34" height="60" rx="17" fill="url(#a)" transform="rotate(-18 34 50)"/>'
                 + '<rect x="49" y="20" width="34" height="60" rx="17" fill="url(#b)" transform="rotate(-18 66 50)"/>')
        cv = pane(cv, C(50, 50, 15), "#FFFFFF", 0.40)
    # ---------------------------------------------------------- 5.5.0 additions
    elif n == "camera_alt20":                         # the light OnePlus camera, round
        cv = solid(cv, ci, "#F2F5FA", "#C9D2DE")
        cv = pane(cv, (ci[0] * np.clip(XX - 51 * U, 0, 1), 72, 50, 43), "#8E96A3", 0.55)
        cv = svg(cv, CAM_LENS.format(y=46, r=15, k=10.300) + '<circle cx="50" cy="71" r="2.800" fill="#F0303E"/>')
    elif n in ("camera_alt21", "camera_alt22"):       # double layer: a grey glass behind, the light camera in front
        square = n == "camera_alt21"
        back = B(61, 39, 28, 28, 11) if square else C(61, 39, 30)
        cv = solid(cv, back, "#9AA2AF", "#4E5562")
        front = B(42, 58, 30, 30, 12) if square else C(41, 59, 32)
        cv = pane(cv, front, "#FFFFFF", 0.80)
        cv = svg(cv, f'<g transform="translate(-8 8)">{CAM_LENS.format(y=46, r=13.500, k=9.300)}<circle cx="50" cy="68" r="2.600" fill="#F0303E"/></g>')
    elif n == "gboard_alt3":                          # dark keyboard: frosted keys under a G
        cv = solid(cv, sq, "#3A3F4E", "#12141A")
        cv = pane(cv, B(50, 63, 32, 19, 7), "#FFFFFF", 0.22)
        cv = svg(cv, f'<g transform="translate(0 -20)">{big(G, 1.0)}</g>' + keys(20, 48, 60, 30, ["#FFFFFF"]))
    elif n == "gboard_alt4":                          # white keyboard with keys in Google colours
        cv = solid(cv, sq, "#FFFFFF", "#DDE3EE")
        cv = pane(cv, low(sq, 50), "#4285F4", 0.18)
        cv = svg(cv, keys(18, 30, 64, 40, [BLUE, RED, YEL, GRN]))
    elif n == "gboard_alt5":                          # a round blue keycap with a frosted keypad
        cv = solid(cv, ci, "#5A9BFF", "#1A4FD0")
        cv = pane(cv, low(ci, 52), "#FFFFFF", 0.36)
        cv = svg(cv, f'<g transform="translate(0 -18)">{big(G, 1.05)}</g>' + keys(24, 54, 52, 24, ["#FFFFFF"]))
    elif n == "gboard_alt6":                          # double layer: warm glass behind, a blue frosted keypad in front
        cv = solid(cv, C(62, 38, 31), "#FFC24A", "#FF6A3A")
        cv = pane(cv, B(42, 58, 31, 26, 10), "#3F7BFF", 0.60)
        cv = svg(cv, keys(16, 41, 52, 32, ["#FFFFFF"]))
    elif n == "flow_alt3":                            # purple to pink, waves over a frosted lower half
        cv = solid(cv, ci, "#8A5CFF", "#F05BC0")
        cv = pane(cv, low(ci, 55), "#FFFFFF", 0.30)
        cv = svg(cv, WAVES.format("#FFFFFF", "#FFFFFF", "#FFFFFF"))
    elif n == "flow_alt4":                            # dark glass with bright waves
        cv = solid(cv, sq, "#2C2F48", "#0D0E1A")
        cv = pane(cv, C(50, 50, 30), "#7A5CFF", 0.30)
        cv = svg(cv, lg("a", (0, "#3AC8FF"), (1, "#7A5CFF")) + lg("b", (0, "#B08BFF"), (1, "#FF5BA8")) + lg("c", (0, "#FF6A9A"), (1, "#FFB04A"))
                 + WAVES.format("url(#a)", "url(#b)", "url(#c)"))
    elif n == "flow_alt5":                            # double layer: blue behind, pink frost in front
        cv = solid(cv, C(62, 38, 31), "#3A8BFF", "#5B3BE8")
        cv = pane(cv, C(41, 59, 34), "#FF5BA8", 0.55)
        cv = svg(cv, f'<g transform="translate(41 59) scale(.6) translate(-50 -50)">{WAVES.format("#FFFFFF", "#FFFFFF", "#FFFFFF")}</g>')
    elif n == "flow_alt6":                            # a white glass pill with colourful waves
        pill = B(50, 50, 24, 40, 24)
        cv = solid(cv, pill, "#FFFFFF", "#DDE3EE")
        cv = svg(cv, lg("a", (0, "#3A8BFF"), (1, "#7A5CFF")) + lg("b", (0, "#8A5CFF"), (1, "#F05BC0")) + lg("c", (0, "#FF6A9A"), (1, "#FFB04A"))
                 + f'<g transform="translate(50 50) scale(.62) translate(-50 -50)">{WAVES.format("url(#a)", "url(#b)", "url(#c)")}</g>')
    elif n in ("google_alt4", "google_alt5", "google_alt6", "google_alt7"):
        # like google_alt2, with a back layer right behind it at the top, 20% wider on each side
        back = {"google_alt4": ((0, "#7AA8FF"), (1, "#1F5FE0")),
                "google_alt5": ((0, BLUE), (0.34, RED), (0.67, YEL), (1, GRN)),
                "google_alt6": ((0, "#4A5060"), (1, "#101218")),
                "google_alt7": ((0, "#FF7A5A"), (1, "#FBBC05"))}[n]
        cv = svg(cv, lg("a", *back, x2=1, y2=0) + '<rect x="21" y="9" width="58" height="46" rx="20" fill="url(#a)"/>')
        cv = pane(cv, B(50, 52, 21, 39, 21), "#FFFFFF", 0.84, 30)
        cv = svg(cv, f'<g transform="translate(0 -20)">{big(G, 1.45)}</g><g transform="translate(25.500 47.500) scale(.49)">{LENS}</g>')
    return cv


NEW = ["bhim_alt6", "bhim_alt7", "camera_alt12", "camera_alt13", "camera_alt14", "camera_alt15", "camera_alt16", "camera_alt17", "camera_alt18", "camera_alt19", "seal_alt", "newpipe_alt", "snaptube_alt",
       "gboard_alt", "gboard_alt2", "tata_1mg_alt", "morphe_alt", "chatgpt_alt", "chatgpt_alt2", "copilot_alt",
       "camera_alt20", "camera_alt21", "camera_alt22", "gboard_alt3", "gboard_alt4", "gboard_alt5", "gboard_alt6",
       "flow_alt3", "flow_alt4", "flow_alt5", "flow_alt6", "google_alt4", "google_alt5", "google_alt6", "google_alt7"]
NAMES.update({n: n for n in NEW})


def one(n):
    save((draw2 if n in NEW else draw)(n), f"{DRAW}/{NAMES[n]}.webp", 432)
    return NAMES[n]
