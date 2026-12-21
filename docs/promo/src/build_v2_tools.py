import sys; sys.path[:0]=['/tmp/promo/lib','/tmp/promo/contour']
from render import *; from brand import BRAND
T='/mnt/project-files/contour-tools/'; O='/tmp/promo/contour/v2/'
F=lambda *a,**k: feature_card(BRAND,*a,**k)
cards=[
 ('14-placer',F(O+'placer_crop.png',"The Contour Placer","Aim to see a ghost of the shape, left-click to place it. Its accelerator cog spins on every shot and the rear screen shows the selected shape.")),
 ('15-texture-gun',F(O+'paint_pair.png',"Contour Texture Gun","Sneak and right-click a block to load its paint. Right-click a shape to paint it, left-click to strip it and get the material back.",labels=[(25,8,"Before"),(75,8,"After")])),
 ('16-tools',F(O+'gui_crop.png',"Two tools in Create's style","Both craft by hand or in a mechanical crafter. The slot icon shows the Placer's shape and the gun's loaded paint.")),
]
render_all([(*c,O+f'gallery-{k}.png') for k,c in cards])
