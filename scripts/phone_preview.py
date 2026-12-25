"""Preview only: Pixel-phone style icons. A coloured top with a dark camera bar, frosted white below, the app in the middle."""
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


U = N / 100


def phone(name):
    im = Image.open(f"{DRAW}/{name}.webp").convert("RGBA")
    t = (0.26, 0.52, 0.96) if name == "google" else tint(im)
    h, s, v = colorsys.rgb_to_hsv(*t)
    light = colorsys.hsv_to_rgb(h, s * 0.55, 1.0)
    deep = colorsys.hsv_to_rgb(h, min(1, s * 1.1), v * 0.80)
    dark = colorsys.hsv_to_rgb(h, min(1, s * 0.6 + 0.35), 0.36)
    darker = colorsys.hsv_to_rgb(h, min(1, s * 0.6 + 0.4), 0.20)
    cx, cy, hw, hh, r = 50 * U, 50 * U, 27 * U, 45 * U, 14 * U
    cv = np.zeros((N, N, 4), np.float32)
    m = rbox(cx, cy, hw, hh, r)
    t_ = np.clip((YY - (cy - hh)) / (2 * hh), 0, 1)[..., None]
    k = np.clip(t_ / 0.42, 0, 1)
    top = np.array(light, np.float32) * (1 - k) + np.array(deep, np.float32) * k
    fade = np.clip((t_ - 0.40) / 0.22, 0, 1)
    fade = fade * fade * (3 - 2 * fade)                                  # smooth step from colour to white
    cv = over(cv, m, top * (1 - fade) + np.array((0.97, 0.98, 1.0), np.float32) * fade)
    cv = over(cv, m * np.clip((cy - hh + 22 * U - YY) / (22 * U), 0, 1), (1, 1, 1), 0.22)     # light on the top
    low = m * np.clip((YY - 50 * U) / (14 * U), 0, 1)
    cv = frost(cv, low, cx, 75 * U, 25 * U, (1, 1, 1), 0.55, 30)                               # frosted white lower part
    bar = rbox(cx, 16.5 * U, 21 * U, 5.6 * U, 5.6 * U)                                          # camera bar
    cv = over(cv, soft(bar, 10) * m, (0.02, 0.02, 0.10), 0.25)
    cv = over(cv, bar, ramp(cx, 17 * U, 6 * U, dark, darker))
    cv = over(cv, bar * np.clip((15.6 * U - YY) / (2.4 * U), 0, 1), (1, 1, 1), 0.16)
    cv = rim(cv, bar, cx, 17 * U, 6 * U, 0.35)
    cv = rim(cv, m, cx, cy, hh, 0.85)
    if name == "google":
        from designs import big, G
        mono = re.sub(r'fill="[^"]*"', 'fill="#3B6FF0"', G)
        cv = drawing(cv, f'<g transform="translate(0 12)">{big(mono, 1.55)}</g>', cx, cy, 50 * U)
    else:
        a = np.asarray(im).astype(np.float32) / 255
        ys, xs = np.where(a[:, :, 3] > 0.25)
        im = im.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
        k = 34 * U / max(im.size)
        im = im.convert("RGBa").resize((round(im.size[0] * k), round(im.size[1] * k)), Image.LANCZOS).convert("RGBA")
        full = Image.new("RGBA", (N, N))
        full.paste(im, (round(cx - im.size[0] / 2), round(57 * U - im.size[1] / 2)))
        a = np.asarray(full).astype(np.float32) / 255
        shade = np.roll(soft(a[:, :, 3], 16), 14, 0) * m
        cv = over(over(cv, shade, (0.05, 0.05, 0.18), 0.24), a[:, :, 3], a[:, :, :3])
    return cv


def one(job):
    name, folder = job
    save(phone(name), f"{folder}/{name}.webp", 432)


if __name__ == "__main__":
    folder = "/tmp/phone"
    os.makedirs(folder, exist_ok=True)
    os.makedirs("_review", exist_ok=True)
    names = apps()
    with ProcessPoolExecutor() as p:
        list(p.map(one, [(n, folder) for n in names]))
    print(len(names), " ".join(names))
    o = lambda n, s: Image.open(f"{folder}/{n}.webp").convert("RGBA").resize((s, s), Image.LANCZOS)
    # close-up: 12 apps, large, on a dark and a light wallpaper
    pick = [n for n in ["google", "whatsapp", "instagram", "youtube", "chrome", "gmail", "spotify", "phonepe", "camera", "maps", "telegram", "netflix"] if n in names]
    pick += [n for n in names if n not in pick][:12 - len(pick)]
    s = 250
    for tag, wp in (("dark", "wp_08_dark_frost"), ("light", "wp_02_sunset_frost")):
        sh = Image.open(f"{DRAW}/{wp}.webp").convert("RGB").resize((s * 4 + 40, s * 3 + 40))
        for i, n in enumerate(pick):
            im = o(n, s - 10)
            sh.paste(im, (20 + (i % 4) * s + 5, 20 + (i // 4) * s + 5), im)
        sh.save(f"_review/phone-close-{tag}.png")
    # all of them
    s, cols = 108, 10
    rows = (len(names) + cols - 1) // cols
    sh = Image.open(f"{DRAW}/wp_08_dark_frost.webp").convert("RGB").resize((s * cols + 20, s * rows + 20))
    for i, n in enumerate(names):
        im = o(n, s - 6)
        sh.paste(im, (10 + (i % cols) * s + 3, 10 + (i // cols) * s + 3), im)
    sh.save("_review/phone-all.png")
