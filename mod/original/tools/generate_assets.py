"""Generate original high-detail, two-part Minecraft drill models from the concept."""
import json, random, math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/nixoria_drills'
for sub in ['models/item','items','textures/item','lang']:(ROOT/sub).mkdir(parents=True,exist_ok=True)
PALETTES={
 'jayjay':((208,28,21),(255,34,17),'JayJays Bohrer'),
 'bob':((18,84,219),(12,163,255),'Bobs Bohrer'),
 'sample':((211,96,12),(255,132,15),'Samples Bohrer')}
MATERIALS={
 'steel':(136,137,148),'steel_face':(164,165,177),'edge':(206,207,218),
 'steel_dark':(89,90,103),'gunmetal':(66,66,79),'frame':(153,154,168),
 'frame_edge':(204,205,217),'dark':(38,38,47),'shadow':(17,17,24),
 'rubber':(27,27,34),'bolt':(193,194,204),'slot':(11,12,17),'titanium':(115,119,134)}
FACES=('north','south','east','west','up','down')
# Distinct, original iconography for the three drill families. 1 = illuminated cell.
# JayJay: crown; Bob: diamond; Sample: three-point ore cluster.
CRESTS={
 'jayjay':('1001001','1101011','1111111','0111110','0111110','0111110'),
 'bob':('0001000','0011100','0111110','1111111','0111110','0011100','0001000'),
 'sample':('0011000','0111100','0010010','0100111','1110110','0100000'),
}
NIXORIA=('10001','11001','11001','10101','10011','10011','10001')

