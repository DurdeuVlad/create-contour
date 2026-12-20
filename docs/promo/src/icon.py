import sys; sys.path.insert(0,'/tmp/promo/lib')
from iso import *
from PIL import Image, ImageDraw, ImageFilter
neutral=Image.open('/tmp/repos/create-contour/src/main/resources/assets/create_contour/textures/block/contour_neutral.png').convert('RGB')
planks=tex_planks()
def tex(x,y,z): return neutral if x<0.5 else planks
S=2048
img=Image.new('RGB',(S,S),(30,28,26))
# background vignette glow
glow=Image.new('L',(S//4,S//4),0); gd=ImageDraw.Draw(glow); gd.ellipse((S//16,S//16-40,S//4-S//16,S//4-S//16-40),fill=110)
glow=glow.filter(ImageFilter.GaussianBlur(60)).resize((S,S))
img=Image.composite(Image.new('RGB',(S,S),(92,70,40)),img,glow)
d=ImageDraw.Draw(img)
a=780; o=(S/2, S*0.47)
# draw order: back to front. top step (back), then bottom slab
draw_box(d,((0,0.5,0),(1,1,0.5)),tex,o,a)
draw_box(d,((0,0,0),(1,0.5,1)),tex,o,a)
# brass seam at x=0.5 along visible surfaces
seam=[(0.5,1,0),(0.5,1,0.5),(0.5,0.5,0.5),(0.5,0.5,1),(0.5,0,1)]
d.line([project(p,o,a) for p in seam],fill=(240,184,72),width=22,joint='curve')
img=img.resize((512,512),Image.LANCZOS)
img.save('/tmp/promo/contour/icon_512.png')
img.resize((64,64),Image.LANCZOS).resize((256,256),Image.NEAREST).save('/tmp/promo/contour/icon_64_preview.png')
