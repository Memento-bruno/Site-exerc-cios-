import math
B="#2F6BFF"; D="#1A3E9E"; W="#FFFFFF"; K="#0A0B0D"
CX=100
L_TH,L_SH=40,36; L_UA,L_FA=28,27
HIP_DX,ANK_DX,ANK_Y=14,40,222
SH_DX=38
def ik(ax,ay,bx,by,l1,l2,sign):
    dx,dy=bx-ax,by-ay; d=min(math.hypot(dx,dy),l1+l2-0.01)
    a=math.acos(max(-1,min(1,(l1*l1+d*d-l2*l2)/(2*l1*d))))
    base=math.atan2(dy,dx); ang=base+sign*a
    return ax+l1*math.cos(ang), ay+l1*math.sin(ang)
def sm(x): x=max(0,min(1,x)); return x*x*(3-2*x)
def outback(x):
    x=max(0,min(1,x)); c=1.4; return 1+(c+1)*(x-1)**3+c*(x-1)**2
def lerp(a,b,t): return a+(b-a)*t
KEYS=[(0.00,186,0.68,191,-8),(0.10,186,0.68,191,-8),(0.36,176,0.86,156,8),(0.58,152,1.0,108,17),(0.68,162,1.0,120,17),(0.86,152,1.0,22,17),(1.0,152,1.0,22,17)]
def pose(t):
    t=max(0,min(1,t))
    for i in range(len(KEYS)-1):
        if t<=KEYS[i+1][0]: break
    k0,k1=KEYS[i],KEYS[i+1]
    u=(t-k0[0])/(k1[0]-k0[0]) if k1[0]>k0[0] else 1
    e=sm(u)
    hip=lerp(k0[1],k1[1],sm(min(1,u*1.5)) if i==4 else e); c=lerp(k0[2],k1[2],e)
    sy=lerp(k0[3],k1[3],outback(u) if i==4 else e); grip=lerp(k0[4],k1[4],e)
    sh=hip-60*c
    P={'hip':hip,'sh':sh,'stone':sy,'c':c}
    for s,side in ((-1,'l'),(1,'r')):
        hx=CX+s*HIP_DX; ax=CX+s*ANK_DX
        kx,ky=ik(hx,hip,ax,ANK_Y,L_TH,L_SH,-s)
        P['hip'+side]=(hx,hip); P['knee'+side]=(kx,ky); P['ank'+side]=(ax,ANK_Y)
        shx=CX+s*SH_DX; hand=(CX+s*26, sy+grip)
        e1=ik(shx,sh,hand[0],hand[1],L_UA,L_FA,s); e2=ik(shx,sh,hand[0],hand[1],L_UA,L_FA,-s)
        ex,ey=e1 if (e1[0]-CX)*s>=(e2[0]-CX)*s else e2
        P['sh'+side]=(shx,sh); P['elb'+side]=(ex,ey); P['hand'+side]=hand
    return P
def limb(L,ra,rb,fill):
    return (f'<circle r="{ra}" fill="{fill}"></circle><circle cx="{L}" r="{rb}" fill="{fill}"></circle>'
            f'<polygon fill="{fill}" points="0,{-ra} {L},{-rb} {L},{rb} 0,{ra}"></polygon>')
def seg_tf(a,b):
    ang=math.degrees(math.atan2(b[1]-a[1],b[0]-a[0]))
    return f'translate({a[0]:.1f}px,{a[1]:.1f}px) rotate({ang:.1f}deg)'
def seg_attr(a,b):
    ang=math.degrees(math.atan2(b[1]-a[1],b[0]-a[0]))
    return f'translate({a[0]:.1f} {a[1]:.1f}) rotate({ang:.1f})'
