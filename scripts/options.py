import numpy as np, sys
from PIL import Image, ImageDraw
sys.path.insert(0,'scripts')
from art import vector, font, soft
W,H=1080,1500
stops=[(0,(4,6,40)),(.35,(40,18,92)),(.6,(110,30,105)),(.8,(190,62,70)),(1,(250,160,70))]
def back(h):
    y=np.linspace(0,1,h); c=np.stack([np.interp(y,[s for s,_ in stops],[k[i] for _,k in stops]) for i in range(3)],1)
    return np.repeat(c[:,None,:],W,1)/255
bg=back(H)
def bar(cv,y,kind):
    x0,x1,h=40,1040,168; r=h/2
    Y,X=np.mgrid[0:H,0:W].astype(np.float32)+.5
    cx=np.clip(X,x0+r,x1-r); d=r-np.hypot(X-cx,Y-(y+r)); m=np.clip(d+.5,0,1); t=np.clip((Y-y)/h,0,1); u=np.clip((X-x0)/(x1-x0),0,1)
    top,bot,col,grain,edge,sheen=dict(A=(.24,.12,(1,1,1),.030,.30,.12),B=(.46,.32,(.97,.97,1),.040,.35,.16),C=(.34,.26,(.10,.10,.14),.028,.22,.10))[kind]
    def over(cv,a,c): a=a[...,None]; return cv*(1-a)+np.array(c)*a
    sh=soft(m,14)*(1-m); cv=over(cv,np.roll(sh,6,0)*.28,(0,0,.08))
    cv=over(cv,m*(top+(bot-top)*t),col)
    n=np.random.default_rng(3).normal(0,1,(H,W)); cv=np.clip(cv+(n*grain*m)[...,None],0,1)     # frost grain
    glow=np.exp(-np.clip(d,0,None)/13)*m; cv=over(cv,glow*edge*(1-.55*t),(1,1,1))                 # light inside the edge
    cv=over(cv,m*sheen*np.clip(1-t*2.2,0,1),(1,1,1))
    rim=np.clip(1.6-np.abs(d-1.6),0,1); cv=over(cv,rim*np.clip(.85-.75*np.sin(np.pi*np.clip((u*.5+t*.5),0,1)),.2,1),(1,1,1))
    im=Image.fromarray((np.clip(cv,0,1)*255).astype(np.uint8)).convert('RGBA'); c=round(y+r)
    for n_,x,s,k in (("ic_google_g",x0+92,76,None),("ic_lens",x1-222,70,"#ffffff"),("ic_mic",x1-92,70,"#ffffff")):
        v=vector(n_,s,k); im.alpha_composite(v,(round(x-s/2),round(c-s/2)))
    ImageDraw.Draw(im).text((x0+162,c),"Search",font=font("Regular",46),fill=(255,255,255,235),anchor="lm")
    return np.asarray(im.convert('RGB')).astype(np.float32)/255
cv=bg.astype(np.float32); lab=[]
for i,(k,n) in enumerate((("A","A  Clear frost"),("B","B  Milky frost"),("C","C  Dark frost, like your bottom bar"))):
    for j,y in enumerate((110+i*230,)): cv=bar(cv,y,k); lab.append((y-52,n))
    y=850+i*215; cv=bar(cv,y,k)
im=Image.fromarray((np.clip(cv,0,1)*255).astype(np.uint8)); d=ImageDraw.Draw(im)
for y,n in lab: d.text((56,y),n,font=font("Medium",34),fill="white")
for i,n in enumerate("ABC"): d.text((14,850+i*215+84),n,font=font("Medium",30),fill="white",anchor="lm")
im.save('_review/search-options.png')
