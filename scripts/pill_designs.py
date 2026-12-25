"""Hand-drawn frosted pills. Each has a part behind the glass (seen blurred in the lower half) and a part in front."""
import os, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image, ImageDraw
from art import N, YY, DRAW, rbox, ramp, over, frost, rim, save, drawing, font, rgb
from designs import g, big, STAR, PLAY, NOTE, BLUE, RED, YEL, GRN
import pills

CLIP = '<clipPath id="pill"><rect x="12.100" y="0" width="75.800" height="100" rx="37.900"/></clipPath>'


def lg(i, *stops, x1=0, y1=0, x2=1, y2=1):
    return f'<linearGradient id="{i}" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">' + "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in stops) + "</linearGradient>"


def star(cx, cy, s, fill, extra=""):
    return f'<path d="{STAR}" fill="{fill}" transform="translate({cx - 50 * s} {cy - 50 * s}) scale({s})" {extra}/>'


def play(cx, cy, s, fill, extra=""):
    return f'<path d="{PLAY}" fill="{fill}" transform="translate({cx - 56 * s} {cy - 50 * s}) scale({s})" {extra}/>'


PETALS = "".join(f'<ellipse cx="50" cy="35" rx="9.500" ry="16" fill="{c}" opacity=".88" transform="rotate({i * 45} 50 50)"/>' for i, c in enumerate(("#FF3B4E", "#FF8A1F", "#FFC81F", "#3DDC6B", "#17C8D8", "#2F7BFF", "#7A4BFF", "#F03BB8")))
NOTES = "M38 70a9.500 8 0 1 1-4-6.500V34a4 4 0 0 1 3-3.900l28-7a4 4 0 0 1 5 3.900v36a9.500 8 0 1 1-6-7.400V40l-26 6.500z"
EQ = "".join(f'<rect x="{25.500 + i * 10}" y="{50 - h / 2}" width="6.500" height="{h}" rx="3.250" fill="url(#a)"/>' for i, h in enumerate((18, 36, 54, 30, 16)))
MULTI = f'<clipPath id="c"><path d="{STAR}"/></clipPath><g transform="translate(5 5) scale(.9)"><g clip-path="url(#c)"><path fill="{BLUE}" d="M0 0h100v100H0z"/><path fill="{RED}" d="M26 0h48v43H26z"/><path fill="{YEL}" d="M0 28h43v44H0z"/><path fill="{GRN}" d="M26 57h48v43H26z"/><circle cx="52" cy="50" r="11" fill="{BLUE}"/></g></g>'

