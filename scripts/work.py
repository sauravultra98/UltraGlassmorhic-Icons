import os
from PIL import Image,ImageDraw
D='app/src/main/res/drawable-nodpi/'; S=('','_v2','_v3','_v4','_v7','_v10')
os.makedirs('_review',exist_ok=True)
o=lambda n:Image.open(D+n+'.webp').convert('RGBA')
bg=Image.open(D+'wp_02_sunset_frost.webp').convert('RGB')
def sheet(names,p,s=150,labels=True):
    sh=bg.resize((s*6,s*len(names)))
    for j,n in enumerate(names):
        for i,v in enumerate(S): 
            im=o(n+v).resize((s,s),Image.LANCZOS); sh.paste(im,(i*s,j*s),im)
    sh.save(p)
sheet([f'camera_alt{i}' for i in range(7,12)],'_review/cams.png',190)
dock=['google_contacts','chrome','youtube_music','camera_dark','ultra_player','instagram','whatsapp','gmail','camera_alt7']
s=160; sh=Image.new('RGB',(s*len(dock),s*8),(60,35,60))
import subprocess,io
for j,v in enumerate(S[:4]):
    for i,n in enumerate(dock):
        for k in (0,1):
            if k==0:
                r=subprocess.run(['git','show',f'origin/main:{D}{n}{v}.webp'],capture_output=True)
                if r.returncode: continue
                im=Image.open(io.BytesIO(r.stdout)).convert('RGBA')
            else: im=o(n+v)
            im=im.resize((s-10,s-10),Image.LANCZOS); sh.paste(im,(i*s+5,(j*2+k)*s+5),im)
sh.save('_review/dock.png')
P=['liquid_search','frost_clock','frost_weather','frost_combo','frost_dial','search','search_mini','search_stack','search_plus','fluid_clock','fluid_stack','fluid_dial','liquid_clock','liquid_weather','red_clock','red_dial','weather','combo','clock']
W=1420; sh=bg.resize((W,3400)); x=y=20; row=0
for n in P:
    im=o('widget_preview_'+n)
    if x+im.size[0]>W: x=20; y+=row+20; row=0
    sh.paste(im,(x,y),im); x+=im.size[0]+20; row=max(row,im.size[1])
sh=sh.crop((0,0,W,y+row+20)); sh.save('preview5.png')
import sys; sys.path.insert(0,'scripts')
from designs import DESIGNS
n=[d[0] for d in DESIGNS]; s=150
for part in (0,1):
    q=n[part::2]; sh=bg.resize((s*6,s*len(q)))
    for j,x in enumerate(q):
        for i,v in enumerate(S): im=o(x+v).resize((s-8,s-8),Image.LANCZOS); sh.paste(im,(i*s+4,j*s+4),im)
    sh.save(f'_review/new{part}.png')
