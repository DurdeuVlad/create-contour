"""Generates the promo_contour datapack: one function per screenshot scene.
World: superflat (Classic Flat), creative, cheats on. Surface: grass at y=-61, air from y=-60."""
import os, json
OUT=os.path.join(os.path.dirname(__file__),'promo_contour')
FN=os.path.join(OUT,'data','promo','function')
os.makedirs(FN,exist_ok=True)
json.dump({"pack":{"pack_format":48,"description":"Create: Contour promo scenes"}},open(os.path.join(OUT,'pack.mcmeta'),'w'),indent=1)
G=-60  # first air layer

def blk(x,y,z,shape,props="",mat=None):
    p=f"[{props}]" if props else ""
    nbt=f'{{Material:{{Name:"{mat}"}}}}' if mat else ""
    return f"setblock {x} {y} {z} create_contour:{shape}{p}{nbt} replace"

def write(name,lines): open(os.path.join(FN,name+'.mcfunction'),'w').write("\n".join(lines)+"\n")

setup=["gamerule doDaylightCycle false","gamerule doWeatherCycle false","gamerule doMobSpawning false",
 "gamerule randomTickSpeed 0","weather clear","time set 2000","kill @e[type=!player]","gamemode creative @s",
 "effect give @s night_vision infinite 0 true" ]
write('setup',setup)
write('clear',[f"fill {x} {G} -40 {x+9} {G+24} 20 air" for x in range(-20,40,10)]+[f"fill -20 {G-1} -40 40 {G-1} 20 grass_block" ]+["kill @e[type=item]"])

# Shot 1: shape x material matrix
shapes=[("contour_stairs","facing=north,half=bottom,shape=straight"),("contour_slope","facing=north,half=bottom"),
 ("contour_gothic_arch","axis=x"),("contour_sphere",""),("contour_cylinder","axis=z"),("contour_dome","facing=down"),
 ("contour_cone","facing=up"),("contour_torus","axis=z")]
mats=["minecraft:oak_planks","minecraft:cut_copper","minecraft:deepslate_tiles","create:brass_casing","minecraft:cherry_planks"]
L=["function promo:clear","function promo:setup"]
z=-20
for c,(s,p) in enumerate(shapes):
    for r,m in enumerate(reversed(mats)):
        L.append(blk(c*2,G+r*2,z,s,p,m))
L.append(f"fill -8 {G-1} {z-2} 22 {G+14} {z-2} minecraft:light_gray_concrete")
L.append(f"fill -8 {G-1} {z-1} 22 {G-1} {z+12} minecraft:light_gray_concrete")
cx=(len(shapes)-1)*2/2+0.5; cy=G+(len(mats)-1)+0.5
L.append(f"setblock {int(cx//1)} {G+2} {z+9} minecraft:barrier")
L.append(f"tp @s {cx} {G+3} {z+9.5} 180 0")
write('shot1_matrix',L)

# Shot 4: before / after facade. left = blank shapes, right = painted
def facade(ox,z,painted):
    m=lambda mm: mm if painted else None
    out=[]
    for dx in (0,4):  # pillars
        for dy in range(3): out.append(blk(ox+dx,G+dy,z,"contour_pillar","axis=y",m("minecraft:polished_deepslate")))
        out.append(blk(ox+dx,G+3,z,"contour_capital","facing=up",m("minecraft:cut_copper")))
    for dx in (1,2,3): out.append(blk(ox+dx,G+3,z,"contour_gothic_arch","axis=x",m("minecraft:stripped_dark_oak_wood")))
    out.append(blk(ox,G+4,z,"contour_stairs","facing=east,half=bottom,shape=straight",m("minecraft:dark_oak_planks")))
    out.append(blk(ox+4,G+4,z,"contour_stairs","facing=west,half=bottom,shape=straight",m("minecraft:dark_oak_planks")))
    for dx in (1,3): out.append(blk(ox+dx,G+4,z,"contour_slab","type=bottom",m("minecraft:dark_oak_planks")))
    out.append(blk(ox+2,G+4,z,"contour_cone","facing=up",m("minecraft:cut_copper")))
    for dx in range(-1,6): out.append(blk(ox+dx,G-1,z+1,"contour_slab","type=top",m("minecraft:deepslate_tiles")))
    return out
