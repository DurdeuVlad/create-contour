import sys; sys.path[:0]=['/tmp/promo/lib','/tmp/promo/contour']
from render import *; from brand import BRAND
R='/tmp/repos/create-contour/docs/promo/capture/raw/'; O='/tmp/promo/contour/out/'
import shutil,os; shutil.rmtree(O,ignore_errors=True)
F=lambda *a,**k: feature_card(BRAND,*a,**k)
cards=[
 ('01-title',title_card(BRAND,R+'shot3_pavilion.png')),
 ('02-shapes',F(R+'shot1_matrix.png',"114 shapes, any material","Stairs, slopes, arches, spheres, domes, cones and 108 more, each in the material you choose.",focus='center 35%')),
 ('03-paint',F(R+'shot4_before_after.png',"Place blank, paint after","Shapes start blank. Apply any full block and the shape renders and collides as that material.",labels=[(36,62,"Blank"),(64,62,"Painted")],focus="center 15%")),
 ('04-pavilion',F(R+'shot3_pavilion.png',"Build what blocks can't","Every part of this pavilion is a Contour shape: pillars, capitals, arches, slopes and a finial.",focus="center 75%")),
 ('05-timber',F(R+'medieval.png',"Timber-frame fronts in minutes","Half-timber braces, beams, louvers, sills, an awning and a door, all painted from vanilla blocks.",focus="center 60%")),
]
names={1:"arc wall to crenellation",2:"cross to lattice",3:"layers to scotia",4:"semaphore to wheel"}
cnt={1:30,2:30,3:30,4:26}
for n in range(1,5):
    cards.append((f'{5+n:02d}-catalogue-{n}',F(R+f'cat{n}.png',f"Every shape, page {n} of 4",f"{cnt[n]} shapes, {names[n]}. Shown in their default orientation.",zoom=1.15,focus="center 75%")))
cards+=[
 ('10-layers',F(R+'layers.png',"Layers stack like snow","Layers, half-layers and slices grow one step per click when the material matches.",focus="center 60%")),
 ('11-water',F(R+'water.png',"Every shape waterlogs","Build piers, fountains and flooded ruins without air pockets around the shapes.",focus="center 45%")),
 ('12-orient',F(R+'orient.png',"Any orientation","The Create wrench cycles a placed shape through every facing and half. Here: one stair, 8 ways.",zoom=1.3,focus="55% 62%")),
 ('13-cogs',F(R+'cogs.png',"Painted cogwheels that really turn","Contour cogwheels are real Create kinetic parts: paint them any material and they still mesh and spin.",zoom=1.45,focus="62% 42%")),
 ('14-placer',F(R+'shot2_placer.png',"The Contour Placer","Aim, left-click to place a shape. Right-click swoops it back into blank ammo and refunds the material.")),
 ('15-placer-picker',F(R+'placer_gui.png',"Pick from every shape","Sneak and right-click the Placer to open its back-panel shape selector.",zoom=1.35,focus="30% 60%")),
]
jobs=[(*c,O+f'gallery-{k}.png') for k,c in cards]
jobs.append((*header_banner(BRAND,R+'shot1_matrix.png'),O+'banner.png'))
for lab in ["Why Contour","Features","Create integration","Every shape","For modpack makers","Requirements"]:
    jobs.append((*strip(BRAND,lab),O+f'strip-{lab.lower().replace(" ","-")}.png'))
render_all(jobs)
