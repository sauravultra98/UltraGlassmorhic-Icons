#!/usr/bin/env python3
"""Artwork steps for the pack. Needs: pip install pillow numpy cairosvg

  python scripts/art.py sizes      give every icon the same visible size
  python scripts/art.py sizes:_v4  only one style (use sizes: for the first one)
  python scripts/art.py cameras    draw the round white camera icons
  python scripts/art.py designs    draw the icons in designs.py
  python scripts/art.py fit        give the drawn icons the shared size
  python scripts/art.py widgets    draw the previews of the search and plain frosted widgets
"""
import io
import os
import re
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app", "src", "main", "res")
DRAW = os.path.join(RES, "drawable-nodpi")
STYLES = ["", "_v2", "_v3", "_v4", "_v7", "_v10"]

# ------------------------------------------------------------------ sizes
# Visible size as a share of the canvas: the middle of width and height, and the most the longer side may take.
SIZE = {"": 0.865, "_v2": 0.865, "_v3": 0.865, "_v4": 0.895, "_v7": 0.875, "_v10": 0.865}
LONGEST = 0.93


def style_of(name):
    m = re.search(r"_v\d+$", name)
    return m.group(0) if m and m.group(0) in SIZE else ""


def visible(alpha):
    ys, xs = np.where(alpha >= 60)
    return (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1) if len(xs) else None


def even(name):
    path = os.path.join(DRAW, name + ".webp")
    if not os.path.exists(path):
        return name, None
    im = Image.open(path).convert("RGBA")
    n = im.size[0]
    box = visible(np.asarray(im)[:, :, 3])
    if box is None or im.size[1] != n:
        return name, None
    w, h = box[2] - box[0], box[3] - box[1]
    k = min(SIZE[style_of(name)] * n / (w * h) ** 0.5, LONGEST * n / max(w, h))
    cx, cy = (box[0] + box[2]) / 2, (box[1] + box[3]) / 2
    if abs(k - 1) < 0.012 and abs(cx - n / 2) < 2 and abs(cy - n / 2) < 2:
        return name, 1.0
    a = np.asarray(im).astype(np.float32) / 255
    a[:, :, :3] *= a[:, :, 3:]                      # premultiplied, so edges stay clean
    m = max(1, round(n * k))
    left, top = round(n / 2 - cx * k), round(n / 2 - cy * k)
    out = np.zeros((n, n, 4), np.float32)
    for c in range(4):
        small = np.asarray(Image.fromarray(a[:, :, c]).resize((m, m), Image.LANCZOS))
        x0, y0, x1, y1 = max(0, left), max(0, top), min(n, left + m), min(n, top + m)
        out[y0:y1, x0:x1, c] = small[y0 - top:y1 - top, x0 - left:x1 - left]
    save(out, path)
    return name, k


def save(pre, path, size=None):
    """Writes a premultiplied float image."""
    pre = np.clip(pre, 0, 1)
    al = pre[:, :, 3:]
    rgb = np.where(al > 0.002, pre[:, :, :3] / np.maximum(al, 0.002), 0)
    im = Image.fromarray((np.clip(np.concatenate([rgb, al], 2), 0, 1) * 255 + 0.5).astype(np.uint8), "RGBA")
    if size and size != im.size[0]:
        im = im.convert("RGBa").resize((size, size), Image.LANCZOS).convert("RGBA")
    im.save(path, quality=92, alpha_quality=100, method=4)


def names():
    text = open(os.path.join(RES, "values", "icon_pack.xml"), encoding="utf-8").read()
    return re.findall(r"<item>(.*?)</item>", text.split("</string-array>")[0])


def sizes(only=None):
    todo = [b + s for b in names() for s in STYLES if only is None or s == only]
    with ProcessPoolExecutor() as p:
        done = [r for r in p.map(even, todo, chunksize=40) if r[1]]
    ks = np.array([k for _, k in done])
    print(f"{len(done)} icons checked, {(ks != 1).sum()} resized, scale {ks.min():.2f} to {ks.max():.2f}")


# ------------------------------------------------------------------ cameras
N = 1024
YY, XX = np.mgrid[0:N, 0:N].astype(np.float32) + 0.5
RED, INK = (0.93, 0.10, 0.16), (0.09, 0.10, 0.14)


def disc(cx, cy, r):
    return np.clip(r - np.hypot(XX - cx, YY - cy) + 0.5, 0, 1)