L=["function promo:clear","function promo:setup"]+facade(0,-20,False)+facade(8,-20,True)
L.append(f"fill -8 {G-1} -23 20 {G+12} -23 minecraft:light_gray_concrete")
L.append(f"tp @s 6.5 {G+2.6-1.62} -10.5 180 0")
write('shot4_before_after',L)
print("ok",OUT)

# Shot 3: pavilion build, mixed materials
ROOF="minecraft:dark_oak_planks"; PIL="minecraft:stripped_birch_log"; ACC="minecraft:cut_copper"; BASE="minecraft:deepslate_tiles"
x0,z0=20,-22  # 5x5 footprint x0..x0+4, z0..z0+4
L=["function promo:clear","function promo:setup"]
for x in range(x0-1,x0+6):
    for z in range(z0-1,z0+6): L.append(blk(x,G-1,z,"contour_slab","type=top",BASE))
for (x,z) in [(x0,z0),(x0+4,z0),(x0,z0+4),(x0+4,z0+4)]:
    for dy in range(3): L.append(blk(x,G+dy,z,"contour_pillar","axis=y",PIL))
    L.append(blk(x,G+3,z,"contour_capital","facing=up",ACC))
for dx in (1,2,3):
    L.append(blk(x0+dx,G+3,z0,"contour_gothic_arch","axis=x",PIL)); L.append(blk(x0+dx,G+3,z0+4,"contour_gothic_arch","axis=x",PIL))
    L.append(blk(x0,G+3,z0+dx,"contour_gothic_arch","axis=z",PIL)); L.append(blk(x0+4,G+3,z0+dx,"contour_gothic_arch","axis=z",PIL))
def ring(y,a,b):  # square ring from a..b (inclusive) in both axes
    for i in range(a+1,b):
        L.append(blk(x0+i,y,z0+a,"contour_slope","facing=south,half=bottom",ROOF))
        L.append(blk(x0+i,y,z0+b,"contour_slope","facing=north,half=bottom",ROOF))
        L.append(blk(x0+a,y,z0+i,"contour_slope","facing=east,half=bottom",ROOF))
        L.append(blk(x0+b,y,z0+i,"contour_slope","facing=west,half=bottom",ROOF))
    L.append(blk(x0+a,y,z0+a,"contour_corner_slope","corner=nw,half=bottom",ROOF))
    L.append(blk(x0+b,y,z0+a,"contour_corner_slope","corner=ne,half=bottom",ROOF))
    L.append(blk(x0+a,y,z0+b,"contour_corner_slope","corner=sw,half=bottom",ROOF))
    L.append(blk(x0+b,y,z0+b,"contour_corner_slope","corner=se,half=bottom",ROOF))
ring(G+4,-1,5); ring(G+5,0,4); ring(G+6,1,3)
L.append(blk(x0+2,G+7,z0+2,"contour_pyramid","half=bottom",ROOF))
L.append(blk(x0+2,G+8,z0+2,"contour_finial","facing=up",ACC))
for i in range(1,4):  # inner roof fill so no holes from below
    for j in range(1,4): L.append(blk(x0+i,G+4,z0+j,"contour_slab","type=bottom",ROOF))
L+=[f"place feature minecraft:fancy_oak {x0+10} {G} {z0-6}",f"place feature minecraft:oak {x0-8} {G} {z0-3}",f"place feature minecraft:oak {x0+12} {G} {z0+6}",
    f"place feature minecraft:flower_plain {x0-3} {G} {z0+7}",f"place feature minecraft:flower_plain {x0+6} {G} {z0+7}","time set 11000"]
L.append(f"setblock {x0-7} {G+1} {z0+10} minecraft:barrier")
L.append(f"tp @s {x0-6.5} {G+2} {z0+10.5} -131.6 -10")
write('shot3_pavilion',L)

