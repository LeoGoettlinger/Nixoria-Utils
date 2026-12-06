"""Generate 30 distinct native Minecraft cuboid item models, their palettes, and an asset render."""
from pathlib import Path
import math,json
from PIL import Image,ImageDraw,ImageFont
root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/nixoria_items'
items=json.loads((root/'tools/item_designs.json').read_text())
for path in ('items','models/item','textures/item'):(assets/path).mkdir(parents=True,exist_ok=True)
def write(path,obj): path.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def mix(a,b,t):return tuple(round(x+(y-x)*t) for x,y in zip(a,b))
def rgb(hex):return tuple(bytes.fromhex(hex))
DIRECTIONS=('north','south','west','east','up','down')
ROLES=('grip','dark','metal','steel','base','light','core','edge','shadow','bolt','ring','panel','bright','silk','string','black')
def palette(s):
    d,l=rgb(s['dark']),rgb(s['light'])
    return dict(zip(ROLES,[(45,39,45),d,mix(d,(136,144,157),.65),(132,145,165),mix(d,l,.4),l,mix(l,(255,255,255),.34),mix(l,(255,255,255),.6),mix(d,(13,17,25),.67),(182,193,206),mix(d,l,.18),mix(d,l,.65),(243,246,254),mix(d,l,.82),(215,224,234),(25,29,38)]))
