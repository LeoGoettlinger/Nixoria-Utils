"""Offline textured orthographic preview of the actual Minecraft JSON drill models.
No concept image is embedded: each face and emissive pixel comes from the item assets.
This is a software render, not a Minecraft screenshot.
"""
import json, math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/nixoria_drills'
PALETTES={'jayjay':((255,56,40),'JayJay'), 'bob':((33,155,255),'Bob'), 'sample':((255,144,36),'Sample')}
W,H=590,292
camera=np.array([.88,.37,-.57]); camera/=np.linalg.norm(camera)
right=np.cross(camera,[0,1,0]); right/=np.linalg.norm(right)
up=np.cross(right,camera)
light=np.array([.72,.92,-.65]); light/=np.linalg.norm(light)
texture_cache={}
# Cube vertices in Minecraft coordinates, with front-facing ordered vertices and UVs.
face_idx={'north':([0,2,3,1],[0,0,-1]),'south':([4,5,7,6],[0,0,1]),
'east':([1,3,7,5],[1,0,0]),'west':([0,4,6,2],[-1,0,0]),
'up':([2,6,7,3],[0,1,0]),'down':([0,1,5,4],[0,-1,0])}
uvs=np.array([[0,1],[0,0],[1,0],[1,1]],dtype=float)
def mat(axis,angle):
    t=math.radians(angle);c,s=math.cos(t),math.sin(t)
    return {'x':np.array([[1,0,0],[0,c,-s],[0,s,c]]),
    'y':np.array([[c,0,s],[0,1,0],[-s,0,c]]),
    'z':np.array([[c,-s,0],[s,c,0],[0,0,1]])}[axis]
def get_texture(name):
    if name not in texture_cache:
        texture_cache[name]=np.asarray(Image.open(ROOT/'textures/item'/ (name+'.png')).convert('RGB')).astype(np.float32)
    return texture_cache[name]
def render(key,headangle=12):
    faces=[]
    for part in ('body','head'):
        j=json.loads((ROOT/'models/item'/f'{key}_{part}.json').read_text())
        for e in j['elements']:
            x0,y0,z0=e['from'];x1,y1,z1=e['to']
            pts=np.array([[x0,y0,z0],[x1,y0,z0],[x0,y1,z0],[x1,y1,z0],[x0,y0,z1],[x1,y0,z1],[x0,y1,z1],[x1,y1,z1]],dtype=float)
            R=np.eye(3)
            if 'rotation' in e:
                r=e['rotation'];o=np.array(r['origin']);R=mat(r['axis'],r['angle'])
                pts=(pts-o)@R.T+o
            if part=='head':
                R2=mat('z',headangle)
                o=np.array([8,8,8]);pts=(pts-o)@R2.T+o;R=R2@R
            for fname,f in e['faces'].items():
                ids,normal=face_idx[fname]
                normal=R@np.array(normal)
                if normal@camera<=0.0001:continue
                q=pts[ids]
                tex=get_texture(f['texture'][1:])
                emissive=e.get('light_emission',0)>0
                faces.append((q,tex,1 if emissive else .58+.42*max(0,normal@light),emissive))
    allpts=np.concatenate([f[0] for f in faces]);px=allpts@right;py=-(allpts@up)
    scale=min((W-60)/(px.max()-px.min()),(H-45)/(py.max()-py.min()))
    offx=W/2-(px.max()+px.min())/2*scale;offy=H/2-(py.max()+py.min())/2*scale
    rgb=np.zeros((H,W,3),dtype=np.float32); alpha=np.zeros((H,W),dtype=np.uint8)
    zz=np.full((H,W),-1e9,dtype=np.float32); emit=np.zeros((H,W,3),dtype=np.float32)
    for q,tex,shade,emissive in faces:
        p=np.stack([q@right*scale+offx,-(q@up)*scale+offy,q@camera],axis=1)
        for ids in ((0,1,2),(0,2,3)):
            a,b,c=p[list(ids)]; ab=b-a;ac=c-a; den=ab[0]*ac[1]-ab[1]*ac[0]
            if abs(den)<1e-8:continue
            xmin=max(0,int(np.floor(min(a[0],b[0],c[0])))); xmax=min(W-1,int(np.ceil(max(a[0],b[0],c[0]))))
            ymin=max(0,int(np.floor(min(a[1],b[1],c[1])))); ymax=min(H-1,int(np.ceil(max(a[1],b[1],c[1]))))
            if xmin>xmax or ymin>ymax:continue
            X,Y=np.meshgrid(np.arange(xmin,xmax+1)+.5,np.arange(ymin,ymax+1)+.5)
            dx=X-a[0];dy=Y-a[1];wtb=(dx*ac[1]-dy*ac[0])/den;wtc=(ab[0]*dy-ab[1]*dx)/den;wta=1-wtb-wtc
            depth=a[2]*wta+b[2]*wtb+c[2]*wtc
            sub=zz[ymin:ymax+1,xmin:xmax+1]
            mask=(wta>=-1e-6)&(wtb>=-1e-6)&(wtc>=-1e-6)&(depth>sub+1e-5)
            if not mask.any():continue
            u0,u1,u2=uvs[list(ids)]
            u=u0[0]*wta+u1[0]*wtb+u2[0]*wtc;v=u0[1]*wta+u1[1]*wtb+u2[1]*wtc
            tx=np.clip((u*tex.shape[1]).astype(int),0,tex.shape[1]-1);ty=np.clip((v*tex.shape[0]).astype(int),0,tex.shape[0]-1)
            col=tex[ty,tx]*shade
            sub[mask]=depth[mask]
            rgb[ymin:ymax+1,xmin:xmax+1][mask]=col[mask]
            alpha[ymin:ymax+1,xmin:xmax+1][mask]=255
            emit[ymin:ymax+1,xmin:xmax+1][mask]=col[mask] if emissive else 0
    im=Image.fromarray(np.dstack([rgb.clip(0,255).astype(np.uint8),alpha]),'RGBA')
    maskim=Image.fromarray(emit.clip(0,255).astype(np.uint8),'RGB')
    # A gentle display bloom for the preview; actual item models are self-lit, not dynamic light sources.
    blur=maskim.filter(ImageFilter.GaussianBlur(radius=10))
    return im,blur