def ring(cx, cy, r, w):
    return np.clip(w / 2 - np.abs(np.hypot(XX - cx, YY - cy) - r) + 0.5, 0, 1)


def rbox(cx, cy, hw, hh, r):
    dx, dy = np.abs(XX - cx) - hw + r, np.abs(YY - cy) - hh + r
    return np.clip(r - (np.hypot(np.maximum(dx, 0), np.maximum(dy, 0)) + np.minimum(np.maximum(dx, dy), 0)) + 0.5, 0, 1)


def ramp(cx, cy, r, a, b):
    t = np.clip(((XX - cx) + (YY - cy)) / (2.8 * r) + 0.5, 0, 1)[..., None]
    return np.array(a, np.float32) * (1 - t) + np.array(b, np.float32) * t


def over(cv, mask, colour, alpha=1.0):
    m = (mask * alpha)[..., None]
    colour = np.broadcast_to(np.asarray(colour, np.float32), cv.shape[:2] + (3,))
    return np.concatenate([colour, np.ones(cv.shape[:2] + (1,), np.float32)], 2) * m + cv * (1 - m)


def box(a, r):
    """Mean over 2r + 1 rows, with nothing beyond the edge."""
    c = np.cumsum(np.pad(a, ((r + 1, r), (0, 0))), 0, dtype=np.float64)
    return ((c[2 * r + 1:] - c[:-2 * r - 1]) / (2 * r + 1)).astype(np.float32)


def soft(img, r):
    if img.ndim == 3:
        return np.dstack([soft(img[:, :, c], r) for c in range(img.shape[2])])
    r = max(1, round(r * 0.8))
    for _ in range(3):
        img = box(box(img, r).T, r).T
    return img


def rim(cv, mask, cx, cy, r, strength=0.9):
    edge = np.clip(mask - soft(mask, 4), 0, 1) * 2
    light = np.clip(0.62 - ((XX - cx) + (YY - cy)) / (3.2 * r), 0.25, 1)
    return over(cv, np.clip(edge * light, 0, 1), (1, 1, 1), strength)


def frost(cv, mask, cx, cy, r, tint, body, blur=34):
    """A sheet of frosted glass over what is already drawn."""
    shade = soft(mask, 16) * (1 - mask)
    cv = over(cv, shade * np.clip(cv[:, :, 3], 0, 1), (0.05, 0.05, 0.15), 0.30)
    m = mask[..., None]
    cv = soft(cv, blur) * m + cv * (1 - m)
    cv = over(cv, mask, tint, body)
    cv = over(cv, mask * np.clip((cy - YY) / r, 0, 1), (1, 1, 1), 0.16)
    return rim(cv, mask, cx, cy, r)


def lens(cv, cx, cy, r):
    cv = over(cv, disc(cx, cy, r), ramp(cx, cy, r, (0.25, 0.28, 0.36), (0.03, 0.03, 0.06)))
    cv = over(cv, disc(cx, cy, r * 0.70), ramp(cx, cy, r, (0.03, 0.04, 0.08), (0.13, 0.17, 0.34)))
    cv = over(cv, disc(cx, cy, r * 0.40), ramp(cx, cy, r * 0.4, (0.20, 0.34, 0.80), (0.04, 0.06, 0.20)))
    return over(cv, soft(disc(cx - r * 0.30, cy - r * 0.32, r * 0.15), 4), (1, 1, 1), 0.92)


def red(cv, cx, cy, r):
    cv = over(cv, disc(cx, cy, r), ramp(cx, cy, r, (1.0, 0.33, 0.33), (0.84, 0.0, 0.10)))
    return over(cv, soft(disc(cx - r * 0.3, cy - r * 0.35, r * 0.28), max(2, r * 0.08)), (1, 1, 1), 0.45)