# Shot 2: Contour Placer in hand, aiming at the next free spot of a half-built copper roof line
L=["function promo:clear","function promo:setup"]
L.append(f"fill -6 {G-1} -21 14 {G+10} -21 minecraft:light_gray_concrete")
L.append(f"fill -6 {G-1} -20 14 {G-1} -12 minecraft:light_gray_concrete")
L.append(f"fill 0 {G} -18 8 {G} -18 minecraft:polished_andesite")
for x in range(0,5): L.append(blk(x,G+1,-18,"contour_slope","facing=south,half=bottom","minecraft:cut_copper"))
L+=["clear @s","give @s create_contour:contour_placer 1","item replace entity @s hotbar.1 with minecraft:cut_copper 64",
    "item replace entity @s hotbar.2 with minecraft:polished_andesite 64","item replace entity @s hotbar.3 with minecraft:oak_planks 64",
    f"tp @s 4.5 {G} -14.5 -163.6 10"]
write('shot2_placer',L)
print('ok2')

# ---------- Full-mod coverage (round 2) ----------
import glob
ALL=sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(os.path.dirname(__file__),'../../../src/main/resources/assets/create_contour/blockstates/*.json')))
ALL=[s for s in ALL if s not in ("contour_blank","contour_ghost")]
WALL="minecraft:light_gray_concrete"
def stage(z=-20,w=(-6,26),h=14):
    return [f"fill {w[0]} {G-1} {z-2} {w[1]} {G+h} {z-2} {WALL}", f"fill {w[0]} {G-1} {z-1} {w[1]} {G-1} {z+14} {WALL}"]
def cam(x,y,z,yaw,pitch):  # y = feet; barrier under feet keeps the camera height
    return [f"setblock {int(x//1)} {int(y)-1} {int(z//1)} minecraft:barrier", f"tp @s {x} {y} {z} {yaw} {pitch}"]