def make_poster(path):
    cw,ch=W+10,H+64; margin=32;header=97
    width=3*cw+2*margin;height=header+3*ch+margin+40
    canvas=Image.new('RGB',(width,height),(12,13,19)); draw=ImageDraw.Draw(canvas)
    fontfile='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
    ftitle=ImageFont.truetype(fontfile,38); fsub=ImageFont.truetype(fontfile,17);fcard=ImageFont.truetype(fontfile,23);fmini=ImageFont.truetype(fontfile,15)
    draw.text((margin+10,20),'NIXORIA DRILLS  /  CUSTOM 3D-MODELLE 1.3.5',font=ftitle,fill=(245,246,253))
    draw.text((margin+12,70),'Vorschau der tatsächlichen Mod-Modelle · Minecraft 1.21.11 / Fabric · Lichtakzente emissiv',font=fsub,fill=(170,178,196))
    for i,(owner,(col,label)) in enumerate(PALETTES.items()):
        for j,tier in enumerate((1,2,3)):
            x=margin+j*cw;y=header+i*ch
            draw.rounded_rectangle((x,y,x+cw-12,y+ch-12),radius=15,fill=(18,20,29),outline=tuple(int(c*.65) for c in col),width=2)
            im,bloom=render(f'{owner}_drill_v{tier}')
            bx=x+2;by=y+2
            bg=np.asarray(canvas.crop((bx,by,bx+W,by+H))).astype(np.float32)
            bg=np.clip(bg+np.asarray(bloom)*.64,0,255).astype(np.uint8)
            canvas.paste(Image.fromarray(bg),(bx,by))
            canvas.paste(im,(bx,by),im)
            draw=ImageDraw.Draw(canvas)
            draw.text((x+22,y+H+3),f'{label}  /  V{tier}',font=fcard,fill=col)
            draw.text((x+cw-235,y+H+9),{1:'3×3 · Effizienz 10',2:'3×3 · Effizienz 15',3:'5×5 · Effizienz 15'}[tier],font=fmini,fill=(205,212,225))
    draw.text((margin+10,height-42),'Offline-Render der Geometrie und Texturen; kein Ingame-Screenshot. Inventar und Handdarstellung verwenden die gleichen Modelle.',font=fsub,fill=(135,143,161))
    canvas.save(path)
if __name__=='__main__':make_poster(Path(sys.argv[1]))