def symbol(cv, kind, cx, cy, r):
    """What sits on the white disc of radius r."""
    if kind == 0:                                   # lens with a red dot beside it
        cv = lens(cv, cx, cy, r * 0.56)
        return red(cv, cx + r * 0.60, cy - r * 0.60, r * 0.115)
    if kind == 1:                                   # shutter button
        cv = over(cv, ring(cx, cy, r * 0.66, r * 0.085), INK)
        return red(cv, cx, cy, r * 0.40)
    if kind == 2:                                   # camera drawing
        cv = over(cv, np.maximum(rbox(cx, cy + r * 0.06, r * 0.60, r * 0.42, r * 0.15), rbox(cx, cy - r * 0.36, r * 0.25, r * 0.16, r * 0.08)), ramp(cx, cy, r * 0.6, (0.24, 0.26, 0.33), (0.07, 0.07, 0.11)))
        cv = over(cv, disc(cx, cy + r * 0.07, r * 0.275), (0.98, 0.98, 1))
        cv = lens(cv, cx, cy + r * 0.07, r * 0.205)
        return red(cv, cx + r * 0.42, cy - r * 0.17, r * 0.072)
    if kind == 3:                                   # wide lens with the red dot on the glass
        cv = lens(cv, cx, cy, r * 0.76)
        cv = over(cv, ring(cx, cy, r * 0.62, r * 0.016), (1, 1, 1), 0.35)
        return red(cv, cx + r * 0.33, cy + r * 0.33, r * 0.115)
    cv = over(cv, ring(cx, cy, r * 0.60, r * 0.20), ramp(cx, cy, r * 0.6, (0.80, 0.82, 0.88), (0.60, 0.63, 0.72)))   # soft ring
    cv = over(cv, disc(cx, cy, r * 0.44), ramp(cx, cy, r * 0.44, (0.97, 0.97, 1), (0.86, 0.88, 0.93)))
    return red(cv, cx, cy, r * 0.215)


def white(cv, cx, cy, r):
    m = disc(cx, cy, r)
    cv = over(cv, m, ramp(cx, cy, r, (1, 1, 1), (0.84, 0.86, 0.92)))
    return rim(cv, m, cx, cy, r)


def camera(job):
    kind, style, name = job
    cv = np.zeros((N, N, 4), np.float32)
    c = N / 2
    vivid = [((1.0, 0.36, 0.36), (0.80, 0.0, 0.12)), ((0.36, 0.39, 0.48), (0.07, 0.07, 0.11))][kind in (2, 3)]
    if style in ("", "_v2", "_v4"):
        r = N * (0.43 if style != "_v4" else 0.40)
        x = y = c if style != "_v4" else c - N * 0.045
        cv = symbol(white(cv, x, y, r), kind, x, y, r)
        if style == "_v2":
            m = disc(x, y, r * 1.0) * np.clip(YY - (c + r * 0.10), 0, 1)
            keep = cv.copy()
            cv = frost(cv, m, x, y, r, (1, 1, 1), 0.34, 22)
            dot = np.clip(symbol(np.zeros_like(cv), kind, x, y, r), 0, 1)
            cv = cv * (1 - 0.45 * m[..., None] * dot[:, :, 3:]) + keep * 0.45 * m[..., None] * dot[:, :, 3:]
        if style == "_v4":
            b = N * 0.155
            bx = by = c + N * 0.285
            cv = frost(cv, disc(bx, by, b), bx, by, b, (0.93, 0.93, 1), 0.50, 26)
            cv = red(cv, bx, by, b * 0.34)
    else:
        r = N * (0.325 if style != "_v7" else 0.345)
        off = N * (0.105 if style != "_v7" else 0.09)
        bx, by, fx, fy = c + off, c - off, c - off, c + off
        m = disc(bx, by, r)
        cv = rim(over(cv, m, ramp(bx, by, r, *vivid)), m, bx, by, r)
        cv = frost(cv, disc(fx, fy, r), fx, fy, r, (1, 1, 1), {"_v3": 0.50, "_v7": 0.30, "_v10": 0.84}[style], 40)
        if style == "_v7":
            cv = symbol(white(cv, fx, fy, r * 0.70), kind, fx, fy, r * 0.70)
        else:
            cv = symbol(cv, kind, fx, fy, r)
    save(cv, os.path.join(DRAW, name + ".webp"), 432)


CAMERAS = ["camera_alt7", "camera_alt8", "camera_alt9", "camera_alt10", "camera_alt11"]


def cameras():
    with ProcessPoolExecutor() as p:
        list(p.map(camera, [(i, s, n + s) for i, n in enumerate(CAMERAS) for s in STYLES]))
    print("cameras drawn")


# ------------------------------------------------------------------ extra designs
def rgb(h):
    return tuple(int(h[i:i + 2], 16) / 255 for i in (1, 3, 5))


def plate(shape, cx, cy, r):
    if shape == "circle":
        return disc(cx, cy, r)
    return rbox(cx, cy, r * 0.92, r * 0.92, r * 0.40) if shape == "square" else rbox(cx, cy, r * 0.56, r, r * 0.56)


