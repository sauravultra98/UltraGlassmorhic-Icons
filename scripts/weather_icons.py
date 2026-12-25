"""Layered glass weather icons: vivid shapes behind a sheet of frosted glass."""
import os
import sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from art import N, XX, YY, disc, rbox, ramp, over, frost, rim, soft, save, drawing, rgb

SUN, HOT = ("#FFD21F", "#FF7A00"), ("#FF8A00", "#FF2E63")
SKY, SEA = ("#1FC8FF", "#1557FF"), ("#22E0FF", "#0A8CFF")
NIGHT, PLUM = ("#8E5BFF", "#3A1FE0"), ("#B14BFF", "#5A17E6")


def u(v):
    return v * N / 100


def cloud(cx, cy, s):
    """Mask of a cloud whose width is 2 * s, in percent of the canvas."""
    f = lambda x, y, r: disc(u(cx + x * s), u(cy + y * s), u(r * s))
    return np.maximum.reduce([f(-0.50, 0.14, 0.42), f(0.02, -0.16, 0.56), f(0.56, 0.12, 0.44), rbox(u(cx), u(cy + 0.32 * s), u(0.92 * s), u(0.25 * s), u(0.25 * s))])


def solid(cv, m, cx, cy, r, pair):
    cv = over(cv, m, ramp(u(cx), u(cy), u(r), rgb(pair[0]), rgb(pair[1])))
    cv = over(cv, m * np.clip((u(cy) - YY) / u(r), 0, 1), (1, 1, 1), 0.20)
    return rim(cv, m, u(cx), u(cy), u(r), 0.6)


def pane(cv, m, cx, cy, r, tint=(1, 1, 1), body=0.42):
    return frost(cv, m, u(cx), u(cy), u(r), tint, body, 30)


def sun(cv, cx, cy, r, rays=True):
    if rays:
        body = "".join(f'<rect x="46.200" y="3" width="7.600" height="15" rx="3.800" fill="url(#a)" transform="rotate({i * 45} 50 50)"/>' for i in range(8))
        cv = drawing(cv, f'<linearGradient id="a" gradientUnits="userSpaceOnUse" x1="50" y1="3" x2="50" y2="18"><stop stop-color="{HOT[1]}"/><stop offset="1" stop-color="{HOT[0]}"/></linearGradient>' + body, u(cx), u(cy), u(r * 1.78))
    return solid(cv, disc(u(cx), u(cy), u(r)), cx, cy, r, SUN)


def moon(cv, cx, cy, r):
    m = disc(u(cx), u(cy), u(r)) * (1 - disc(u(cx + r * 0.52), u(cy - r * 0.42), u(r * 0.80)))
    return solid(cv, m, cx, cy, r, ("#FFE45C", "#FF9A1F"))


def drops(cv, y, colours):
    for x, dy, c in zip((31, 50, 69), (0, 5, 0), colours):
        cv = drawing(cv, f'<linearGradient id="a" x2="0" y2="1"><stop stop-color="{c[0]}"/><stop offset="1" stop-color="{c[1]}"/></linearGradient><path fill="url(#a)" d="M50 8C62 32 78 46 78 64a28 28 0 0 1-56 0C22 46 38 32 50 8Z"/><ellipse cx="40" cy="62" rx="6" ry="10" fill="#FFFFFF" opacity=".55"/>', u(x), u(y + dy), u(10.5))
    return cv


def draw(kind):
    cv = np.zeros((N, N, 4), np.float32)
    if kind == "sun":
        cv = sun(cv, 50, 50, 26)
        cv = pane(cv, disc(u(59), u(59), u(20)), 59, 59, 20, (1, 0.93, 0.75), 0.26)
    elif kind == "moon":
        cv = solid(cv, disc(u(56), u(44), u(33)), 56, 44, 33, NIGHT)
        cv = moon(cv, 54, 45, 23)
        cv = pane(cv, disc(u(37), u(65), u(23)), 37, 65, 23, (0.86, 0.82, 1), 0.34)
        for x, y, r in ((79, 24, 3.2), (72, 60, 2.2)):
            cv = over(cv, disc(u(x), u(y), u(r)), (1, 1, 1))
    elif kind in ("partly", "partly_night"):
        cv = sun(cv, 62, 37, 21) if kind == "partly" else moon(solid(cv, disc(u(62), u(37), u(28)), 62, 37, 28, NIGHT), 63, 36, 18)
        cv = pane(cv, cloud(44, 63, 36), 44, 63, 30, (1, 1, 1), 0.64)
    else:
        back = {"cloud": SKY, "rain": SKY, "snow": SEA, "storm": PLUM, "fog": ("#5BD6FF", "#6A6BFF")}[kind]
        y = 50 if kind == "cloud" else 38
        cv = solid(cv, cloud(60, y - 9, 33), 60, y - 9, 30, back)
        cv = pane(cv, cloud(44, y + 7, 36), 44, y + 7, 30, (0.96, 0.98, 1), 0.62)
        if kind == "rain":
            cv = drops(cv, 77, [("#5BE4FF", "#0A6CFF")] * 3)
        elif kind == "snow":
            arm = "".join(f'<path d="M50 50V12M50 26 39 16M50 26 61 16" transform="rotate({i * 60} 50 50)"/>' for i in range(6))
            for x, dy in ((31, 0), (50, 6), (69, 0)):
                cv = drawing(cv, f'<g fill="none" stroke="#2FD4FF" stroke-width="11" stroke-linecap="round">{arm}</g><g fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round">{arm}</g>', u(x), u(77 + dy), u(10.5))
        elif kind == "storm":
            cv = drawing(cv, '<linearGradient id="a" x2="0" y2="1"><stop stop-color="#FFE83A"/><stop offset="1" stop-color="#FF7A00"/></linearGradient><path fill="url(#a)" stroke="#FFF6C0" stroke-width="2" stroke-linejoin="round" d="M57 4 20 56h24l-9 40 45-56H53z"/>', u(50), u(70), u(24))
        elif kind == "fog":
            for x, q, w, c in ((46, 68, 30, ("#FF7AD0", "#8A5BFF")), (56, 78, 28, ("#4FD8FF", "#2F7BFF")), (44, 88, 22, ("#FFB84A", "#FF5B8A"))):
                m = rbox(u(x), u(q), u(w), u(3.3), u(3.3))
                cv = over(cv, m, ramp(u(x), u(q), u(w), rgb(c[0]), rgb(c[1])), 0.92)
    return cv


KINDS = ["sun", "partly", "cloud", "rain", "storm", "snow", "fog", "moon", "partly_night"]


def one(job):
    kind, folder = job
    cv = draw(kind)
    ys, xs = np.where(cv[:, :, 3] > 0.25)               # same visible size for all, centred
    x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
    side = max(x1 - x0, y1 - y0) / 0.94
    from PIL import Image
    px = 288
    out = np.zeros((px, px, 4), np.float32)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    for c in range(4):
        out[:, :, c] = np.asarray(Image.fromarray(np.pad(cv[:, :, c], N // 2)).resize((px, px), Image.LANCZOS, box=(cx - side / 2 + N // 2, cy - side / 2 + N // 2, cx + side / 2 + N // 2, cy + side / 2 + N // 2)))
    save(out, os.path.join(folder, f"wx_{kind}.webp"))


if __name__ == "__main__":
    os.makedirs(sys.argv[1], exist_ok=True)
    with ProcessPoolExecutor() as p:
        list(p.map(one, [(k, sys.argv[1]) for k in KINDS]))
