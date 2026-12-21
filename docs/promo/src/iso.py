"""Tiny isometric voxel-box renderer: draws textured boxes texel by texel."""
from PIL import Image, ImageDraw
import random

def tex_planks(seed=3):
    r=random.Random(seed); t=Image.new("RGB",(16,16))
    base=[(162,130,78),(150,120,72),(170,137,84),(156,125,75)]
    for y in range(16):
        row=y//4
        for x in range(16):
            c=base[row]; j=r.randint(-8,8)
            if y%4==3: c=(112,88,52)
            if (row%2==0 and x==7) or (row%2==1 and x==15): 
                if y%4!=3: c=(124,98,58)
            t.putpixel((x,y),tuple(max(0,min(255,v+j)) for v in c))
    return t

def tex_copper(seed=5):
    r=random.Random(seed); t=Image.new("RGB",(16,16))
    for y in range(16):
        for x in range(16):
            c=(196,110,72); j=r.randint(-10,10)
            if x in (0,15) or y in (0,15): c=(150,80,52)
            elif x in (1,) or y in (1,): c=(226,146,100)
            if r.random()<0.06: c=(92,170,140)
            t.putpixel((x,y),tuple(max(0,min(255,v+j)) for v in c))
    return t

def shade(c,f): return tuple(int(v*f) for v in c)

def project(p,o,a):
    x,y,z=p; return (o[0]+(x-z)*a, o[1]+(x+z)*a/2-y*a)

def draw_box(d,box,tex,o,a,faces=("top","left","right"),uv_world=True,light=(1.0,0.82,0.64)):
    (x0,y0,z0),(x1,y1,z1)=box
    def quad(p0,du,dv,nu,nv,face,f):
        # p0 corner, du/dv world step vectors per texel
        for i in range(nu):
            for j in range(nv):
                P=[tuple(p0[k]+du[k]*i+dv[k]*j for k in range(3)),
                   tuple(p0[k]+du[k]*(i+1)+dv[k]*j for k in range(3)),
                   tuple(p0[k]+du[k]*(i+1)+dv[k]*(j+1) for k in range(3)),
                   tuple(p0[k]+du[k]*i+dv[k]*(j+1) for k in range(3))]
                # texture coord from world position (so adjacent boxes tile)
                cx=sum(p[0] for p in P)/4; cy=sum(p[1] for p in P)/4; cz=sum(p[2] for p in P)/4
                if face=="top": u,v=cx,cz
                elif face=="left": u,v=cx,1-cy
                else: u,v=1-cz,1-cy
                tu=int((u%1)*16)%16; tv=int((v%1)*16)%16
                t=tex(cx,cy,cz) if callable(tex) else tex
                c=t.getpixel((tu,tv))
                d.polygon([project(p,o,a) for p in P],fill=shade(c,f))
    s=1/16
    if "top" in faces:
        nu=round((x1-x0)*16); nv=round((z1-z0)*16)
        quad((x0,y1,z0),(s,0,0),(0,0,s),nu,nv,"top",light[0])
    if "left" in faces:  # z = z1 face
        nu=round((x1-x0)*16); nv=round((y1-y0)*16)
        quad((x0,y1,z1),(s,0,0),(0,-s,0),nu,nv,"left",light[1])
    if "right" in faces: # x = x1 face
        nu=round((z1-z0)*16); nv=round((y1-y0)*16)
        quad((x1,y1,z1),(0,0,-s),(0,-s,0),nu,nv,"right",light[2])
