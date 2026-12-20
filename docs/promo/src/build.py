import sys; sys.path[:0]=['/tmp/promo/lib','/tmp/promo/contour']
from render import *; from brand import BRAND
R='/tmp/repos/create-contour/docs/promo/capture/raw/'; O='/tmp/promo/contour/out/'
jobs=[(*header_banner(BRAND,R+'shot1_matrix.png'),O+'banner.png'),
(*title_card(BRAND,R+'shot3_pavilion.png'),O+'gallery-1-title.png'),
(*feature_card(BRAND,R+'shot1_matrix.png',"114 shapes, any material","Stairs, slopes, arches, spheres, domes, cones and 108 more, each in the material you choose.",focus='center 35%'),O+'gallery-2-shapes.png'),
(*feature_card(BRAND,R+'shot4_before_after.png',"Place blank, paint after","Shapes start blank. Apply any full block and the shape renders and collides as that material.",labels=[(36,62,"Blank"),(64,62,"Painted")],focus="center 15%"),O+'gallery-3-paint.png'),
(*feature_card(BRAND,R+'shot3_pavilion.png',"Build what blocks can't","Every part of this pavilion is a Contour shape: pillars, capitals, arches, slopes and a finial.",focus="center 75%"),O+'gallery-4-build.png')]
jobs.append((*feature_card(BRAND,R+'shot2_placer.png',"The Contour Placer","Aim, left-click to place a shape. Right-click swoops it back into blank ammo and refunds the material."),O+'gallery-5-placer.png'))
for lab in ["Features","How it works","Requirements","Compatibility","FAQ"]:
    jobs.append((*strip(BRAND,lab),O+f'strip-{lab.lower().replace(" ","-")}.png'))
render_all(jobs)
