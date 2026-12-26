import os, io, subprocess, sys
from PIL import Image, ImageDraw
D = 'app/src/main/res/drawable-nodpi/'
os.makedirs('_review', exist_ok=True)
sys.path.insert(0, 'scripts')
from art import font
o = lambda n: Image.open(D + n + '.webp').convert('RGBA')
bg = Image.open(D + 'wp_08_dark_frost.webp').convert('RGB')

def git(rev, n):
    r = subprocess.run(['git', 'show', f'{rev}:{D}{n}.webp'], capture_output=True)
    return Image.open(io.BytesIO(r.stdout)).convert('RGBA') if r.returncode == 0 else None

# new glass alternates and weather icons
from glass import NAMES
sh = bg.resize((1080, 1240)); d = ImageDraw.Draw(sh)
for j, k in enumerate(('gallery', 'gemini', 'youtube', 'music', 'ultra_player', 'bitchord')):
    names = [v for v in NAMES.values() if v.startswith(k + '_alt')]
    d.text((30, 30 + j * 200 + 90), k.replace('_', ' ').title(), font=font('Medium', 34), fill='white', anchor='lm')
    for i, n in enumerate(names):
        im = o(n).resize((180, 180), Image.LANCZOS); sh.paste(im, (320 + i * 230, 30 + j * 200), im)
sh.save('_review/glass-icons.png')
from weather import KINDS
sh = bg.resize((1080, 160))
for i, k in enumerate(KINDS):
    im = o('wx_' + k).resize((110, 110), Image.LANCZOS); sh.paste(im, (10 + i * 118, 25), im)
sh.save('_review/weather-icons.png')

# widget previews for the README
P = ['liquid_search', 'frost_pill', 'frost_combo', 'frost_weather', 'frost_clock', 'frost_dial', 'search', 'search_mini', 'search_stack', 'search_plus',
     'fluid_clock', 'fluid_stack', 'fluid_dial', 'liquid_clock', 'liquid_weather', 'red_clock', 'red_dial', 'weather', 'combo', 'clock']
bg2 = Image.open(D + 'wp_02_sunset_frost.webp').convert('RGB')
W = 1460; sh = bg2.resize((W, 3600)); x = y = 20; row = 0
for n in P:
    im = o('widget_preview_' + n)
    if x + im.size[0] > W: x = 20; y += row + 20; row = 0
    sh.paste(im, (x, y), im); x += im.size[0] + 20; row = max(row, im.size[1])
sh.crop((0, 0, W, y + row + 20)).save('preview5.png')

# quality: original 5.2 file, 5.3.0 file and the new file, enlarged
old = os.environ['OLD']
pick = ['whatsapp', 'gmail_v3', 'instagram_v2', 'chrome_v7', 'youtube_music_v10', 'camera_alt7_v2']
s = 300; sh = Image.new('RGB', (s * 3, s * len(pick)), (40, 30, 60))
for j, n in enumerate(pick):
    for i, im in enumerate((git(old, n), git('origin/main', n), o(n))):
        if im:
            im = im.crop((60, 60, 372, 372)).resize((s - 6, s - 6), Image.NEAREST) if im.size[0] == 432 else im.resize((s - 6, s - 6), Image.LANCZOS)
            sh.paste(im, (i * s + 3, j * s + 3), im)
sh.save('_review/quality.png')
size = lambda rev: sum(int(l.split()[3]) for l in subprocess.run(['git', 'ls-tree', '-r', '-l', rev, D], capture_output=True, text=True).stdout.splitlines())
now = sum(os.path.getsize(D + f) for f in os.listdir(D))
open('_review/sizes.txt', 'w').write(f'icons and wallpapers: 5.2 {size(old) / 1e6:.1f} MB, 5.3.0 {size("origin/main") / 1e6:.1f} MB, now {now / 1e6:.1f} MB, {len(os.listdir(D))} files\n')
print(open('_review/sizes.txt').read())

# 5.3.2 icons and the wider Google pill
from glass import NEW
SHOW = NEW + ['google_alt2', 'google_alt2_v2', 'google_alt2_v3']
sh = bg.resize((1080, 20 + (len(SHOW) + 4) // 5 * 240)); d = ImageDraw.Draw(sh)
for i, n in enumerate(SHOW):
    im = o(n).resize((190, 190), Image.LANCZOS); x, y = 20 + (i % 5) * 212, 20 + (i // 5) * 240
    sh.paste(im, (x, y), im); d.text((x + 95, y + 205), n, font=font('Regular', 22), fill='white', anchor='mm')
sh.save('_review/new-532.png')
