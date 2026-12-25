"""Frosted pill icons: a wide white capsule whose lower half is glass in the app's own colour."""
import colorsys, os, re, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image, ImageDraw
from art import N, YY, DRAW, RES, rbox, ramp, over, frost, rim, soft, save, drawing, font
EXTRA = ("youtube youtube_music phonepe paytm netflix hotstar jiohotstar prime_video zomato blinkit zepto myntra ola rapido irctc google_translate google_meet google_keep "
         "google_calendar google_wallet google_home google_docs google_sheets snapchat x discord notion wikipedia airtel cred ajio nykaa makemytrip duolingo messenger pinterest bigbasket").split()


def apps():
    src = open("scripts/generate_icons.py", encoding="utf-8").read().split("APPS = [")[1].split("\n]")[0]
    link = re.findall(r'ComponentInfo\{([^/]+)/([^}]*)\}" drawable="(\w+)"', open(os.path.join(RES, "xml", "appfilter.xml"), encoding="utf-8").read())
    exact, pack = {(p, a): d for p, a, d in link}, {}
    for p, _, d in link:
        pack.setdefault(p, d)
    out, lost = [], []
    for name, p, a in re.findall(r'\("([^"]+)", "([^"]+)", "([^"]+)"', src):
        d = exact.get((p, a)) or pack.get(p)
        if d and d not in out:
            out.append(d)
        elif not d:
            lost.append(name)
    print(len(out), "from the phone list; not linked:", lost)
    for d in EXTRA:
        if len(out) < 120 and d not in out and os.path.exists(f"{DRAW}/{d}.webp"):
            out.append(d)
    return out


def tint(im):
    a = np.asarray(im.resize((64, 64))).astype(np.float32).reshape(-1, 4) / 255
    mx, mn = a[:, :3].max(1), a[:, :3].min(1)
    w = a[:, 3] * (mx - mn) ** 1.5
    if w.sum() < 25:
        return (0.42, 0.46, 0.60)                    # black and grey icons get a cool grey glass
    hue = np.array([colorsys.rgb_to_hsv(*p)[0] for p in a[:, :3]])
    h, e = np.histogram(hue, 18, (0, 1), weights=w)
    k = h.argmax()
    m = (hue >= e[k]) & (hue <= e[k + 1])
    c = (a[m, :3] * w[m, None]).sum(0) / w[m].sum()
    hh, s, v = colorsys.rgb_to_hsv(*c)
    return colorsys.hsv_to_rgb(hh, min(1, s * 1.05), max(v, 0.85))


def one(job):
    name, folder = job
    im = Image.open(f"{DRAW}/{name}.webp").convert("RGBA")
    t = (0.26, 0.52, 0.96) if name == "google" else tint(im)
    c, r, w = N / 2, N * 0.455, N * 0.345
    cv = np.zeros((N, N, 4), np.float32)
    m = rbox(c, c, w, r, w)
    cv = rim(over(cv, m, ramp(c, c, r, (1, 1, 1), (0.88, 0.90, 0.95))), m, c, c, r)
    low = m * np.clip(YY - (c + (N * 0.012)), 0, 1)
    cv = frost(cv, low, c, c + r / 2, r / 2, t, 0.40, 26)
    if name == "google":
        from designs import big, G, LENS
        cv = drawing(cv, f'<g transform="translate(0 -21.500)">{big(G, 1.62)}</g><g transform="translate(23.500 45) scale(.53)">{LENS}</g>', c, c, r)
    else:
        a = np.asarray(im).astype(np.float32) / 255
        ys, xs = np.where(a[:, :, 3] > 0.25)
        im = im.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
        k = N * 0.50 / max(im.size)
        im = im.convert("RGBa").resize((round(im.size[0] * k), round(im.size[1] * k)), Image.LANCZOS).convert("RGBA")
        full = Image.new("RGBA", (N, N))
        full.paste(im, ((N - im.size[0]) // 2, (N - im.size[1]) // 2))
        a = np.asarray(full).astype(np.float32) / 255
        shade = np.roll(soft(a[:, :, 3], 16), 14, 0) * m
        cv = over(over(cv, shade, (0.05, 0.05, 0.18), 0.26), a[:, :, 3], a[:, :, :3])
    save(cv, f"{folder}/{name}.webp", 432)


if __name__ == "__main__":
    os.makedirs(sys.argv[1], exist_ok=True)
    names = apps()
    with ProcessPoolExecutor() as p:
        list(p.map(one, [(n, sys.argv[1]) for n in names]))
    print(len(names), " ".join(names))
    s = 150
    rows = (len(names) + 9) // 10
    sh = Image.open(f"{DRAW}/wp_08_dark_frost.webp").convert("RGB").resize((s * 10, (s + 26) * rows + 20))
    d = ImageDraw.Draw(sh)
    for i, n in enumerate(names):
        im = Image.open(f"{sys.argv[1]}/{n}.webp").convert("RGBA").resize((s - 14, s - 14), Image.LANCZOS)
        x, y = i % 10 * s, i // 10 * (s + 26) + 10
        sh.paste(im, (x + 7, y + 4), im)
        d.text((x + s / 2, y + s + 4), n.replace("_", " ")[:17], font=font("Regular", 16), fill="white", anchor="mm")
    sh.save("_review/pill-icons.png")