# name: (glass colour, behind, in front)
SETS = [("Gallery", [
    ("gallery_p1", "#5B6BFF", lg("a", (0, "#FFD21F"), (1, "#FF3B6B"), x2=0) + '<circle cx="50" cy="40" r="19" fill="url(#a)"/>',
     CLIP + lg("b", (0, "#5BC8FF"), (1, "#2B4BFF"), x2=0) + lg("c", (0, "#A04BFF"), (1, "#4A1FD8"), x2=0) + '<g clip-path="url(#pill)"><path fill="url(#b)" opacity=".92" d="M4 88 32 55a5 5 0 0 1 8 0l34 45H4z"/><path fill="url(#c)" opacity=".94" d="M34 100 60 64a5 5 0 0 1 8 0l30 36z"/></g>'),
    ("gallery_p2", "#FF8AC8", "", PETALS + '<circle cx="50" cy="50" r="6.500" fill="#FFFFFF"/>'),
    ("gallery_p3", "#4FB4FF", '<rect x="29" y="25" width="42" height="42" rx="10" fill="#FF5B9A" transform="rotate(-14 50 46)"/>',
     lg("a", (0, "#3BC8FF"), (1, "#2B5BFF"), x2=0) + lg("b", (0, "#3BE08A"), (1, "#0EA06A"), x2=0) + '<clipPath id="k"><rect x="28" y="33" width="44" height="42" rx="10"/></clipPath><rect x="26" y="31" width="48" height="46" rx="12" fill="#FFFFFF"/><g clip-path="url(#k)"><path fill="url(#a)" d="M28 33h44v42H28z"/><circle cx="60" cy="45" r="5.500" fill="#FFE04A"/><path fill="url(#b)" d="M24 76 42 54l11 13 6-6 18 16z"/></g>')]),
  ("Gemini", [
    ("gemini_p1", "#7A8BFF", "", lg("a", (0, "#1F9BFF"), (.5, "#7A5BFF"), (1, "#FF5BB0")) + star(48, 53, .80, "url(#a)") + star(70, 26, .26, "url(#a)")),
    ("gemini_p2", "#8AB4F8", "", MULTI),
    ("gemini_p3", "#6A5BFF", lg("a", (0, "#22C8FF"), (.5, "#4B5BFF"), (1, "#C84BFF")) + star(50, 50, 1.02, "url(#a)"), star(50, 50, .46, "#FFFFFF"))]),
  ("YouTube", [
    ("youtube_p1", "#FF6A78", "", lg("a", (0, "#FF4B55"), (1, "#E0001F"), x2=0) + '<rect x="21" y="30" width="58" height="40" rx="13" fill="url(#a)"/>' + play(51, 50, .36, "#FFFFFF")),
    ("youtube_p2", "#FF4B5B", lg("a", (0, "#FF5B5B"), (1, "#E0001F"), x2=0) + '<circle cx="50" cy="50" r="28" fill="url(#a)"/>', play(51, 50, .50, "#FFFFFF")),
    ("youtube_p3", "#FF6A78", "", lg("a", (0, "#FF5B5B"), (1, "#DC001C"), x2=0) + play(51, 40, .68, "url(#a)") + '<rect x="25" y="73" width="50" height="5" rx="2.500" fill="#FFFFFF" opacity=".85"/><rect x="25" y="73" width="28" height="5" rx="2.500" fill="#E8001F"/><circle cx="53" cy="75.500" r="5" fill="#E8001F" stroke="#FFFFFF" stroke-width="1.800"/>')]),
  ("Music", [
    ("music_p1", "#FF6AA0", "", lg("a", (0, "#FF3B7A"), (1, "#7A3BFF")) + f'<path fill="url(#a)" d="{NOTES}"/>'),
    ("music_p2", "#FF6A5B", '<circle cx="50" cy="50" r="30" fill="#1A1B26"/>',
     lg("a", (0, "#FF8A3B"), (1, "#FF1F5B")) + '<circle cx="50" cy="50" r="30" fill="#14151F" opacity=".78"/><g fill="none" stroke="#FFFFFF" stroke-opacity=".20" stroke-width="1"><circle cx="50" cy="50" r="25.500"/><circle cx="50" cy="50" r="21"/><circle cx="50" cy="50" r="16.500"/></g><g fill="none" stroke="#FFFFFF" stroke-opacity=".55" stroke-width="2.200" stroke-linecap="round"><path d="M31 37a23 23 0 0 1 11-9M69 63a23 23 0 0 1-11 9"/></g><circle cx="50" cy="50" r="11.500" fill="url(#a)"/><circle cx="50" cy="50" r="3" fill="#FFFFFF"/>'),
    ("music_p3", "#FF9A3B", "", lg("a", (0, "#FFB01F"), (1, "#FF3B4E"), x2=0) + big('<path fill="url(#a)" d="M12 3a9 9 0 0 0-9 9v7a2 2 0 0 0 2 2h4v-8H5v-1a7 7 0 0 1 14 0v1h-4v8h4a2 2 0 0 0 2-2v-7a9 9 0 0 0-9-9z"/>', 3.0))]),
  ("Ultra Player", [
    ("ultra_player_p1", "#3B7BFF", "", lg("a", (0, "#FF5B5B"), (1, "#E0001F"), x2=0) + lg("b", (0, "#4FA8FF"), (1, "#0B4BE8"), x2=0) + play(43, 50, .74, "url(#b)") + play(56, 50, .74, "url(#a)", 'stroke="#FFFFFF" stroke-width="4"')),
    ("ultra_player_p2", "#2F6BFF", '<path fill="#FF2F45" d="M50 21a29 29 0 0 1 0 58z"/><path fill="#1F6BFF" d="M50 21a29 29 0 0 0 0 58z"/>', play(52, 50, .50, "#FFFFFF"))]),
  ("BitChord", [
    ("bitchord_p1", "#8B6BFF", "", lg("a", (0, "#FF4BA0"), (1, "#5B3BFF"), x2=0) + EQ),
    ("bitchord_p2", "#7A4BFF", lg("a", (0, "#C04BFF"), (1, "#2F4BFF")) + '<circle cx="50" cy="50" r="29" fill="url(#a)"/>', big(f'<path fill="#FFFFFF" d="{NOTE}"/>', 1.9))])]
PLAYERS = ["spotify", "youtube_music", "apple_music", "amazon_music", "rocket_player", "retro_music"]


def one(job):
    (name, glass, back, front), folder = job
    c, r, w = N / 2, N * 0.455, N * 0.345
    cv = np.zeros((N, N, 4), np.float32)
    m = rbox(c, c, w, r, w)
    cv = rim(over(cv, m, ramp(c, c, r, (1, 1, 1), (0.88, 0.90, 0.95))), m, c, c, r)
    if back:
        cv = drawing(cv, back, c, c, r)
    cv = frost(cv, m * np.clip(YY - (c + N * 0.012), 0, 1), c, c + r / 2, r / 2, rgb(glass), 0.40, 24)
    save(drawing(cv, front, c, c, r), f"{folder}/{name}.webp", 432)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    with ProcessPoolExecutor() as p:
        list(p.map(one, [(d, folder) for _, ds in SETS for d in ds]))
        list(p.map(pills.one, [(n, folder) for n in PLAYERS]))
    s, sh = 250, Image.open(f"{DRAW}/wp_08_dark_frost.webp").convert("RGB").resize((1080, 2060))
    d = ImageDraw.Draw(sh)

    def put(n, x, y, z=s):
        im = Image.open(f"{folder}/{n}.webp").convert("RGBA").resize((z, z), Image.LANCZOS)
        sh.paste(im, (int(x), int(y)), im)
    for i, (label, ds) in enumerate(SETS[:4]):
        d.text((40, 60 + i * 330 + 125), label, font=font("Medium", 40), fill="white", anchor="lm")
        for j, e in enumerate(ds):
            put(e[0], 270 + j * 260, 60 + i * 330)
    for i, (label, ds) in enumerate(SETS[4:]):
        d.text((40 + i * 520, 1400), label, font=font("Medium", 36), fill="white")
        for j, e in enumerate(ds):
            put(e[0], 30 + i * 520 + j * 235, 1455, 230)
    d.text((40, 1740), "More music players", font=font("Medium", 36), fill="white")
    for i, n in enumerate(PLAYERS):
        put(n, 20 + i * 174, 1800, 170)
        d.text((105 + i * 174, 1995), n.replace("_", " ").title(), font=font("Regular", 21), fill="white", anchor="mm")
    sh.save("_review/special-pills.png")
