"""Layered glass icons without a white plate: vivid shapes, sheets of frosted glass, then the symbol."""
import os, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image, ImageDraw
from art import N, XX, YY, DRAW, disc, rbox, ramp, over, frost, rim, save, drawing, font, rgb
from designs import STAR, PLAY, NOTE
from pill_designs import lg, star, play, PETALS, NOTES, MULTI, big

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
    from art import soft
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


def one(job):
    n, folder = job
    save(draw(n), f"{folder}/{n}.webp", 432)


SETS = [("Gallery", "gallery", 3), ("Gemini", "gemini", 3), ("YouTube", "youtube", 3), ("Music", "music", 3), ("Ultra Player", "ultra_player", 2), ("BitChord", "bitchord", 2)]
if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    with ProcessPoolExecutor() as p:
        list(p.map(one, [(f"{k}_{i + 1}", folder) for _, k, c in SETS for i in range(c)]))
    sh = Image.open(f"{DRAW}/wp_08_dark_frost.webp").convert("RGB").resize((1080, 1680))
    d = ImageDraw.Draw(sh)
    for j, (label, k, c) in enumerate(SETS):
        y = 30 + j * 272
        d.text((40, y + 115), label, font=font("Medium", 38), fill="white", anchor="lm")
        for i in range(c):
            im = Image.open(f"{folder}/{k}_{i + 1}.webp").convert("RGBA").resize((230, 230), Image.LANCZOS)
            sh.paste(im, (300 + i * 255, y), im)
    sh.save("_review/new-icons.png")
