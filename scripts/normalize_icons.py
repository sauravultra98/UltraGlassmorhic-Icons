#!/usr/bin/env python3
"""
Normalize all icon PNGs in app/src/main/res/drawable-nodpi/ (pure Python, zero deps):
  1. Skip wallpapers (wp_*.png).
  2. Trim empty transparent padding using alpha > 15 bounding box.
  3. Scale onto a 512x512 RGBA transparent canvas:
       - Wide icons (aspect > 1.25):              width ~440px (86% fill)
       - Full-bleed/heavy square/circle icons:    longest side ~368px (72% fill)
       - Standard icons:                          longest side ~410px (80% fill)
  4. Center, overwrite in place. Do NOT touch appfilter.xml or drawable.xml.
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
    pa = abs(p - a)
    pb = abs(p - b)
    pc = abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    if pb <= pc:
        return b
    return c


def read_png_rgba(path):
    with open(path, "rb") as f:
        sig = f.read(8)
        if sig != b"\x89PNG\r\n\x1a\n":
            raise ValueError("Not a PNG")
        w = h = bd = ct = inter = 0
        idat = bytearray()
        while True:
            hdr = f.read(8)
            if len(hdr) < 8:
                break
            length, tag = struct.unpack(">I4s", hdr)
            data = f.read(length)
            f.read(4)  # crc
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
        ftype = raw[pos]
        pos += 1
        row_start = y * stride
        prev_start = row_start - stride
        if ftype == 0:
            out[row_start:row_start + stride] = raw[pos:pos + stride]
        elif ftype == 1:
            for i in range(stride):
                a = out[row_start + i - bpp] if i >= bpp else 0
                out[row_start + i] = (raw[pos + i] + a) & 0xFF
        elif ftype == 2:
            for i in range(stride):
                b = out[prev_start + i] if y > 0 else 0
                out[row_start + i] = (raw[pos + i] + b) & 0xFF
        elif ftype == 3:
            for i in range(stride):
                a = out[row_start + i - bpp] if i >= bpp else 0
                b = out[prev_start + i] if y > 0 else 0
                out[row_start + i] = (raw[pos + i] + ((a + b) >> 1)) & 0xFF
        elif ftype == 4:
            for i in range(stride):
                a = out[row_start + i - bpp] if i >= bpp else 0
                b = out[prev_start + i] if y > 0 else 0
                c = out[prev_start + i - bpp] if (y > 0 and i >= bpp) else 0
                out[row_start + i] = (raw[pos + i] + paeth(a, b, c)) & 0xFF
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


def normalize_one(fname):
    path = os.path.join(DRAW_DIR, fname)
    if fname.startswith("wp_"):
        return {"file": fname, "status": "skipped", "reason": "wallpaper"}

    try:
        w, h, buf = read_png_rgba(path)
    except Exception as e:
        return {"file": fname, "status": "skipped", "reason": str(e)}

    # Find visible alpha > 15 bounding box + count opaque pixels inside
    min_x, min_y = w, h
    max_x, max_y = -1, -1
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

    # Scaling rules
    if aspect > 1.25:
        bucket = "wide"
        scale = 440.0 / bw
        new_w = 440
        new_h = max(1, min(440, int(round(bh * scale))))
    elif density > 0.72 and aspect <= 1.25 and abs(aspect - 1.0) <= 0.18:
        bucket = "heavy"
        target = 368.0
        scale = target / max(bw, bh)
        new_w = max(1, int(round(bw * scale)))
        new_h = max(1, int(round(bh * scale)))
    else:
        bucket = "standard"
        target = 410.0
        scale = target / max(bw, bh)
        new_w = max(1, int(round(bw * scale)))
        new_h = max(1, int(round(bh * scale)))

    # Premultiplied bilinear resample centered onto 512x512 RGBA canvas
    dst = bytearray(OUT_SIZE * OUT_SIZE * 4)
    ox = (OUT_SIZE - new_w) // 2
    oy = (OUT_SIZE - new_h) // 2
    sx_ratio = bw / new_w
    sy_ratio = bh / new_h

    for dy in range(new_h):
        fy = min_y + (dy + 0.5) * sy_ratio - 0.5
        y0 = max(0, min(h - 1, int(fy)))
        y1 = min(h - 1, y0 + 1)
        ty = max(0.0, min(1.0, fy - y0))
        ity = 1.0 - ty
        r0 = y0 * stride
        r1 = y1 * stride
        drow = (oy + dy) * OUT_SIZE * 4

        for dx in range(new_w):
            fx = min_x + (dx + 0.5) * sx_ratio - 0.5
            x0 = max(0, min(w - 1, int(fx)))
            x1 = min(w - 1, x0 + 1)
            tx = max(0.0, min(1.0, fx - x0))
            itx = 1.0 - tx

            w00 = itx * ity
            w10 = tx * ity
            w01 = itx * ty
            w11 = tx * ty

            i00 = r0 + x0 * 4
            i10 = r0 + x1 * 4
            i01 = r1 + x0 * 4
            i11 = r1 + x1 * 4

            a00 = buf[i00 + 3] / 255.0
            a10 = buf[i10 + 3] / 255.0
            a01 = buf[i01 + 3] / 255.0
            a11 = buf[i11 + 3] / 255.0

            a = a00 * w00 + a10 * w10 + a01 * w01 + a11 * w11
            if a > 0.002:
                pr = buf[i00] * a00 * w00 + buf[i10] * a10 * w10 + buf[i01] * a01 * w01 + buf[i11] * a11 * w11
                pg = buf[i00 + 1] * a00 * w00 + buf[i10 + 1] * a10 * w10 + buf[i01 + 1] * a01 * w01 + buf[i11 + 1] * a11 * w11
                pb = buf[i00 + 2] * a00 * w00 + buf[i10 + 2] * a10 * w10 + buf[i01 + 2] * a01 * w01 + buf[i11 + 2] * a11 * w11
                inv_a = 1.0 / a
                oi = drow + (ox + dx) * 4
                dst[oi] = min(255, int(pr * inv_a + 0.5))
                dst[oi + 1] = min(255, int(pg * inv_a + 0.5))
                dst[oi + 2] = min(255, int(pb * inv_a + 0.5))
                dst[oi + 3] = min(255, int(a * 255.0 + 0.5))

    write_png_rgba(path, OUT_SIZE, OUT_SIZE, dst)
    return {
        "file": fname,
        "status": "ok",
        "bucket": bucket,
        "bbox": [bw, bh],
        "new": [new_w, new_h],
        "aspect": round(aspect, 2),
        "density": round(density, 2),
    }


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
    procs = []
    out_files = []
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

    skipped = [r for r in results if r["status"] == "skipped"]
    ok = [r for r in results if r["status"] == "ok"]
    buckets = {"wide": 0, "heavy": 0, "standard": 0}
    unusual = []
    for r in ok:
        buckets[r["bucket"]] += 1
        if r["aspect"] > 1.60 or r["aspect"] < 0.65:
            unusual.append(r)

    print(f"Normalized {len(ok)} icon PNGs (wide={buckets['wide']}, heavy={buckets['heavy']}, standard={buckets['standard']})")
    print(f"Skipped {len(skipped)} files:")
    for s in skipped:
        print(f"  - {s['file']} ({s['reason']})")
    print(f"Unusual aspect ratios (>1.60 or <0.65): {len(unusual)}")
    for u in sorted(unusual, key=lambda x: x["aspect"], reverse=True):
        print(f"  - {u['file']}: bbox={u['bbox'][0]}x{u['bbox'][1]} -> {u['new'][0]}x{u['new'][1]} (aspect={u['aspect']})")


if __name__ == "__main__":
    main()
