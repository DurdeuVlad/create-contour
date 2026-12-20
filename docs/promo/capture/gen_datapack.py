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

# Shot 2: Contour Placer in hand, half-built arch wall in front
L=["function promo:clear","function promo:setup"]
for dx in range(-2,9):
  for dz in range(-20,-15):
    L.append(blk(dx,G-1,dz,"contour_slab","type=top",BASE))
for dx in range(0,7):
    if dx in (0,6):
        for dy in range(3): L.append(blk(dx,G+dy,-20,"contour_pillar","axis=y","minecraft:polished_andesite"))
for dx in (1,2): L.append(blk(dx,G+2,-20,"contour_gothic_arch","axis=x","minecraft:polished_andesite"))
L+=["clear @s","give @s create_contour:contour_placer 1","item replace entity @s hotbar.1 with minecraft:polished_andesite 64",
    "item replace entity @s hotbar.2 with minecraft:cut_copper 64","item replace entity @s hotbar.3 with minecraft:oak_planks 64",
    f"tp @s 4.5 {G} -15.5 -153.4 -17"]
write('shot2_placer',L)
print('ok2')
