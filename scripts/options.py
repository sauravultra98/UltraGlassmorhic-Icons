import numpy as np, sys, os
from PIL import Image, ImageDraw
sys.path.insert(0,'scripts')
from art import vector, font, soft, DRAW
W,H=1080,2130
stops=[(0,(4,6,40)),(.33,(40,18,92)),(.6,(110,30,105)),(.8,(190,62,70)),(1,(250,160,70))]
y=np.linspace(0,1,H); cv=np.repeat(np.stack([np.interp(y,[s for s,_ in stops],[k[i] for _,k in stops]) for i in range(3)],1)[:,None,:],W,1).astype(np.float32)/255
LOOK=dict(A=(.24,.12,(1,1,1),.022,.28,.12),B=(.46,.32,(.97,.97,1),.030,.34,.16),C=(.36,.28,(.10,.10,.14),.020,.22,.10))
GLOW=dict(A=(.62,.74,1),B=(1,1,1),C=(.80,.66,1))
def over(cv,a,c): a=a[...,None]; return cv*(1-a)+np.array(c,np.float32)*a
def glass(cv,x0,y0,x1,y1,kind,r=None,light=1.0,glow=True):
    pad=60; oy=max(0,y0-pad); sub=cv[oy:y1+pad]; h=y1-y0; r=r or h/2
    Y,X=np.mgrid[0:sub.shape[0],0:W].astype(np.float32)+.5; Y+=oy
    dx=np.abs(X-(x0+x1)/2)-(x1-x0)/2+r; dy=np.abs(Y-(y0+y1)/2)-h/2+r
    d=r-(np.hypot(np.maximum(dx,0),np.maximum(dy,0))+np.minimum(np.maximum(dx,dy),0)); m=np.clip(d+.5,0,1); t=np.clip((Y-y0)/h,0,1); u=np.clip((X-x0)/(x1-x0),0,1)
    top,bot,col,grain,edge,sheen=LOOK[kind]
    if glow:
        out=np.clip(-d,0,None); sub=over(sub,(1-m)*(.42*np.exp(-out/6)+.20*np.exp(-out/20)),GLOW[kind])
    sub=over(sub,m*np.clip((top+(bot-top)*t)*light,0,1),col)
    n=np.random.default_rng(3).normal(0,1,m.shape); sub=np.clip(sub+(n*grain*m)[...,None],0,1)
    sub=over(sub,np.exp(-np.clip(d,0,None)/12)*m*edge*(1-.5*t),(1,1,1)); sub=over(sub,m*sheen*np.clip(1-t*2.2,0,1),(1,1,1))
    rim=np.clip(1.7-np.abs(d-1.6),0,1); sub=over(sub,rim*np.clip(.95-.6*np.sin(np.pi*np.clip(u*.5+t*.5,0,1)),.35,1),(1,1,1))
    cv=cv.copy(); cv[oy:y1+pad]=sub; return cv
draw=[]
icon=lambda n,s:Image.open(os.path.join(DRAW,n+'.webp')).convert('RGBA').resize((s,s),Image.LANCZOS)
rows=dict(A=110,B=790,C=1470)
for k,y0 in rows.items():
    cv=glass(cv,48,y0,1032,y0+160,k)                              # search with weather
    cv=glass(cv,770,y0+18,1014,y0+142,k,light=1.0,glow=False)
    a=y0+250; cv=glass(cv,48,a,1032,a+230,k)                      # weather pill
    cv=glass(cv,812,a+24,1008,a+206,k,r=74,glow=False)
im=Image.fromarray((np.clip(cv,0,1)*255).astype(np.uint8)).convert('RGBA'); d=ImageDraw.Draw(im)
def put(i,x,y): im.alpha_composite(i,(round(x-i.size[0]/2),round(y-i.size[1]/2)))
def txt(x,y,s,w,p,a=255,an='lm'):
    l=Image.new('RGBA',im.size); ImageDraw.Draw(l).text((x,y+2),s,font=font(w,p),fill=(0,0,20,70),anchor=an); ImageDraw.Draw(l).text((x,y),s,font=font(w,p),fill=(255,255,255,a),anchor=an); im.alpha_composite(l)
names=dict(A='A  Clear frost',B='B  Milky frost',C='C  Dark frost')
for k,y0 in rows.items():
    txt(56,y0-50,names[k],'Medium',34); c=y0+80
    put(icon('google',92),122,c); txt(186,c,'Search','Regular',44,235)
    put(vector('ic_lens',62,'#ffffff'),590,c); put(vector('ic_mic',62,'#ffffff'),696,c)
    put(icon('wx_partly',100),832,c); txt(888,c,'23\u00b0','Medium',50)
    a=y0+250
    put(icon('wx_partly',150),150,a+115); txt(246,a+82,'Today 29\u00b0 / 22\u00b0','Medium',48); txt(246,a+146,'Partly cloudy, Mumbai','Regular',36,225)
    put(icon('wx_sun',98),910,a+84); txt(910,a+162,'23\u00b0','Medium',46,255,'mm')
im.convert('RGB').save('_review/search-options.png')