# Catalogue pages: every shape in its default state, 10 per row, 3 rows, one material per page
pages=[ALL[i:i+30] for i in range(0,len(ALL),30)]
pmats=["minecraft:oak_planks","minecraft:cut_copper","minecraft:deepslate_tiles","minecraft:cherry_planks"]
for n,pg in enumerate(pages,1):
    L=["function promo:clear","function promo:setup"]+stage()
    for i,s in enumerate(pg):
        L.append(blk((i%10)*2,G+(2-i//10)*2,-20,s,"",pmats[(n-1)%4]))
    L+=cam(9.5,G+1,-7.5,180,0)
    write(f'cat{n}',L)
open(os.path.join(OUT,'catalogue.txt'),'w').write("\n".join(f"cat{n}: "+", ".join(s[8:] for s in pg) for n,pg in enumerate(pages,1)))

# Layers / slices stacking like snow
L=["function promo:clear","function promo:setup"]+stage()
for i in range(8):
    L.append(blk(i*2,G,-20,"contour_layers",f"layers={i+1}","minecraft:cut_copper"))
    L.append(blk(i*2,G+3,-20,"contour_half_layer",f"layers={min(i+1,8)}","minecraft:oak_planks"))
L+=cam(7.5,G+0.5,-10.5,180,-8)
write('layers',L)

# Waterlogged shapes in a pool
L=["function promo:clear","function promo:setup",f"fill -2 {G-3} -24 12 {G-1} -14 minecraft:prismarine_bricks",f"fill -1 {G-2} -23 11 {G-1} -15 minecraft:water"]
for i,s in enumerate(["contour_stairs","contour_slope","contour_slab","contour_sphere","contour_dome","contour_pillar"]):
    L.append(f"setblock {i*2} {G-1} -19 create_contour:{s}[waterlogged=true]{{Material:{{Name:\"minecraft:mossy_stone_bricks\"}}}} replace")
L+=cam(5.5,G+2,-9.5,180,22)
write('water',L)

# Doors: closed row, open row, iron door on a lever
L=["function promo:clear","function promo:setup"]+stage()
doors=[("contour_door","minecraft:spruce_planks"),("contour_sliding_door","minecraft:birch_planks"),("contour_folding_door","minecraft:cherry_planks"),("contour_iron_door","minecraft:cut_copper")]
for i,(d,m) in enumerate(doors):
    for half in ("lower","upper"):
        L.append(blk(i*3,G+(1 if half=="upper" else 0),-20,d,f"facing=south,half={half},hinge=left,open=false,powered=false",m))
        L.append(blk(i*3+12,G+(1 if half=="upper" else 0),-20,d,f"facing=south,half={half},hinge=left,open=true,powered=false",m))
L.append(blk(24,G,-20,"contour_trapdoor","facing=south,half=bottom,open=false",  "minecraft:dark_oak_planks"))
L+=cam(11,G+0.6,-8.5,180,0)
write('doors',L)

# Orientation: one stair in every facing/half, Create wrench in hand
L=["function promo:clear","function promo:setup"]+stage()
i=0
for half in ("bottom","top"):
    for f in ("north","east","south","west"):
        L.append(blk(i*2,G+(0 if half=="bottom" else 2),-20,"contour_stairs",f"facing={f},half={half},shape=straight","minecraft:polished_andesite")); i+=1
L=L[:]  # place rows: first row bottom halves at x 0..6, second row top halves at x 8..14 -> keep simple grid
L+=["clear @s","give @s create:wrench 1"]+cam(7.5,G,-13.5,180,-12)
write('orient',L)

# Kinetic cogwheels: painted Contour cogwheels driven by a creative motor
L=["function promo:clear","function promo:setup"]+stage()
L.append(f"setblock 0 {G+2} -20 create:creative_motor[facing=south]")
cm=["minecraft:oak_planks","minecraft:cut_copper","minecraft:deepslate_tiles","minecraft:cherry_planks","create:brass_casing","minecraft:quartz_block"]
for i,m in enumerate(cm):
    L.append(blk(i,G+2+(i%2),-19,"contour_cogwheel","axis=z",m))
L+=cam(3,G+1,-14.5,180,-5)
write('cogs',L)

# Medieval house front: half-timber, beams, louvers, sills, awning
L=["function promo:clear","function promo:setup","time set 11500"]
x0=0
for x in range(x0,x0+9):
    for y in range(0,6):
        L.append(f"setblock {x} {G+y} -22 minecraft:white_terracotta")
for x in (x0,x0+4,x0+8):
    for y in range(0,6): L.append(blk(x,G+y,-21,"contour_beam","axis=y","minecraft:stripped_dark_oak_log"))
for x in range(x0+1,x0+8):
    if x==x0+4: continue
    L.append(blk(x,G+2,-21,"contour_half_timber","diag_rising=true,facing=south","minecraft:stripped_dark_oak_log"))
    L.append(blk(x,G+5,-21,"contour_beam","axis=x","minecraft:stripped_dark_oak_log"))
for x in (x0+2,x0+6):
    L.append(blk(x,G+3,-21,"contour_louver","facing=south","minecraft:spruce_planks")); L.append(blk(x,G+2,-20,"contour_sill","facing=south","minecraft:spruce_planks"))
for x in range(x0-1,x0+10): L.append(blk(x,G+6,-21,"contour_slope","facing=north,half=bottom","minecraft:dark_oak_planks"))
for y in (0,1): L.append(blk(x0+4,G+y,-20,"contour_door",f"facing=south,half={'lower' if y==0 else 'upper'},hinge=left,open=false,powered=false","minecraft:spruce_planks"))
L.append(blk(x0+4,G+2,-20,"contour_awning","facing=south","minecraft:red_wool"))
L+=cam(4.5,G+1,-12.5,180,-10)
write('medieval',L)

# Industrial: catwalk, handrail, I-beams, truss, smokestack, pipe caps
L=["function promo:clear","function promo:setup"]+stage()
for x in range(0,12): L.append(blk(x,G+3,-19,"contour_catwalk","axis=x","minecraft:iron_block"))
for x in range(0,12): L.append(blk(x,G+4,-19,"contour_handrail","facing=south","minecraft:iron_block"))
for x in (0,5,11):
    for y in range(0,3): L.append(blk(x,G+y,-19,"contour_i_beam","axis=y","minecraft:cut_copper"))
for x in range(0,12): L.append(blk(x,G+6,-20,"contour_truss","facing=south","create:brass_casing"))
for y in range(0,9): L.append(blk(14,G+y,-20,"contour_smokestack","axis=y","minecraft:bricks"))
L.append(blk(3,G+4,-20,"contour_pipe_cap","facing=up","minecraft:cut_copper"))
L+=cam(7,G+2,-8.5,180,0)
write('industrial',L)
print('round2', len(ALL),'shapes,',len(pages),'pages')