def write(path,o): path.write_text(json.dumps(o,ensure_ascii=False,indent=2)+'\n')
def clamp(x): return max(0,min(255,round(x)))
def tint(col,delta): return tuple(clamp(x+delta) for x in col)
def texture(name,col,kind):
    rnd=random.Random(name)
    size=32
    im=Image.new('RGBA',(size,size))
    draw=ImageDraw.Draw(im)
    for y in range(size):
        for x in range(size):
            if kind=='glow':
                # Colored edges and white-hot centre are baked into the emissive material.
                t=min(x,y,size-1-x,size-1-y)
                white=max(0,min(.63,(t-1)/8))
                c=tuple(clamp(v*(1-white)+255*white) for v in col)
            else:
                d=rnd.choice([-12,-8,-5,0,0,0,4,7,10])
                d+=8*math.cos((x-3)*math.pi/35) if kind in ('metal','paint') else 0
                d+=(4 if (x//4+y//4)%2 else -3)
                if kind in ('metal','paint'):
                    if y in (0,1):d+=24
                    elif y in (30,31):d-=24
                    if x==0:d+=15
                    if x==31:d-=17
                c=tint(col,d)
            im.putpixel((x,y),c+(255,))
    if kind=='panel':
        # Beveled, pixelated manufactured plate. The bevel complements real 3-D rails.
        draw.rectangle((0,0,31,31),outline=tint(col,-28)+(255,),width=2)
        draw.line((2,2,29,2),fill=tint(col,32)+(255,),width=1)
        draw.line((2,2,2,29),fill=tint(col,20)+(255,),width=1)
        draw.line((3,29,29,29),fill=tint(col,-25)+(255,),width=1)
        for x,y in [(4,4),(27,4),(4,27),(27,27)]:
            draw.rectangle((x,y,x+1,y+1),fill=tint(col,-26)+(255,))
    im.save(ROOT/'textures/item'/f'{name}.png')

for n,c in MATERIALS.items(): texture(n,c,'metal' if n not in ('rubber','shadow','slot','dark') else 'plain')
for owner,(base,glow,_) in PALETTES.items():
    texture(owner,base,'paint')
    texture(owner+'_panel',base,'panel')
    texture(owner+'_light',tint(base,24),'paint')
    texture(owner+'_dark',tuple(clamp(v*.63) for v in base),'paint')
    texture(owner+'_glow',glow,'glow')
    texture(owner+'_bright',tuple(clamp(v*.40+153) for v in glow),'glow')
    # A slightly darker illuminated accent complements the hot white power rails.
    texture(owner+'_accent',glow,'paint')

DISPLAY={
 'gui':{'rotation':[23,135,0],'translation':[0,0,0],'scale':[.49,.49,.49]},
 'firstperson_righthand':{'rotation':[5,0,0],'translation':[1.8,-1.6,1.3],'scale':[.76,.76,.76]},
 'firstperson_lefthand':{'rotation':[5,0,0],'translation':[-1.8,-1.6,1.3],'scale':[.76,.76,.76]},
 'thirdperson_righthand':{'rotation':[0,0,0],'translation':[0,3,1],'scale':[.72,.72,.72]},
 'thirdperson_lefthand':{'rotation':[0,0,0],'translation':[0,3,1],'scale':[.72,.72,.72]},
 'ground':{'translation':[0,3,0],'scale':[.43,.43,.43]},
 'fixed':{'rotation':[0,90,0],'scale':[.49,.49,.49]}}

def model(owner,tier):
    elements=[]
    color=owner
    panel=owner+'_panel'
    light=owner+'_light'
    colored_dark=owner+'_dark'
    glow=owner+'_glow'
    bright=owner+'_bright'
    accent=owner+'_accent'
    def box(a,b,t,*,rotation=None,faces=None,cap=None):
        a,b=[round(v,5) for v in a],[round(v,5) for v in b]
        assert all(a[i]<b[i] for i in range(3)),(a,b)
        assert all(-16<=v<=32 for v in a+b),(a,b)
        fs={f:{'texture':'#'+(cap if cap and f in ('north','south') else t),'uv':[0,0,16,16]} for f in (faces or FACES)}
        e={'from':a,'to':b,'faces':fs}
        if t in (glow,bright):e.update({'light_emission':15,'shade':False})
        if rotation:e['rotation']={'origin':[round(v,5) for v in rotation[0]],'axis':rotation[1],'angle':rotation[2],'rescale':False}
        elements.append(e)
    def glyph_runs(pattern):
        for row,line in enumerate(pattern):
            col=0
            while col<len(line):
                if line[col]=='0':col+=1;continue
                end=col+1
                while end<len(line) and line[end]=='1':end+=1
                yield row,col,end
                col=end
    def octagon(r,z0,z1,t,cap=None):
        """Four strips make a true 8-sided cylinder, not a plus-shaped cross section.
        Only exterior side faces are emitted; offset caps prevent coplanar overlap.
        """
        a=r*(math.sqrt(2)-1)
        for j,angle in enumerate((0,90,45,-45)):
            dz=j*.003
            if angle==90:
                box([8-a,8-r,z0+dz],[8+a,8+r,z1-dz],t,faces=('up','down','north','south'),cap=cap)
            else:
                box([8-r,8-a,z0+dz],[8+r,8+a,z1-dz],t,
                    rotation=([8,8,(z0+z1)/2],'z',angle) if angle else None,
                    faces=('east','west','north','south'),cap=cap)

    # Seven massive steel stages, each built as a bevel, a cutting face and dark root.
    # The complete bit is its own separately rotating item layer.
    stages=[(.70,-9.3,-7.9),(1.21,-7.9,-6.5),(1.87,-6.5,-4.8),
            (2.55,-4.8,-3.0),(3.36,-3.0,-.8),(4.17,-.8,1.8),(5.05,1.8,4.75)]
    for i,(r,z0,z1) in enumerate(stages):
        d=z1-z0
        octagon(r*.84,z0,z0+d*.22,'steel_dark','steel_face')
        octagon(r,z0+d*.22,z0+d*.67,'edge','steel_face')
        if tier==3 and i>=2:
            octagon(r*1.014,z0+d*.65,z0+d*.84,glow)
            # Proud bands of light remain visibly emissive from the side and front.
            octagon(r*1.021,z0+d*.705,z0+d*.778,bright)
            octagon(r*.90,z0+d*.84,z1,'steel_dark','steel')
        else:
            octagon(r*.9,z0+d*.67,z1,'steel_dark','steel')
        # Two raised cutter pads, staggered around the barrel so spinning reads clearly.
        if i>=2:
            # Individual cutter patterns: aggressive stagger, balanced opposing, triple stagger.
            cut=max(.22,r*(.28 if owner=='jayjay' else .23 if owner=='bob' else .25))
            n=(i+(1 if owner=='bob' else 0))%4
            teeth=(n*90,((n+2)%4)*90) if owner!='sample' or tier==1 else (n*90,((n+1)%4)*90,((n+2)%4)*90)
            for theta in teeth:
                zz=z0+d*.29
                angle=theta if theta in (0,90,180,270) else 0
                ranges={
                  0:([8-cut/2,8+r*.84,zz],[8+cut/2,8+r+.08,zz+d*.29]),
                  90:([8+r*.84,8-cut/2,zz],[8+r+.08,8+cut/2,zz+d*.29]),
                  180:([8-cut/2,8-r-.08,zz],[8+cut/2,8-r*.84,zz+d*.29]),
                  270:([8-r-.08,8-cut/2,zz],[8-r*.84,8+cut/2,zz+d*.29])}
                box(*ranges[angle],'steel_face')
    octagon(4.96,4.75,5.08,'steel_dark')
    head=elements; elements=[]

    # Stationary motor collar: thick colored flange with a faceted black bearing.
    octagon(5.36,5.08,5.85,'rubber','gunmetal')
    octagon(5.65,5.85,6.17,'gunmetal')
    if tier>=2:
        octagon(5.79,6.12,6.55,glow)
        octagon(5.81,6.23,6.43,bright)
        octagon(5.59,6.48,6.76,'shadow')
    else:
        octagon(5.65,6.17,6.76,color)
    octagon(5.87,6.76,8.0,color,colored_dark)
    octagon(5.76,7.00,7.36,light) # structural front band
    # Solid central motor with chamfered shoulders and black undercarriage.
    box([3.35,3.8,7.96],[12.65,12.2,20.73],'dark')
    box([4.3,2.95,8.04],[11.7,3.8,20.0],'rubber')
    box([4.3,12.2,8.04],[11.7,12.93,19.5],'gunmetal')
    box([3.05,4.55,8.10],[12.95,11.45,20.3],colored_dark)
    box([3.2,4.7,8.4],[12.8,11.3,19.8],color)
    # Back assembly: recognizable square black/red bumper and power pack.
    octagon(5.38,20.2,20.85,'dark')
    octagon(5.54,20.85,21.63,color)
    octagon(5.24,21.63,22.07,'gunmetal')
    octagon(4.68,22.07,22.45,'rubber')
    box([5.0,5.0,22.45],[11,11,22.7],color)
    box([6.0,6.0,22.7],[10,10,22.87],'shadow')
    # Reinforced terraced top casing, cooling fins, front and rear bumpers.
    for z in [8.14,18.55]:
        box([3.85,12.08,z],[12.15,13.43,z+1.55],color if tier==1 else 'frame')
        box([4.5,13.43,z+.12],[11.5,13.74,z+1.23],light if tier==1 else 'frame_edge')
    box([4.85,12.93,10.05],[11.15,13.18,13.12],color)
    box([5.6,13.18,10.32],[10.4,13.32,11.16],colored_dark)
    for z in [14.0,15.28,16.56]:
        box([4.58,12.87,z],[11.42,13.57,z+.96],'rubber')
        box([4.88,13.57,z+.08],[11.12,13.75,z+.75],'gunmetal')
    # A nameplate set into the spine, with a true 3-D Nixoria 'N'.
    box([5.12,13.32,10.20],[10.88,13.45,13.06],'titanium' if tier>1 else colored_dark)
    box([5.38,13.45,10.38],[10.62,13.53,12.88],'shadow')
    # Top emblem: centered Nixoria N, raised pixels, two luminous status pips.
    for row,start,end in glyph_runs(NIXORIA):
        cell=.30
        box([7.25+start*cell,13.53,10.55+row*cell],
            [7.25+end*cell,13.64,10.55+(row+1)*cell],bright if tier>1 else glow)
    for x in [5.82,9.85]:
        box([x,13.53,11.02],[x+.30,13.65,12.20],accent)
    if tier>=2:
        for z in ([14.15] if tier==2 else [14.15,15.43,16.71]):
            box([5.2,13.75,z],[10.8,14.01,z+.37],bright)
    # Raised battery shoe runs along the underside, ribbed like a grip, without a separate handle.
    box([4.4,2.48,9.28],[11.6,3.06,17.92],'rubber')
    box([4.9,2.12,10.26],[11.1,2.48,16.92],color)
    for z in [11.0,12.15,13.30,14.45,15.60]:
        box([5.1,1.98,z],[10.9,2.13,z+.40],'dark')
    # Side armour mirrored exactly on both sides.
    for s in (-1,1):
        # A local coordinate measured out from the central axis.
        def side(y0,y1,z0,z1,d0,d1,t,turn=None):
            xa,xb=(8+d0,8+d1) if s>0 else (8-d1,8-d0)
            rot=([8+s*(d0+d1)/2,(y0+y1)/2,(z0+z1)/2],'x',turn) if turn else None
            box([xa,y0,z0],[xb,y1,z1],t,rotation=rot)
        # Recessed/raised side control plate: V1 red panel, black longitudinal vents.
        side(4.64,11.36,8.22,19.73,4.92,5.21, 'dark')
        side(5.07,10.96,8.58,19.26,5.21,5.47,panel)
        side(10.96,11.25,8.8,19.05,5.21,5.37,light)
        side(4.88,5.07,8.8,19.05,5.21,5.37,colored_dark)
        side(5.40,6.4,9.0,18.85,5.47,5.58,colored_dark)
        if tier==1:
            side(6.6,10.22,12.05,17.9,5.47,5.67,panel)
            for z in [13.1,14.72,16.32]:
                side(6.95,9.9,z,z+.65,5.67,5.73,'slot')
                side(6.94,9.9,z+.65,z+.78,5.67,5.73,colored_dark)
            # The plain V1 indicator is now an owner-specific inset crest.
            side(6.78,10.13,8.92,11.88,5.48,5.62,colored_dark)
            side(7.08,9.84,9.12,11.68,5.62,5.73,'shadow')
            side(5,5.64,17.3,18.72,5.57,5.86,color)
        else:
            # Front and rear metallic armor brackets, silver edges, squared rivets.
            side(4.72,11.15,8.18,9.53,5.38,5.94,'frame')
            side(5.02,10.88,8.25,8.48,5.94,6.00,'frame_edge')
            if tier==2:
                side(10.25,11.61,10.02,18.87,5.34,5.88,'frame')
                side(11.57,11.83,10.10,18.78,5.38,5.82,'frame_edge')
                side(4.37,5.72,10.02,18.87,5.34,5.88,'frame')
                side(4.37,4.59,10.10,18.78,5.88,5.95,'steel_dark')
            else:
                # The advanced shell has angular dark-metal shoulders instead of V2's rectangular silver frame.
                side(10.35,11.45,12.95,18.95,5.34,5.92,'gunmetal')
                side(10.63,11.66,17.33,19.05,5.34,5.95,'frame')
                side(9.92,10.85,10.5,13.43,5.52,5.99,'frame',-22.5)
                side(4.57,5.45,12.95,18.81,5.34,5.92,'gunmetal')
                side(4.56,5.37,10.15,13.50,5.52,5.99,'frame',22.5)
                side(4.3,4.75,16.9,18.65,5.88,5.99,'frame')
            for z in [8.86,17.89]:
                for y in [4.78,10.66]:
                    side(y,y+.57,z,z+.57,5.97,6.12,'bolt')
                    side(y+.15,y+.39,z+.14,z+.40,6.12,6.15,'steel_dark')
            side(5.72,10.25,10,18.8,5.48,5.68,'shadow')
            side(6.13,9.86,10.32,12.78,5.68,5.81,panel)
            if tier==2:
                side(6.18,9.82,13.04,18.42,5.68,5.86,'dark')
                for y in [7.2,8.45]:
                    side(y,y+.45,13.63,17.94,5.86,6.07,glow)
                    side(y+.09,y+.35,13.75,17.82,6.07,6.09,bright)
                # Lower illuminated slanted bar and rear vertical indicator.
                side(3.71,4.10,9.28,12.85,5.1,5.42,bright)
                side(6.82,9.19,19.95,20.34,5.47,5.83,glow)
            else:
                # V3: multi-layer octagonal side core and aggressive diagonal armor.
                # Real rotated geometry makes the shell much less box-like than V2.
                cy,cz=8.0,15.13
                def core_oct(r,d0,d1,t):
                    a=r*(math.sqrt(2)-1)
                    for k,theta in enumerate((0,90,45,-45)):
                        if theta==90:side(cy-a,cy+a,cz-r,cz+r,d0,d1-k*.004,t)
                        else:side(cy-r,cy+r,cz-a,cz+a,d0,d1-k*.004,t,theta or None)
                core_oct(2.58,5.81,6.05,'shadow')
                core_oct(2.43,6.05,6.18,'frame')
                core_oct(2.18,6.18,6.31,'gunmetal')
                core_oct(1.97,6.31,6.43,'shadow')
                # A slim colored diamond, pixel-stepped with a white-hot inner border.
                cell=.43
                for yy in range(-3,4):
                    for zz in range(-3,4):
                        man=abs(yy)+abs(zz)
                        if man==3:
                            side(cy+(yy-.50)*cell,cy+(yy+.50)*cell,cz+(zz-.50)*cell,cz+(zz+.50)*cell,6.43,6.54,bright)
                        elif man==4 and max(abs(yy),abs(zz))<=3:
                            side(cy+(yy-.49)*cell,cy+(yy+.49)*cell,cz+(zz-.49)*cell,cz+(zz+.49)*cell,6.43,6.48,glow)
                # Angular top and bottom shoulder plates, comparison-image silhouette.
                side(9.68,10.51,9.71,13.78,5.94,6.14,light,22.5)
                side(5.45,6.29,9.71,13.78,5.94,6.14,colored_dark,-22.5)
                for z in [10.33,11.36,12.39]:
                    side(9.65,10.88,z,z+.35,6.14,6.29,bright,-22.5)
                side(3.62,4.18,10.01,13.78,5.18,5.65,colored_dark)
                side(3.78,4.01,10.34,13.47,5.65,5.78,bright)
                # Rear vented armor with the three reference-style lights.
                side(5.86,10.12,18.77,20.53,5.46,5.95,'dark')
                for z in [19.03,19.56,20.09]:
                    side(6.9,9.32,z,z+.28,5.95,6.14,bright)
                side(4.48,5.32,18.55,19.85,5.48,5.84,light,-22.5)
                side(4.61,5.16,18.89,19.23,5.84,5.94,glow,-22.5)
        # Personal crest, raised from the motor's nameplate.
        # All sides display the same emblem (crown / diamond / crystal cluster).
        cy,cz = ((8.41,10.40) if tier==1 else (8.0,11.55) if tier==2 else (7.77,11.40))
        c=.305 if tier==1 else (.315 if tier==2 else .275)
        d=5.73 if tier==1 else (5.82 if tier==2 else 6.10)
        if tier>1:
            side(cy-1.10,cy+1.10,cz-1.20,cz+1.20,d-.02,d+.10,'gunmetal')
            side(cy-.99,cy+.99,cz-1.10,cz+1.10,d+.10,d+.15,'shadow')
            d+=.15
        for row,start,end in glyph_runs(CRESTS[owner]):
            y=cy+(len(CRESTS[owner])/2-row-1)*c
            z0=cz+(start-3.5)*c;z1=cz+(end-3.5)*c
            side(y+.015,y+c-.015,z0+.015,z1-.015,d,d+.10,bright if tier>1 else glow)
        # Discreet model-specific badge pips on the rear quarter.
        if tier>=2:
            for n in range(tier):
                z=17.12+n*.56
                y=5.87 if tier==2 else 5.07
                side(y,y+.27,z,z+.37,6.03,6.15,glow)
        # The stationary collar receives long colored caps on the flat sides.
        side(4.97,11.03,6.77,7.86,5.34,5.93,color)
        side(5.26,10.74,7.0,7.28,5.93,6.0,light if tier==1 else glow)
    # rear power lights, strong V3 accent / restrained V1.
    for side in (-1,1):
        for z in ([21.0] if tier==1 else [21.0,21.45]):
            x=8+side*2.85
            box([x-.28,12.18,z],[x+.28,12.55,z+.20],glow)
    return elements,head

lang={}
for owner,(_,_,label) in PALETTES.items():
    for tier in (1,2,3):
        key=f'{owner}_drill_v{tier}'
        lang[f'item.nixoria_drills.{key}']=f'{label} V{tier}'
        body,head=model(owner,tier)
        textures={n:'nixoria_drills:item/'+n for n in list(MATERIALS)+[owner,owner+'_panel',owner+'_light',owner+'_dark',owner+'_glow',owner+'_bright',owner+'_accent']}
        textures['particle']='nixoria_drills:item/'+owner
        for part,geometry in [('body',body),('head',head)]:
            assert geometry
            write(ROOT/'models/item'/f'{key}_{part}.json',{'ambientocclusion':False,'gui_light':'front','textures':textures,'elements':geometry,'display':DISPLAY})
        write(ROOT/'items'/f'{key}.json',{'model':{'type':'minecraft:composite','models':[{'type':'minecraft:model','model':f'nixoria_drills:item/{key}_{part}'} for part in ('body','head')]},'hand_animation_on_swap':False})
        print(key, len(body),'body elements,',len(head),'rotating head elements')
for locale in ('de_de','en_us'):write(ROOT/'lang'/f'{locale}.json',lang)
