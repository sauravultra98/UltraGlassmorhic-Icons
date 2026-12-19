#!/usr/bin/env python3
"""
Generate 6 high-quality glassmorphic portrait wallpapers at 1550x2691
for the UltraGlassmorphic Icons Android app (pure Python, zero dependencies).

Renders smooth glowing mesh gradients at 1/4 scale with real separable
Gaussian blur, bilinearly upsamples to crisp 1550x2691, and composites
sharp frosted-acrylic floating glass shapes with crisp specular top-left rims.
"""

import math
import os
import struct
import subprocess
import sys
import zlib

W, H = 1550, 2691
LW, LH = 388, 673  # 1/4 res for super-smooth mesh gradients + fast blur

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT_DIR, "app", "src", "main", "res", "drawable-nodpi")
os.makedirs(OUT_DIR, exist_ok=True)

# (drawable_name, title, bg_top, bg_bot, orb_colors_and_pos, glass_mode)
WALLPAPERS = [
    (
        "wp_01_aurora_glass",
        "Aurora Glass",
        (14, 23, 46), (30, 27, 75),
        [(0.22, 0.24, 0.42, (56, 189, 248)), (0.78, 0.48, 0.46, (168, 85, 247)), (0.30, 0.78, 0.44, (16, 185, 129))],
        "dark_cards",
    ),
    (
        "wp_02_sunset_frost",
        "Sunset Frost",
        (255, 241, 242), (254, 243, 199),
        [(0.72, 0.26, 0.44, (244, 63, 94)), (0.28, 0.56, 0.48, (251, 146, 60)), (0.70, 0.80, 0.40, (236, 72, 153))],
        "light_cards",
    ),
    (
        "wp_03_cobalt_prism",
        "Cobalt Prism",
        (10, 16, 38), (15, 32, 74),
        [(0.32, 0.22, 0.45, (37, 99, 235)), (0.72, 0.58, 0.44, (6, 182, 212)), (0.28, 0.82, 0.36, (99, 102, 241))],
        "dark_rings",
    ),
    (
        "wp_04_pearl_bloom",
        "Pearl Bloom",
        (241, 245, 255), (245, 243, 255),
        [(0.26, 0.28, 0.44, (96, 165, 250)), (0.74, 0.44, 0.42, (192, 132, 252)), (0.48, 0.78, 0.46, (45, 212, 191))],
        "light_rings",
    ),
    (
        "wp_05_emerald_mist",
        "Emerald Mist",
        (6, 28, 28), (15, 23, 42),
        [(0.75, 0.25, 0.44, (16, 185, 129)), (0.24, 0.52, 0.48, (6, 182, 212)), (0.68, 0.82, 0.42, (59, 130, 246))],
        "dark_cards",
    ),
    (
        "wp_06_obsidian_neon",
        "Obsidian Neon",
        (9, 11, 20), (20, 14, 34),
        [(0.28, 0.30, 0.42, (236, 72, 153)), (0.74, 0.56, 0.44, (99, 102, 241)), (0.42, 0.80, 0.38, (245, 158, 11))],
        "dark_rings",
    ),
]


def clamp01(v):
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def smoothstep(e0, e1, x):
    t = (x - e0) / (e1 - e0)
    if t <= 0.0: return 0.0
    if t >= 1.0: return 1.0
    return t * t * (3.0 - 2.0 * t)


def lerp(a, b, t):
    return a + (b - a) * t


def sd_rbox(x, y, cx, cy, hw, hh, r):
    dx = abs(x - cx) - hw + r
    dy = abs(y - cy) - hh + r
    mx = dx if dx > 0.0 else 0.0
    my = dy if dy > 0.0 else 0.0
    m = dx if dx > dy else dy
    return math.hypot(mx, my) + (m if m < 0.0 else 0.0) - r


