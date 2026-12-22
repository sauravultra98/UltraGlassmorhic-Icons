#!/usr/bin/env python3
"""
High-quality Icon Normalizer & Upscaler (+20% size, pure Python, zero deps):
  1. Skip wallpapers (wp_*.png).
  2. Trim empty transparent padding using alpha > 15 bounding box.
  3. Scale onto a 512x512 RGBA canvas (+20% larger than v4.5.0):
       - Wide icons (aspect > 1.25):           width ~504px (98% fill, 4px margin)
       - Heavy/full-bleed square/circle icons: longest side ~442px (86% fill)
       - Standard icons:                       longest side ~492px (96% fill)
  4. Use premultiplied Catmull-Rom bicubic resampling for crisp edges.
  5. Apply a gentle edge-safe unsharp mask (amount=0.45) on RGB to restore crispness
     without introducing halos or distorting smooth frosted glass gradients.
"""

import json
import os
import struct
import subprocess
import sys
import zlib

OUT_SIZE = 512
ALPHA_THRESH = 15
DRAW_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app", "src", "main", "res", "drawable-nodpi"
)


def paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc: return a
    return b if pb <= pc else c


def read_png_rgba(path):
    with open(path, "rb") as f:
        if f.read(8) != b"\x89PNG\r\n\x1a\n":
            raise ValueError("Not a PNG")
        w = h = bd = ct = inter = 0
        idat = bytearray()
        while True:
            hdr = f.read(8)
            if len(hdr) < 8: break
            length, tag = struct.unpack(">I4s", hdr)
            data = f.read(length)
            f.read(4)
            if tag == b"IHDR":
                w, h, bd, ct, _, _, inter = struct.unpack(">IIBBBBB", data)
                if bd != 8 or ct != 6 or inter != 0:
                    raise ValueError(f"Unsupported PNG: bd={bd} ct={ct} inter={inter}")
            elif tag == b"IDAT":
                idat.extend(data)
            elif tag == b"IEND":
                break
    raw = zlib.decompress(bytes(idat))
    bpp = 4
    stride = w * bpp
    out = bytearray(h * stride)
    pos = 0
    for y in range(h):
        ftype = raw[pos]; pos += 1
        rs = y * stride; ps = rs - stride
        if ftype == 0:
            out[rs:rs + stride] = raw[pos:pos + stride]
        elif ftype == 1:
            for i in range(stride):
                a = out[rs + i - bpp] if i >= bpp else 0
                out[rs + i] = (raw[pos + i] + a) & 0xFF
        elif ftype == 2:
            for i in range(stride):
                b = out[ps + i] if y > 0 else 0
                out[rs + i] = (raw[pos + i] + b) & 0xFF
        elif ftype == 3:
            for i in range(stride):
                a = out[rs + i - bpp] if i >= bpp else 0
                b = out[ps + i] if y > 0 else 0
                out[rs + i] = (raw[pos + i] + ((a + b) >> 1)) & 0xFF
        elif ftype == 4:
            for i in range(stride):
                a = out[rs + i - bpp] if i >= bpp else 0
                b = out[ps + i] if y > 0 else 0
                c = out[ps + i - bpp] if (y > 0 and i >= bpp) else 0
                out[rs + i] = (raw[pos + i] + paeth(a, b, c)) & 0xFF
        else:
            raise ValueError(f"Unknown PNG filter {ftype}")
        pos += stride
    return w, h, out


def write_png_rgba(path, w, h, buf):
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    raw = bytearray()
    stride = w * 4
    for y in range(h):
        raw.append(0)
        raw.extend(buf[y * stride:(y + 1) * stride])
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=6)
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n")
        f.write(chunk(b"IHDR", ihdr))
        f.write(chunk(b"IDAT", idat))
        f.write(chunk(b"IEND", b""))


def cubic_weights(t):
    """Catmull-Rom cubic interpolation weights (crisp, minimal ringing)."""
    t2 = t * t
    t3 = t2 * t
    return (
        -0.5 * t3 + t2 - 0.5 * t,
        1.5 * t3 - 2.5 * t2 + 1.0,
        -1.5 * t3 + 2.0 * t2 + 0.5 * t,
        0.5 * t3 - 0.5 * t2,
    )


def sharpen_rgb_inplace(buf, w, h, amount=0.42):
    """Gentle 3x3 unsharp mask on RGB only (preserves alpha & smooth glass)."""
    src = bytes(buf)
    stride = w * 4
    for y in range(1, h - 1):
        rs = y * stride
        up = rs - stride
        dn = rs + stride
        for x in range(1, w - 1):
            i = rs + x * 4
            if src[i + 3] < 20:
                continue
            for c in range(3):
                center = src[i + c]
                blur = (
                    src[up + x * 4 + c]
                    + src[dn + x * 4 + c]
                    + src[rs + (x - 1) * 4 + c]
                    + src[rs + (x + 1) * 4 + c]
                ) * 0.25
                val = center + (center - blur) * amount
                buf[i + c] = 0 if val < 0 else (255 if val > 255 else int(val + 0.5))