def drawing(cv, body, cx, cy, r):
    """Puts an SVG drawing on the canvas, with a faint shadow for depth."""
    import cairosvg
    px = int(round(2 * r))
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{body}</svg>'
    im = Image.open(io.BytesIO(cairosvg.svg2png(svg.encode(), output_width=px, output_height=px))).convert("RGBA")
    full = Image.new("RGBA", (N, N))
    full.paste(im, (round(cx - px / 2), round(cy - px / 2)))
    a = np.asarray(full).astype(np.float32) / 255
    shade = np.roll(soft(a[:, :, 3], 9), 8, 0) * cv[:, :, 3]
    cv = over(cv, shade, (0.04, 0.04, 0.14), 0.22)
    return over(cv, a[:, :, 3], a[:, :, :3])


def design(job):
    (name, _, _, shape, face, back, body), style = job
    cv = np.zeros((N, N, 4), np.float32)
    c, pale = N / 2, face == "white"
    a, b = [rgb(v) for v in back]
    front = ((1, 1, 1), (0.84, 0.86, 0.92)) if pale else [rgb(v) for v in face]
    if style in ("", "_v2", "_v4"):
        r = N * (0.43 if style != "_v4" else 0.40)
        x = y = c if style != "_v4" else c - N * 0.045
        m = plate(shape, x, y, r)
        cv = rim(over(cv, m, ramp(x, y, r, *front)), m, x, y, r)
        cv = over(cv, m * np.clip((y - YY) / r, 0, 1), (1, 1, 1), 0.14)
        if style == "_v2":
            low = m * np.clip(YY - (c + r * 0.12), 0, 1)
            cv = frost(cv, low, x, y, r, a if pale else (1, 1, 1), 0.30, 22)
        cv = drawing(cv, body, x, y, r)
        if style == "_v4":
            q, bx = N * 0.155, c + N * 0.285
            cv = frost(cv, disc(bx, bx, q), bx, bx, q, (0.93, 0.93, 1), 0.46, 26)
            cv = over(cv, np.maximum(rbox(bx, bx, q * 0.36, q * 0.075, q * 0.07), rbox(bx, bx, q * 0.075, q * 0.36, q * 0.07)), (1, 1, 1), 0.95)
    else:
        r = N * (0.325 if style != "_v7" else 0.345)
        off = N * (0.105 if style != "_v7" else 0.09)
        bx, by, fx, fy = c + off, c - off, c - off, c + off
        if shape == "pill":
            off *= 0.8
            bx, fx = c + off, c - off
        under = "circle" if style == "_v7" else shape
        m = plate(under, bx, by, r)
        cv = rim(over(cv, m, ramp(bx, by, r, a, b)), m, bx, by, r)
        m = plate(under, fx, fy, r)
        if style == "_v7":
            cv = frost(cv, m, fx, fy, r, (1, 1, 1), 0.24, 40)
            k = r * 0.66
            m = plate(shape, fx, fy, k)
            cv = rim(over(cv, m, ramp(fx, fy, k, *front)), m, fx, fy, k)
            cv = drawing(cv, body, fx, fy, k)
        elif style == "_v3" and not pale:
            cv = frost(cv, m, fx, fy, r, tuple((p + q) / 2 for p, q in zip(*front)), 0.52, 40)
            cv = drawing(cv, body, fx, fy, r)
        else:
            cv = frost(cv, m, fx, fy, r, (1, 1, 1), 0.62 if style == "_v3" else 0.86, 40)
            body = body.replace('"#fff"', '"%s"' % back[1])
            if style == "_v10":                     # pale parts would vanish on white frost
                for light in ("#FFE3D6", "#FFD0C0", "#C8D8FF", "#FFD0D4"):
                    body = body.replace(light, back[0])
            cv = drawing(cv, body, fx, fy, r)
    save(cv, os.path.join(DRAW, name + style + ".webp"), 432)


def fit():
    """Gives the drawn icons the shared size."""
    from designs import DESIGNS
    with ProcessPoolExecutor() as p:
        list(p.map(even, [n + s for n in CAMERAS + [d[0] for d in DESIGNS] for s in STYLES]))


def designs():
    from designs import DESIGNS
    with ProcessPoolExecutor() as p:
        list(p.map(design, [(d, s) for d in DESIGNS for s in STYLES]))
    print(len(DESIGNS), "extra designs drawn")


