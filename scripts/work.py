import os,re,json
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image,ImageDraw
D='app/src/main/res/drawable-nodpi/'
os.makedirs('_review',exist_ok=True)
def m(f):
    im=Image.open(D+f); a=np.asarray(im.convert('RGBA'))[:,:,3]
    r=[f,im.size[0],im.size[1]]
    for t in (16,60,128):
        ys,xs=np.where(a>=t)
        r+= [int(xs.min()),int(ys.min()),int(xs.max())+1,int(ys.max())+1] if len(xs) else [0,0,0,0]
    return r+[float((a/255).sum())]
if __name__=='__main__':
    fs=sorted(f for f in os.listdir(D) if f.endswith('.webp'))
    other=[f for f in os.listdir(D) if not f.endswith('.webp')]
    with ProcessPoolExecutor() as p: R=list(p.map(m,fs,chunksize=50))
    ic=[r for r in R if not r[0].startswith(('wp_','wx_','app_bg','widget_')) and r[1]==r[2]]
    out=['other '+str(other),'non icon '+str([(r[0],r[1],r[2],os.path.getsize(D+r[0])) for r in R if r not in ic]),'canvas '+str({(r[1],r[2]) for r in ic})]
    for suf in ('','_v2','_v3','_v4','_v7','_v10'):
        g=[r for r in ic if (re.search(r'_v\d+$',r[0][:-5]) or [''])[0]==suf]
        a=np.array([[r[9]-r[7],r[10]-r[8],r[15]**.5] for r in g],float)/np.array([[r[1]] for r in g])
        mx=a[:,:2].max(1); gm=(a[:,0]*a[:,1])**.5
        q=lambda v:np.round(np.percentile(v,[0,5,25,50,75,95,100]),3).tolist()
        out.append(f'{suf or "v1"} n={len(g)} max {q(mx)} gm {q(gm)} sqrtarea {q(a[:,2])}')
    d={r[0]:r for r in R}
    for n in ('google_contacts','google_drive','chrome','yt_music','youtube_music','camera_dark','ultra_player','camera','instagram','whatsapp','goibibo','gmail'):
        for s in ('','_v2','_v3','_v4','_v7','_v10'):
            r=d.get(n+s+'.webp'); 
            if r: out.append(f'{n+s} {r[1]} box60 {r[7]-0},{r[8]} {r[9]-r[7]}x{r[10]-r[8]} box16 {r[5]-r[3]}x{r[6]-r[4]} area {r[15]**.5:.0f}')
    open('_review/m.txt','w').write('\n'.join(out))
    names=['camera_dark','camera','camera_alt','camera_alt2','camera_alt3','camera_alt4','camera_alt5','camera_alt6','google_camera','anx_camera','chrome','ultra_player']
    S=170; sh=Image.new('RGB',(S*6,S*len(names)),(70,40,90))
    for j,n in enumerate(names):
        for i,s in enumerate(('','_v2','_v3','_v4','_v7','_v10')):
            if n+s+'.webp' in d:
                im=Image.open(D+n+s+'.webp').convert('RGBA').resize((S-10,S-10)); sh.paste(im,(i*S+5,j*S+5),im)
    sh.save('_review/cams.png')
    w=[f for f in fs if f.startswith('widget_')]+['wp_18_liquid_aqua.webp','wp_01_aurora_glass.webp']; sh=Image.new('RGB',(1500,220*((len(w)+4)//5)),(70,40,90))
    for i,f in enumerate(w):
        im=Image.open(D+f).convert('RGBA'); im.thumbnail((290,210)); sh.paste(im,(i%5*300,i//5*220),im)
    sh.save('_review/wid.png')