TORSO=("M-10 -80 L10 -80 L38 -68 L43 -58 L36 -36 L28 -14 L30 0 L30 12 L8 22 L0 14 L-8 22 L-30 12 L-30 0 L-28 -14 L-36 -36 L-43 -58 L-38 -68 Z")
def parts(fig=W,stone=B,shade=D,line=K,glint=W,uid='a',detail=True):
    """returns dict name-> (svg inner drawn at origin)"""
    p={}
    p['thigh']=limb(L_TH,15,12.5,fig); p['shin']=limb(L_SH,12.5,8,fig)
    p['ua']=limb(L_UA,16.5,10.5,fig); p['fa']=limb(L_FA,10.5,7.5,fig)+f'<circle cx="{L_FA+2}" r="8" fill="{fig}"></circle>'
    cuts=(f'<path d="M-26 -42 L-7 -35 L0 -40 L7 -35 L26 -42" fill="none" stroke="{line}" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"></path>' if detail else '')
    p['torso']=(f'<path d="{TORSO}" fill="{fig}"></path>'
       f'{cuts}<polygon fill="{stone}" points="-28,-14 28,-14 30,0 -30,0"></polygon>'
       +(f'<rect x="-6" y="-12" width="12" height="10" rx="1" fill="none" stroke="{line}" stroke-width="2.4"></rect>' if detail else ''))
    p['head']=f'<path d="M0 -34 C9 -34 12 -28 12 -21 L12 -13 L7 -2 L0 6 L-7 -2 L-12 -13 L-12 -21 C-12 -28 -9 -34 0 -34 Z" fill="{fig}" stroke="{line}" stroke-width="{2.5 if detail else 0}"></path>'
    p['stone']=(f'<circle r="31" fill="{stone}" stroke="{line}" stroke-width="4"></circle>'
       f'<clipPath id="sc{uid}"><circle r="31"></circle></clipPath><g clip-path="url(#sc{uid})"><circle cx="13" cy="12" r="31" fill="{shade}"></circle><circle r="24" fill="{stone}"></circle>'
       +(f'<path d="M-6 -31 L-2 -18 L-9 -8 L-4 2 M-2 -18 L7 -12" fill="none" stroke="{shade}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"></path>' if detail else '')+f'</g>'
       f'<path d="M-21 -9 A23 23 0 0 1 -6 -22" fill="none" stroke="{glint}" stroke-width="4" stroke-linecap="round"></path>')
    p['foot']=lambda s: f'<path d="M{-8*s} -6 L{16*s} -2 Q{22*s} 0 {22*s} 6 L{22*s} 10 L{-10*s} 10 Z" fill="{fig}"></path>'
    return p
ORDER=['thighl','thighr','shinl','shinr','torso','head','ual','uar','stone','fal','far']
def transforms(P, css=False):
    f=seg_tf if css else seg_attr
    T={}
    for side in 'lr':
        T['thigh'+side]=f(P['hip'+side],P['knee'+side]); T['shin'+side]=f(P['knee'+side],P['ank'+side])
        T['ua'+side]=f(P['sh'+side],P['elb'+side]); T['fa'+side]=f(P['elb'+side],P['hand'+side])
    if css:
        T['torso']=f'translate({CX}px,{P["hip"]:.1f}px) scaleY({P["c"]:.3f})'; T['head']=f'translate({CX}px,{P["sh"]:.1f}px)'; T['stone']=f'translate({CX}px,{P["stone"]:.1f}px)'
    else:
        T['torso']=f'translate({CX} {P["hip"]:.1f}) scale(1 {P["c"]:.3f})'; T['head']=f'translate({CX} {P["sh"]:.1f})'; T['stone']=f'translate({CX} {P["stone"]:.1f})'
    return T
def mountains(back=D,front=B,snow=W,detail=True,cls=''):
    c=f' class="{cls}"' if cls else ''
    def peak(m):
        X=lambda x: 100+m*x
        pk=f'<polygon fill="{back}" points="{X(-66)},92 {X(-120)},232 {X(-8)},232"></polygon>'
        if detail: pk+=f'<polygon fill="{snow}" points="{X(-66)},92 {X(-54)},122 {X(-61)},117 {X(-66)},126 {X(-71)},117 {X(-77)},122"></polygon>'
        return pk
    ridge=f'<polygon fill="{front}" points="-24,238 -24,214 -2,184 12,200 26,186 52,212 74,202 100,214 126,202 148,212 174,186 188,200 202,184 224,214 224,238"></polygon>'
    return f'<g{c}>{peak(1)}{peak(-1)}{ridge}</g>'
def figure(t=1.0, anim=False, prefix='rg', **kw):
    pr=parts(**kw); P=pose(t); T=transforms(P)
    out=''
    for s,side in ((-1,'l'),(1,'r')):
        out+=f'<g transform="translate({CX+s*ANK_DX} {ANK_Y})">{pr["foot"](s)}</g>'
    for name in ORDER:
        key=name if name in('torso','stone','head') else name[:-1]
        if anim: out+=f'<g class="{prefix}-{name}" transform="{T[name]}">{pr[key]}</g>'
        else: out+=f'<g transform="{T[name]}">{pr[key]}</g>'
    return out
def keyframes(prefix='rg', n=36, start=0.0, end=100.0, name_suffix=''):
    """sampled keyframes mapping motion t∈[0,1] to [start,end]% of the animation."""
    css=''
    for name in ORDER:
        steps=[]
        last=None
        for i in range(n+1):
            t=i/n; tf=transforms(pose(t),css=True)[name]
            pct=start+(end-start)*t
            steps.append(f'{pct:.2f}%{{transform:{tf}}}')
        final=transforms(pose(1),css=True)[name]
        if start>0: steps.insert(0,f'0%{{transform:{transforms(pose(0),css=True)[name]}}}')
        if end<100: steps.append(f'100%{{transform:{final}}}')
        css+=f'@keyframes {prefix}-{name}{name_suffix}{{{"".join(steps)}}}\n'
    return css
def svg(w, inner, label="Highlands Atlas"):
    return f'<svg viewBox="-24 -8 248 246" width="{w}" height="{round(w*246/248)}" role="img" aria-label="{label}" style="display:block;overflow:visible">{inner}</svg>'
