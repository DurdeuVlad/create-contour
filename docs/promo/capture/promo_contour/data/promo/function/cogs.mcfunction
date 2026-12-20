function promo:clear
function promo:setup
fill -6 -61 -22 26 -46 -22 minecraft:light_gray_concrete
fill -6 -61 -21 26 -61 -6 minecraft:light_gray_concrete
setblock 0 -58 -20 create:creative_motor[facing=south]
setblock 0 -58 -19 create_contour:contour_cogwheel[axis=z]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 1 -58 -19 create_contour:contour_cogwheel[axis=z]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 2 -58 -19 create_contour:contour_cogwheel[axis=z]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 3 -58 -19 create_contour:contour_cogwheel[axis=z]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 4 -58 -19 create_contour:contour_cogwheel[axis=z]{Material:{Name:"create:brass_casing"}} replace
setblock 5 -58 -19 create_contour:contour_cogwheel[axis=z]{Material:{Name:"minecraft:quartz_block"}} replace
setblock 0 -60 -16 minecraft:barrier
tp @s 0.5 -59 -15.5 -160 -5