def write_png_rgb(path, w, h, rgb_bytes):
    def chunk(tag, data):
        return struct.pack("!I", len(data)) + tag + data + struct.pack("!I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = bytearray()
    stride = w * 3
    for y in range(h):
        raw.append(0)
        raw.extend(rgb_bytes[y * stride:(y + 1) * stride])
    ihdr = struct.pack("!IIBBBBB", w, h, 8, 2, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=4)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", ihdr))
        f.write(chunk(b"IDAT", idat))
        f.write(chunk(b"IEND", b""))


def sample_rgb_bilinear(buf, w, h, x, y):
    fx = x * (w - 1)
    fy = y * (h - 1)
    x0 = 0 if fx < 0 else (w - 2 if fx >= w - 1 else int(fx))
    y0 = 0 if fy < 0 else (h - 2 if fy >= h - 1 else int(fy))
    tx = fx - x0; ty = fy - y0
    i00 = (y0 * w + x0) * 3
    i10 = i00 + 3; i01 = i00 + w * 3; i11 = i01 + 3
    itx = 1.0 - tx; ity = 1.0 - ty
    w00 = itx * ity; w10 = tx * ity; w01 = itx * ty; w11 = tx * ty
    return (
        buf[i00] * w00 + buf[i10] * w10 + buf[i01] * w01 + buf[i11] * w11,
        buf[i00 + 1] * w00 + buf[i10 + 1] * w10 + buf[i01 + 1] * w01 + buf[i11 + 1] * w11,
        buf[i00 + 2] * w00 + buf[i10 + 2] * w10 + buf[i01 + 2] * w01 + buf[i11 + 2] * w11,
    )


def render_wallpaper(spec):
    dname, _, bg_top, bg_bot, orbs, mode = spec
    out_path = os.path.join(OUT_DIR, f"{dname}.png")
    aspect = W / H

    # 1. Build smooth mesh gradient at 1/4 res
    lo = [0.0] * (LW * LH * 3)
    for py in range(LH):
        y = (py + 0.5) / LH
        br = lerp(bg_top[0], bg_bot[0], y)
        bg = lerp(bg_top[1], bg_bot[1], y)
        bb = lerp(bg_top[2], bg_bot[2], y)
        for px in range(LW):
            x = (px + 0.5) / LW
            r, g, b = br, bg, bb
            for ox, oy, rad, oc in orbs:
                d = math.hypot((x - ox) * aspect, y - oy) / rad
                if d < 1.0:
                    w = (1.0 - d * d)
                    w = w * w * 0.88
                    r = lerp(r, oc[0], w)
                    g = lerp(g, oc[1], w)
                    b = lerp(b, oc[2], w)
            i = (py * LW + px) * 3
            lo[i] = r; lo[i + 1] = g; lo[i + 2] = b

    # 2. Render crisp 1550x2691 with floating frosted-glass panels/rings
    is_dark = mode.startswith("dark")
    is_rings = mode.endswith("rings")
    buf = bytearray(W * H * 3)

    # Precompute card/ring specs in aspect-corrected coords
    shapes = (
        [("c", 0.50, 0.34, 0.25), ("c", 0.72, 0.56, 0.20), ("c", 0.32, 0.68, 0.22)]
        if is_rings
        else [("b", 0.50, 0.36, 0.20, 0.14, 0.06), ("b", 0.38, 0.54, 0.22, 0.16, 0.065), ("b", 0.62, 0.68, 0.18, 0.12, 0.055)]
    )

    for py in range(H):
        y = (py + 0.5) / H
        # Slight vertical tint for depth
        fy = y * (LH - 1)
        y0 = 0 if fy < 0 else (LH - 2 if fy >= LH - 1 else int(fy))
        ty = fy - y0
        ity = 1.0 - ty
        row_lo0 = y0 * LW * 3
        row_lo1 = row_lo0 + LW * 3
        out_row = py * W * 3

        for px in range(W):
            x = (px + 0.5) / W
            fx = x * (LW - 1)
            x0 = 0 if fx < 0 else (LW - 2 if fx >= LW - 1 else int(fx))
            tx = fx - x0
            itx = 1.0 - tx
            i00 = row_lo0 + x0 * 3
            i10 = i00 + 3
            i01 = row_lo1 + x0 * 3
            i11 = i01 + 3
            w00 = itx * ity; w10 = tx * ity; w01 = itx * ty; w11 = tx * ty
            r = lo[i00] * w00 + lo[i10] * w10 + lo[i01] * w01 + lo[i11] * w11
            g = lo[i00 + 1] * w00 + lo[i10 + 1] * w10 + lo[i01 + 1] * w01 + lo[i11 + 1] * w11
            b = lo[i00 + 2] * w00 + lo[i10 + 2] * w10 + lo[i01 + 2] * w01 + lo[i11 + 2] * w11

            # Composite floating frosted glass shapes
            ax = x * aspect
            for sh in shapes:
                if sh[0] == "c":
                    d = math.hypot(ax - sh[1] * aspect, y - sh[2]) - sh[3]
                else:
                    d = sd_rbox(ax, y, sh[1] * aspect, sh[2], sh[3], sh[4], sh[5])
                if d < 0.008:
                    fa = 1.0 - smoothstep(-0.0018, 0.0018, d)
                    if fa > 0.001:
                        # Subtle translucent frosted acrylic wash
                        if is_dark:
                            fr = lerp(r, 255.0, 0.10)
                            fg = lerp(g, 255.0, 0.10)
                            fb = lerp(b, 255.0, 0.13)
                        else:
                            fr = lerp(r, 255.0, 0.42)
                            fg = lerp(g, 255.0, 0.42)
                            fb = lerp(b, 255.0, 0.45)
                        # Crisp specular white glass edge rim
                        rim = (1.0 - smoothstep(0.0, 0.0028, abs(d))) * (0.68 if is_dark else 0.85)
                        fr = lerp(fr, 255.0, rim)
                        fg = lerp(fg, 255.0, rim)
                        fb = lerp(fb, 255.0, rim)
                        r = lerp(r, fr, fa)
                        g = lerp(g, fg, fa)
                        b = lerp(b, fb, fa)

            oi = out_row + px * 3
            buf[oi] = 0 if r < 0 else (255 if r > 255 else int(r + 0.5))
            buf[oi + 1] = 0 if g < 0 else (255 if g > 255 else int(g + 0.5))
            buf[oi + 2] = 0 if b < 0 else (255 if b > 255 else int(b + 0.5))

    write_png_rgb(out_path, W, H, buf)
    print(f"  saved {dname}.png ({os.path.getsize(out_path)//1024} KB)")


def main():
    if "--idx" in sys.argv:
        i = int(sys.argv[sys.argv.index("--idx") + 1])
        render_wallpaper(WALLPAPERS[i])
        return

    print(f"Rendering {len(WALLPAPERS)} glassmorphic wallpapers ({W}x{H}) in parallel...")
    script = os.path.abspath(__file__)
    procs = [subprocess.Popen([sys.executable, script, "--idx", str(i)]) for i in range(len(WALLPAPERS))]
    for p in procs:
        rc = p.wait()
        if rc != 0:
            raise SystemExit(rc)
    print("Done! All wallpapers saved to app/src/main/res/drawable-nodpi/")


if __name__ == "__main__":
    main()