def normalize_one(fname):
    path = os.path.join(DRAW_DIR, fname)
    if fname.startswith("wp_"):
        return {"file": fname, "status": "skipped", "reason": "wallpaper"}
    try:
        w, h, buf = read_png_rgba(path)
    except Exception as e:
        return {"file": fname, "status": "skipped", "reason": str(e)}

    min_x, min_y, max_x, max_y = w, h, -1, -1
    visible_count = 0
    stride = w * 4
    for y in range(h):
        row = y * stride
        for x in range(w):
            if buf[row + x * 4 + 3] > ALPHA_THRESH:
                if x < min_x: min_x = x
                if x > max_x: max_x = x
                if y < min_y: min_y = y
                if y > max_y: max_y = y
                visible_count += 1

    if max_x < min_x or max_y < min_y:
        return {"file": fname, "status": "skipped", "reason": "fully transparent"}

    bw = max_x - min_x + 1
    bh = max_y - min_y + 1
    aspect = bw / bh
    density = visible_count / (bw * bh)

    # +20% larger visual fill on 512x512 canvas
    if aspect > 1.25:
        bucket = "wide"
        new_w = 504
        new_h = max(1, min(504, int(round(bh * (504.0 / bw)))))
    elif density > 0.72 and aspect <= 1.25 and abs(aspect - 1.0) <= 0.18:
        bucket = "heavy"
        target = 442.0
        scale = target / max(bw, bh)
        new_w = max(1, int(round(bw * scale)))
        new_h = max(1, int(round(bh * scale)))
    else:
        bucket = "standard"
        target = 492.0
        scale = target / max(bw, bh)
        new_w = max(1, int(round(bw * scale)))
        new_h = max(1, int(round(bh * scale)))

    # Premultiplied Catmull-Rom bicubic resampling
    dst = bytearray(OUT_SIZE * OUT_SIZE * 4)
    ox = (OUT_SIZE - new_w) // 2
    oy = (OUT_SIZE - new_h) // 2
    sx_ratio = bw / new_w
    sy_ratio = bh / new_h

    for dy in range(new_h):
        fy = min_y + (dy + 0.5) * sy_ratio - 0.5
        iy = int(math.floor(fy)) if False else (int(fy) if fy >= 0 else int(fy) - 1)
        wy = cubic_weights(fy - iy)
        y_idx = [max(0, min(h - 1, iy + k)) * stride for k in (-1, 0, 1, 2)]
        drow = (oy + dy) * OUT_SIZE * 4

        for dx in range(new_w):
            fx = min_x + (dx + 0.5) * sx_ratio - 0.5
            ix = int(fx) if fx >= 0 else int(fx) - 1
            wx = cubic_weights(fx - ix)
            x_idx = [max(0, min(w - 1, ix + k)) * 4 for k in (-1, 0, 1, 2)]

            pr = pg = pb = pa = 0.0
            for j in range(4):
                rj = y_idx[j]
                wj = wy[j]
                for k in range(4):
                    wjk = wj * wx[k]
                    p = rj + x_idx[k]
                    af = buf[p + 3] / 255.0
                    pa += af * wjk
                    pr += buf[p] * af * wjk
                    pg += buf[p + 1] * af * wjk
                    pb += buf[p + 2] * af * wjk

            if pa > 0.004:
                pa_c = 1.0 if pa > 1.0 else pa
                inv_a = 1.0 / pa
                oi = drow + (ox + dx) * 4
                r = pr * inv_a; g = pg * inv_a; b = pb * inv_a
                dst[oi] = 0 if r < 0 else (255 if r > 255 else int(r + 0.5))
                dst[oi + 1] = 0 if g < 0 else (255 if g > 255 else int(g + 0.5))
                dst[oi + 2] = 0 if b < 0 else (255 if b > 255 else int(b + 0.5))
                dst[oi + 3] = int(pa_c * 255.0 + 0.5)

    sharpen_rgb_inplace(dst, OUT_SIZE, OUT_SIZE, amount=0.42)
    write_png_rgba(path, OUT_SIZE, OUT_SIZE, dst)
    return {"file": fname, "status": "ok", "bucket": bucket, "new": [new_w, new_h]}


def main():
    files = sorted(f for f in os.listdir(DRAW_DIR) if f.endswith(".png"))
    if "--chunk" in sys.argv:
        ci = int(sys.argv[sys.argv.index("--chunk") + 1])
        cn = int(sys.argv[sys.argv.index("--chunks") + 1])
        out_json = sys.argv[sys.argv.index("--out") + 1]
        res = [normalize_one(f) for f in files[ci::cn]]
        with open(out_json, "w") as fp:
            json.dump(res, fp)
        return

    workers = max(1, min(6, (os.cpu_count() or 2)))
    script = os.path.abspath(__file__)
    tmp_dir = os.path.join(os.path.dirname(script), "_norm_tmp")
    os.makedirs(tmp_dir, exist_ok=True)
    procs, out_files = [], []
    for i in range(workers):
        oj = os.path.join(tmp_dir, f"c{i}.json")
        out_files.append(oj)
        procs.append(subprocess.Popen([sys.executable, script, "--chunk", str(i), "--chunks", str(workers), "--out", oj]))
    for p in procs:
        if p.wait() != 0:
            raise SystemExit(1)

    results = []
    for oj in out_files:
        with open(oj) as fp:
            results.extend(json.load(fp))
        os.remove(oj)
    os.rmdir(tmp_dir)

    ok = [r for r in results if r["status"] == "ok"]
    skipped = [r for r in results if r["status"] == "skipped"]
    print(f"Upscaled & normalized {len(ok)} icons (+20% size, bicubic + unsharp mask). Skipped: {len(skipped)}")


if __name__ == "__main__":
    main()