def atlas_uv(role):
    i=ROLES.index(role);x=(i%4)*4;y=(i//4)*4
    return [x+.2,y+.2,x+3.8,y+3.8]
def make(s):
    v=s['variant'];shape=s['shape'];tier=('BASIS','SELTEN','EPISCH','LIMITIERT').index(s['rarity'])
    pal=palette(s);elements=[]
    atlas=Image.new('RGB',(48,48));d=ImageDraw.Draw(atlas)
    for i,role in enumerate(ROLES):
        c=pal[role];x=(i%4)*12;y=(i//4)*12
        d.rectangle((x,y,x+11,y+11),fill=c)
        d.line((x,y,x+11,y),fill=mix(c,(255,255,255),.12))
        d.line((x,y+11,x+11,y+11),fill=mix(c,(0,0,0),.14))
        if role in ('metal','steel','grip','panel','ring'):
            for yy in (4,8):d.line((x+1,y+yy,x+10,y+yy),fill=mix(c,(0,0,0),.08))
    def box(name,a,b,role,top=None,side=None,angle=0,axis='z',origin=None,glow=0):
        a,b=tuple(round(q,3) for q in a),tuple(round(q,3) for q in b)
        assert all(x<y for x,y in zip(a,b)),(s['id'],name,a,b)
        assert min(a)>=-16 and max(b)<=32
        roles={dir:(top or role if dir=='up' else side or role if dir in ('west','east','down') else role) for dir in DIRECTIONS}
        entry={'name':name,'from':a,'to':b,'faces':{dir:{'texture':'#atlas','uv':atlas_uv(r)} for dir,r in roles.items()}}
        if angle:entry['rotation']={'origin':origin or tuple((x+y)/2 for x,y in zip(a,b)),'axis':axis,'angle':angle}
        if glow:entry['light_emission']=glow
        elements.append(entry)
    def rod(name,x,y1,y2,width=.9,depth=None,role='grip'):
        z=(depth or width)/2
        box(name,(x-width/2,y1,8-z),(x+width/2,y2,8+z),role,'edge','shadow')
    def grip(y1=1.1,y2=10.4,x=8,width=1.1,depth=1.25):
        rod('Kernschaft',x,y1,y2,width,depth,'metal')
        rod('Griff',x,y1+.6,min(y2,y1+4.4),width+0.35,depth+.3,'grip')
        for i in range(3+tier):
            yy=y1+.85+i*.67
            if yy+.2<min(y2,y1+4.4):
                box('Griffring '+str(i),(x-width/2-.23,yy,8-depth/2-.16),(x+width/2+.23,yy+.24,8+depth/2+.16),'ring','metal','dark')
        box('Endkappe',(x-width/2-.25,y1-.2,8-depth/2-.2),(x+width/2+.25,y1+.45,8+depth/2+.2),'base','light','dark')
        box('Manschette',(x-width/2-.3,y2-.55,8-depth/2-.3),(x+width/2+.3,y2+.3,8+depth/2+.3),'dark','light','shadow')
    def gem(name,x,y,z,sz=1,glow=0):
        h=sz/2
        box(name,(x-h,y-h,z-h),(x+h,y+h,z+h),'core','bright','light',45,'z',(x,y,z),glow)
        if tier>=2:box(name+'-Fassung',(x-h*.65,y-h*.65,z+h+.02),(x+h*.65,y+h*.65,z+h+.35),'light','edge','base',45,'z',(x,y,z+h+.18),glow)
    def plate(name,x1,y1,x2,y2,depth=1.6,role='base',angle=0,origin=None):
        box(name,(x1,y1,8-depth/2),(x2,y2,8+depth/2),role,'edge','dark',angle,'z',origin)
    def glow_strip(name,x1,y1,x2,y2,z,role='light',depth=.16):
        for side in (-1,1):
            zz=8+side*z
            box(name+('-R' if side>0 else '-L'),(x1,y1,zz-depth/2),(x2,y2,zz+depth/2),role,'edge','base',glow=tier*3 if tier>=2 else 0)
    if shape=='pick':
        grip(1,12.4,width=.9+v*.09,depth=1.1+v*.11)
        span=5.1+v*.17;th=1.55+v*.18;cy=12.1+(v%2)*.3
        plate('Kerngehäuse',6.75,cy-.8,9.25,cy+1.6,th+.7,'metal')
        for side in (-1,1):
            # Layered blade, stepped to a lower outer tip; v changes widths and silhouette.
            for j,(reach,yy,h) in enumerate(((1.55,cy+.72,.95),(3.25,cy+.02,1.08),(span,cy-1.0,1.0))):
                start=(0.9 if j==0 else (1.3 if j==1 else 2.85))
                x1,x2=sorted((8+side*start,8+side*reach))
                plate(('L' if side<0 else 'R')+'-Schneide '+str(j),x1,yy-h/2,x2,yy+h/2,th-(j*.22),'base' if j<2 else 'steel',side*(-22.5 if j==1 else -45 if j==2 else 0))
                glow_strip('Schliff '+str(side)+' '+str(j),x1+.08,yy-.19,x2-.08,yy+.19,(th-j*.22)/2+.13,'light' if j<2 else 'edge')
            if v>=2:
                x=8+side*(2.0+v*.12)
                plate('Verstrebung '+str(side),x-.28,cy-.95,x+.28,cy+.65,th+.2,'metal',side*22.5)
            if v==5:
                x=8+side*4.1
                plate('Aetherzahn '+str(side),x-.45,cy-2.2,x+.45,cy-.6,1.5,'dark',side*-22.5)
        if v>=1:gem('Kern',8,cy+.4,8+th/2+.4,1.05+v*.1,tier*3)
        if v>=3:gem('Kern-Rückseite',8,cy+.4,8-th/2-.4,.95,tier*3)
    elif shape=='axe':
        grip(1,12.5,width=1.1+v*.1,depth=1.4)
        plate('Axtkörper',6.7,10.6,9.7,14.2,2.1,'metal')
        sides=(-1,1) if v in (2,4) else (1,)
        for side in sides:
            for j,(start,end,ylo,yhi) in enumerate(((.6,2.6,10.3,14.7),(2.4,4.2,9.7-v*.12,15.2),(4.1,4.8+v*.12,10.15,14.7))):
                x1,x2=sorted((8+side*start,8+side*end))
                plate('Blatt '+str(side)+' '+str(j),x1,ylo,x2,yhi,2.0-j*.39,'base' if j<2 else 'steel',0)
            x1,x2=sorted((8+side*4.1,8+side*(4.95+v*.12)))
            plate('Klinge '+str(side),x1,9.9,x2,14.95,.85,'light')
            glow_strip('Inlay '+str(side),min(8+side*1,8+side*3.65),12.05,max(8+side*1,8+side*3.65),12.55,1.14)
        if v in (1,3):plate('Gegenkeil',4.65,11.55,7.05,13.55,1.7,'dark')
        if v>=1:gem('Axtkern',8.4,12.5,9.45,1.23,tier*3)
        if v==4:
            for x in (4.4,11.6):plate('Obsidian-Spitze '+str(x),x-.3,14.4,x+.3,15.8,.95,'edge',22.5 if x<8 else -22.5)
    elif shape=='shovel':
        grip(1,10.4,width=1.0+v*.1,depth=1.25)
        for j,(lo,hi,yy,dy) in enumerate(((6.6,9.4,9.8,1.6),(5.0-v*.3,11.0+v*.3,11.12,3.55),(5.9,10.1,14.45,1.0),(7.15,8.85,15.3,.55))):
            plate('Schaufelblatt '+str(j),lo,yy,hi,yy+dy,1.65-j*.22,'metal' if j==0 else 'base' if j<3 else 'edge')
        glow_strip('Schaufelgrat',7.72,10.7,8.28,15.1,1.01,'light')
        if v>=1:gem('Schaufelkern',8,13.0,9.05,1.35,tier*3)
        if v==2:plate('Eisstachel L',4.7,11.7,5.2,14.9,1.0,'light',-22.5);plate('Eisstachel R',10.8,11.7,11.3,14.9,1.0,'light',22.5)
    elif shape=='hoe':
        grip(1,12.3,width=1.0+v*.11,depth=1.3)
        plate('Hackenkopf',6.7,11.7,10.1,13.4,2.0,'metal')
        plate('Ausleger',9,12.05,13.1+v*.45,13.25,1.5,'base')
        plate('Hackenzahn',12.15+v*.45,9.55-v*.2,13.5+v*.45,13.15,1.1,'steel',-22.5)
        glow_strip('Feldrune',9.4,12.45,12.6+v*.4,12.72,.94)
        if v>=1:gem('Saatkern',8.5,12.6,9.35,1.1,tier*3)
        if v==2:plate('Zusätzlicher Rechenzahn',10.75,10,11.45,12.3,.92,'light',-22.5)
    elif shape=='sword':
        grip(.8,5.4,width=1.1+v*.1,depth=1.5)
        plate('Parierstange',4.9-v*.13,5.05,11.1+v*.13,6.1,2.2,'metal')
        for side in (-1,1):
            x=8+side*(2.9+v*.1)
            plate('Parierbogen '+str(side),x-.47,5.4,x+.47,7.05,1.4,'base',side*-45)
        for j,(w,ylo,yhi) in enumerate(((2.9+v*.3,6.05,8.2),(2.5+v*.15,8.18,13.6),(1.72+v*.14,13.58,15.0),(.72,14.98,15.92))):
            plate('Klingenabschnitt '+str(j),8-w/2,ylo,8+w/2,yhi,1.3-j*.17,'steel' if j>=2 else 'metal')
            if j<3:
                for side in (-1,1):
                    edgeX=8+side*(w/2-.18)
                    plate('Schneide '+str(j)+' '+str(side),edgeX-.21,ylo,edgeX+.21,yhi,.75-j*.12,'light')
        glow_strip('Klingenader',7.76,6.45,8.24,14.35,.8,'core')
        gem('Griffkristall',8,5.65,9.4,1.15+v*.1,tier*3)
        if v:
            for side in (-1,1):
                x=8+side*1.35
                plate('Eclipse-Flügel '+str(side),x-.45,6.0,x+.45,8.9,1.2,'base',side*22.5)
                glow_strip('Eclipse-Rune '+str(side),x-.16,6.65,x+.16,7.7,.76,'core')
    elif shape in ('rod','bow'):
        if shape=='rod':
            grip(1,10.5,width=.78,depth=.9)
            rod('Rutenstange',8,9.7,14.9,.55,.65,'steel')
            plate('Rutenspitze',7.85,14.35,8.45,15.85,.65,'light',-22.5)
            for i,y in enumerate((7.2,10.6,13.2,15.5)):
                box('Führungsring '+str(i),(7.5,y,8.1),(8.5,y+.2,9.55),'metal','light','dark')
            box('Rollenhalter',(6.55,5.5,7.2),(8.4,7.6,8.8),'base','light','shadow')
            gem('Rollenachse',6.8,6.5,8.9,1.2,tier*3)
            box('Angelschnur',(9.05,8,8.9),(9.19,15.45,9.04),'string')
            if v:gem('Perle',9.1,7.8,9,1.1,tier*3)
        else:
            rod('Bogenschnur',5.0,1.5,14.7,.18,.18,'string')
            rod('Bogengriff',10.9,6.2,9.7,1.3,1.5,'grip')
            for i,(x,y,ang) in enumerate(((7.1,1.8,-45),(8.8,3.5,-45),(10.1,5.3,-22.5),(10.9,7.4,0),(10.9,9.1,0),(10.2,11.05,22.5),(8.7,12.9,45),(6.9,14.6,45))):
                plate('Bogenarm '+str(i),x-.65-v*.12,y-.95,x+.65+v*.12,y+.95,1.6+v*.15,'base',ang)
                glow_strip('Bogenfaser '+str(i),x-.23,y-.53,x+.23,y+.53,1.0+v*.06)
            if v:
                gem('Nebelherz',10.9,8.0,9.35,1.65,tier*3)
                for x,y,ang in ((7.0,1.75,45),(7.0,14.6,-45)):plate('Nebelspitze '+str(y),x-.6,y-.6,x+.6,y+.6,1.3,'edge',ang)
    elif shape=='crossbow':
        grip(1,10.5,width=1.7,depth=2)
        plate('Armbrustschiene',7.2,5.8,8.8,14.7,2.3,'metal')
        plate('Bolzenführung',7.74,9.0,8.26,15.4,1.1,'light')
        for side in (-1,1):
            x=8+side*3.1
            plate('Querarm '+str(side),min(8,x)-.2,10.5,max(8,x)+.2,12.25,1.8,'base',side*22.5)
            plate('Haken '+str(side),x-.72,11.25,x+.72,13.2,1.3,'metal',side*22.5)
            plate('Sehne '+str(side),x-.1,9.5,x+.1,12.2,.23,'string',side*45)
        gem('Mechanikkern',8,11.8,9.7,1.3,tier*3)
    elif shape=='trident':
        grip(1,11.75,width=1.02+v*.1,depth=1.25)
        plate('Gabelsteg',5.0-v*.12,10.6,11.0+v*.12,12,2.0,'metal')
        for j,x in enumerate((5.2-v*.15,8,10.8+v*.15)):
            yy=15.0 if j==1 else 14.3
            plate('Zinken '+str(j),x-.52,11.5,x+.52,yy,1.3,'base')
            plate('Spitze '+str(j),x-.28,yy-.1,x+.28,yy+.85,.75,'edge')
            glow_strip('Runenader '+str(j),x-.19,11.8,x+.19,yy-.1,.84)
            if v and j!=1:plate('Widerhaken '+str(j),x-.6,12.9,x+.6,14.0,1.2,'steel',22.5 if j==0 else -22.5)
        gem('Gezeitenkern',8,11.4,9.5,1.5,tier*3)
    elif shape=='mace':
        grip(1,10.3,width=1.45+v*.12,depth=1.6)
        th=3.0+v*.45
        box('Hammerkopf',(4.8-v*.3,10.0,8-th/2),(11.2+v*.3,14.6,8+th/2),'metal','edge','dark')
        box('Kernplatte',(5.6,10.7,8-th/2-.12),(10.4,13.9,8+th/2+.12),'dark','metal','shadow')
        for x in (5.0,11.0):
            box('Hammerpanzer '+str(x),(x-.52,9.7,8-th/2-.2),(x+.52,14.9,8+th/2+.2),'base','light','dark')
        for z in (8-th/2-.62,8+th/2+.62):gem('Hammerherz '+str(z),8,12.2,z,2.1 if v else 1.65,tier*3)
        if v:
            for x in (5.1,10.9):plate('Sternenzacke '+str(x),x-.7,14.3,x+.7,15.7,1.9,'light',45)
            for side in (-1,1):box('Sternenring '+str(side),(6.4,11.65,8+side*(th/2+.3)-.14),(9.6,12.08,8+side*(th/2+.3)+.14),'light',glow=tier*3)
    elif shape=='staff':
        grip(.8,10.6,width=.84,depth=1.0)
        plate('Stabkragen',6.65,9.75,9.35,11.05,1.8,'dark')
        for x,ang in ((5.9,22.5),(10.1,-22.5)):plate('Kristallkäfig '+str(x),x-.57,10.8,x+.57,14.7,1.68,'base',ang)
        gem('Phasenkern',8,13.25,8,2.9,12)
        gem('Stabrune',8,10.35,9.1,.95,9)
        plate('Bügel',6.55,14.65,9.45,15.2,1.3,'light')
    elif shape=='totem':
        plate('Siegelkörper',6.15,3.0,9.85,10.3,2.2,'metal')
        plate('Siegelkopf',5.65,9.85,10.35,14.75,2.5,'base')
        for side in (-1,1):
            x=8+side*3.25
            plate('Wächterflügel '+str(side),x-1.0,7.2,x+1.0,12.15,1.5,'metal',side*22.5)
            plate('Flügelkante '+str(side),x-.5,8.0,x+.5,11.7,1.1,'light',side*22.5)
            plate('Siegel-Fuß '+str(side),8+side*1.3-.47,1.0,8+side*1.3+.47,4.6,1.6,'dark',side*22.5)
        gem('Wächterauge',8,12.25,9.7,1.9,12)
        gem('Wächterrune',8,7.0,9.4,1.25,10)
    else: raise ValueError(shape)
    # A distinct native 3D mesh, not a generated sprite.
    display={
      'gui':{'rotation':[18,-36,-29],'translation':[0,0,0],'scale':[.85,.85,.85]},
      'firstperson_righthand':{'rotation':[5,-44,27],'translation':[2.2,1.0,0.5],'scale':[.8,.8,.8]},
      'firstperson_lefthand':{'rotation':[5,44,-27],'translation':[-2.2,1.0,.5],'scale':[.8,.8,.8]},
      'thirdperson_righthand':{'rotation':[0,-90,52],'translation':[0,2.2,.2],'scale':[.8,.8,.8]},
      'thirdperson_lefthand':{'rotation':[0,90,-52],'translation':[0,2.2,.2],'scale':[.8,.8,.8]},
      'ground':{'translation':[0,2.7,0],'scale':[.48,.48,.48]},
      'fixed':{'rotation':[0,180,0],'scale':[.77,.77,.77]}}
    model={'ambientocclusion':False,'gui_light':'front','textures':{'atlas':'nixoria_items:item/'+s['id'],'particle':'nixoria_items:item/'+s['id']},'elements':elements,'display':display}
    write(assets/'models/item'/f"{s['id']}.json",model)
    write(assets/'items'/f"{s['id']}.json",{'model':{'type':'minecraft:model','model':'nixoria_items:item/'+s['id']}})
    atlas.save(assets/'textures/item'/f"{s['id']}.png")
    return model,pal
# Software-render all actual model cuboids with a common perspective for review, not a Minecraft screenshot.
faces={'north':([0,2,3,1],(0,0,-1)), 'south':([4,5,7,6],(0,0,1)), 'west':([0,4,6,2],(-1,0,0)), 'east':([1,3,7,5],(1,0,0)), 'up':([2,6,7,3],(0,1,0)), 'down':([0,1,5,4],(0,-1,0))}
def rotate(p,axis,degrees):
    x,y,z=p;c=math.cos(math.radians(degrees));s=math.sin(math.radians(degrees))
    if axis=='x':return x,y*c-z*s,y*s+z*c
    if axis=='y':return x*c+z*s,y,-x*s+z*c
    return x*c-y*s,x*s+y*c,z
def project(p):
    p=tuple(q-8 for q in p)
    for axis,a in [('y',-37),('x',15),('z',-28)]:p=rotate(p,axis,a)
    return p
def render_model(model,pal,size=144):
    quads=[]
    for e in model['elements']:
        a,b=e['from'],e['to'];verts=[(x,y,z) for z in (a[2],b[2]) for y in (a[1],b[1]) for x in (a[0],b[0])]
        if 'rotation' in e:
            rt=e['rotation'];o=rt['origin']
            verts=[tuple(t+q for t,q in zip(rotate(tuple(vv-oo for vv,oo in zip(v,o)),rt['axis'],rt['angle']),o)) for v in verts]
        vv=[project(v) for v in verts]
        for face,(ix,n) in faces.items():
            pts=[vv[i] for i in ix];uv=e['faces'][face]['uv'];idx=int(uv[0]//4)+4*int(uv[1]//4)
            role=ROLES[idx];col=pal[role]
            normal=n
            if 'rotation' in e:normal=rotate(normal,e['rotation']['axis'],e['rotation']['angle'])
            for axis,a in [('y',-37),('x',15),('z',-28)]:normal=rotate(normal,axis,a)
            # Camera looks along increasing z: draw front-facing polygons only.
            if normal[2]<=0.001:continue
            brightness=.73+.26*max(0,normal[1])+.18*max(0,normal[0])+.14*max(0,normal[2])
            if e.get('light_emission',0):brightness=max(1,brightness)
            c=tuple(max(0,min(255,round(q*brightness))) for q in col)
            quads.append((sum(v[2] for v in pts)/4,pts,c))
    flat=[p for _,pts,_ in quads for p in pts]
    loX,hiX=min(p[0] for p in flat),max(p[0] for p in flat);loY,hiY=min(p[1] for p in flat),max(p[1] for p in flat)
    scale=(size-18)/max(hiX-loX,hiY-loY)
    im=Image.new('RGBA',(size*2,size*2));dr=ImageDraw.Draw(im);centerX=(loX+hiX)/2;centerY=(loY+hiY)/2
    for _,pts,c in sorted(quads,key=lambda z:z[0]):
        coords=[((p[0]-centerX)*scale*2+size,(-p[1]+centerY)*scale*2+size) for p in pts]
        dr.polygon(coords,fill=(*c,255),outline=(*mix(c,(0,0,0),.15),255),width=1)
    return im.resize((size,size),Image.Resampling.LANCZOS)
out=root.parent/'deliverables'/'nixoria-utils-3d-modelle-1.7.0.png'
out.parent.mkdir(parents=True,exist_ok=True)
W,H=1440,1290;im=Image.new('RGB',(W,H),(13,17,25));dr=ImageDraw.Draw(im)
font='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def load_font(size):
    try:return ImageFont.truetype(font,size)
    except OSError:return ImageFont.load_default(size=size)
title=load_font(34);small=load_font(17);tiny=load_font(14)
dr.text((26,20),'NIXORIA  /  30 INDIVIDUELLE 3D-MODELLE',font=title,fill=(229,236,255))
dr.text((27,68),'Modellvorschau aus den echten Minecraft-Cuboid-Modellen · 4 Seltenheitsstufen',font=small,fill=(151,166,192))
total=0
for i,s in enumerate(items):
    model,pal=make(s);total+=len(model['elements'])
    x=24+(i%6)*233;y=108+(i//6)*232
    dr.rounded_rectangle((x,y,x+219,y+218),10,fill=(23,30,43),outline=rgb(s['dark']),width=2)
    tex=render_model(model,pal,154);im.paste(tex,(x+33,y+1),tex)
    label=s['label'];tw=dr.textbbox((0,0),label,font=small)[2]
    dr.text((x+(219-tw)//2,y+159),label,font=small,fill=rgb(s['light']))
    dr.text((x+12,y+189),s['rarity'],font=tiny,fill=(194,208,228))
    c=str(len(model['elements']))+' Teile';tw=dr.textbbox((0,0),c,font=tiny)[2]
    dr.text((x+207-tw,y+189),c,font=tiny,fill=(142,158,181))
im.save(out)
print('Generated',len(items),'individual 3D models with',total,'cuboids:',out)