# ------------------------------------------------------------------ widget previews
def vector(name, px, colour=None):
    import cairosvg
    x = open(os.path.join(RES, "drawable", name + ".xml"), encoding="utf-8").read()
    vw, vh = (re.search(r'viewport%s="([\d.]+)"' % s, x).group(1) for s in ("Width", "Height"))
    body = ""
    for p in re.findall(r"<path(.*?)/>", x, re.S):
        at = dict(re.findall(r'android:(\w+)="([^"]*)"', p))
        def col(v):
            return "none" if not v else (colour or ("#" + v[-6:] if v.startswith("#") else "#ffffff"))
        body += '<path d="%s" fill="%s" stroke="%s" stroke-width="%s" stroke-linecap="%s" fill-rule="%s"/>' % (
            at["pathData"], col(at.get("fillColor")), col(at.get("strokeColor")), at.get("strokeWidth", "0"), at.get("strokeLineCap", "butt"), at.get("fillType", "nonZero").lower())
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {vw} {vh}">{body}</svg>'
    return Image.open(io.BytesIO(cairosvg.svg2png(svg.encode(), output_width=px, output_height=px))).convert("RGBA")


def font(weight, px):
    return ImageFont.truetype(f"/usr/share/fonts/truetype/roboto/unhinted/RobotoTTF/Roboto-{weight}.ttf", px)


def sheet(w, h, boxes):
    """boxes: (x0, y0, x1, y1, round, top colour, bottom colour) drawn at double size."""
    im = Image.new("RGBA", (w * 2, h * 2))
    for x0, y0, x1, y1, r, a, b in boxes:
        g = Image.fromarray(np.linspace(np.array(a), np.array(b), h * 2).astype(np.uint8)[:, None, :].repeat(w * 2, 1), "RGBA")
        m = Image.new("L", im.size)
        ImageDraw.Draw(m).rounded_rectangle([x0 * 2, y0 * 2, x1 * 2, y1 * 2], r * 2, fill=255)
        layer = Image.composite(g, Image.new("RGBA", im.size), m)
        im = Image.alpha_composite(im, layer)
        line = Image.new("RGBA", im.size)
        ImageDraw.Draw(line).rounded_rectangle([x0 * 2, y0 * 2, x1 * 2, y1 * 2], r * 2, outline=(255, 255, 255, 70), width=3)
        im = Image.alpha_composite(im, line)
    return im.resize((w, h), Image.LANCZOS)


SMOKE = ((96, 99, 112, 150), (78, 81, 94, 150))
MILK, MILK2, THIN = (255, 255, 255, 217), (241, 244, 255, 168), (255, 255, 255, 110)
DARK, GREY = (20, 23, 43, 255), (69, 77, 107, 255)
WHITE, PALE = (255, 255, 255, 255), (227, 230, 238, 255)


def put(im, icon, cx, cy):
    im.alpha_composite(icon, (round(cx - icon.size[0] / 2), round(cy - icon.size[1] / 2)))


def bar(im, x0, x1, cy, main, soft_, icons):
    put(im, vector("ic_google_g", 52), x0 + 62, cy)
    ImageDraw.Draw(im).text((x0 + 112, cy), "Search", font=font("Regular", 32), fill=soft_, anchor="lm")
    hexa = "#%02x%02x%02x" % main[:3]
    for i, n in enumerate(reversed(icons)):
        put(im, vector(n, 48, hexa), x1 - 58 - i * 96, cy)


def widgets():
    out = {}
    im = sheet(680, 160, [(12, 16, 668, 144, 64, *SMOKE)])
    bar(im, 12, 668, 80, WHITE, PALE, ["ic_lens", "ic_mic"])
    out["liquid_search"] = im
    im = sheet(680, 148, [(16, 18, 664, 130, 56, MILK, MILK2)])
    bar(im, 16, 664, 74, DARK, GREY, ["ic_mic", "ic_lens"])
    out["search"] = im
    im = sheet(380, 148, [(16, 18, 364, 130, 56, MILK, MILK2)])
    bar(im, 16, 364, 74, DARK, GREY, ["ic_mic"])
    out["search_mini"] = im
    im = sheet(680, 160, [(68, 10, 660, 120, 55, THIN, THIN), (16, 30, 624, 148, 59, MILK, MILK2)])
    bar(im, 16, 624, 89, DARK, GREY, ["ic_mic", "ic_lens"])
    out["search_stack"] = im
    im = sheet(680, 340, [(16, 28, 652, 322, 56, THIN, THIN), (40, 52, 628, 152, 50, MILK, MILK2)])
    bar(im, 40, 628, 102, DARK, GREY, ["ic_mic", "ic_lens"])
    for i, n in enumerate(("gmail", "maps", "youtube", "photos", "google_translate")):
        if n:
            put(im, Image.open(os.path.join(DRAW, n + ".webp")).convert("RGBA").resize((104, 104), Image.LANCZOS), 98 + i * 118, 234)
    out["search_plus"] = im

    def wx(n, px):
        return Image.open(os.path.join(DRAW, "wx_" + n + ".webp")).convert("RGBA").resize((px, px), Image.LANCZOS)
    pane = (12, 12, 668, 300, 60, *SMOKE)
    im = sheet(680, 312, [pane])
    d = ImageDraw.Draw(im)
    d.text((56, 124), "10:24", font=font("Light", 122), fill=WHITE, anchor="lm")
    d.text((60, 218), "Thursday, 24 December", font=font("Medium", 32), fill=PALE, anchor="lm")
    out["frost_clock"] = im
    im = sheet(680, 312, [pane])
    d = ImageDraw.Draw(im)
    d.text((56, 130), "10:24", font=font("Light", 106), fill=WHITE, anchor="lm")
    d.text((60, 212), "Thursday, 24 December", font=font("Medium", 28), fill=PALE, anchor="lm")
    put(im, wx("sun", 118), 556, 106)
    d.text((556, 192), "24\u00b0", font=font("Medium", 44), fill=WHITE, anchor="mm")
    d.text((556, 232), "Mumbai", font=font("Regular", 25), fill=PALE, anchor="mm")
    out["frost_combo"] = im
    im = sheet(680, 312, [pane])
    d = ImageDraw.Draw(im)
    put(im, wx("partly", 130), 108, 112)
    d.text((186, 114), "24\u00b0", font=font("Light", 94), fill=WHITE, anchor="lm")
    d.text((346, 76), "Partly cloudy", font=font("Medium", 32), fill=WHITE, anchor="lm")
    d.text((346, 114), "Mumbai", font=font("Regular", 26), fill=PALE, anchor="lm")
    d.text((346, 148), "High 29\u00b0   Low 19\u00b0", font=font("Regular", 26), fill=PALE, anchor="lm")
    for i, (day, icon, t) in enumerate((("Fri", "sun", "30\u00b0 20\u00b0"), ("Sat", "rain", "26\u00b0 19\u00b0"), ("Sun", "storm", "25\u00b0 18\u00b0"))):
        x = 48 + i * 202
        d.text((x, 236), day, font=font("Regular", 25), fill=PALE, anchor="lm")
        put(im, wx(icon, 54), x + 74, 236)
        d.text((x + 106, 236), t, font=font("Medium", 25), fill=WHITE, anchor="lm")
    out["frost_weather"] = im
    im = sheet(340, 340, [(12, 12, 328, 328, 158, *SMOKE)])
    big = Image.new("RGBA", (1360, 1360))
    d = ImageDraw.Draw(big)

    def hand(deg, r0, r1, wide, fill):
        a = np.radians(deg)
        p = [(680 + np.sin(a) * r, 680 - np.cos(a) * r) for r in (r0, r1)]
        d.line(p, fill=fill, width=wide)
        for q in p:
            d.ellipse([q[0] - wide / 2, q[1] - wide / 2, q[0] + wide / 2, q[1] + wide / 2], fill=fill)
    for i in range(12):
        hand(i * 30, 480 if i % 3 == 0 else 510, 560, 34 if i == 0 else 22 if i % 3 == 0 else 13, (250, 26, 43, 255) if i == 0 else WHITE if i % 3 == 0 else PALE)
    hand(304, 0, 280, 48, WHITE)
    hand(60, 0, 420, 34, WHITE)
    hand(215, -90, 450, 12, (250, 26, 43, 255))
    d.ellipse([640, 640, 720, 720], fill=(250, 26, 43, 255))
    im.alpha_composite(big.resize((340, 340), Image.LANCZOS))
    out["frost_dial"] = im
    for n, im in out.items():
        im.save(os.path.join(DRAW, f"widget_preview_{n}.webp"), quality=92, method=6)
    print("widget previews drawn")


if __name__ == "__main__":
    for step in sys.argv[1:]:
        if step.startswith("sizes:"):
            sizes(step[6:])
        else:
            {"sizes": sizes, "cameras": cameras, "designs": designs, "fit": fit, "widgets": widgets}[step]()
