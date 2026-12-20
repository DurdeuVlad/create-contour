function promo:clear
function promo:setup
fill -6 -61 -22 26 -46 -22 minecraft:light_gray_concrete
fill -6 -61 -21 26 -61 -6 minecraft:light_gray_concrete
setblock 0 -60 -20 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 2 -60 -20 create_contour:contour_stairs[facing=east,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 4 -60 -20 create_contour:contour_stairs[facing=south,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 6 -60 -20 create_contour:contour_stairs[facing=west,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 8 -58 -20 create_contour:contour_stairs[facing=north,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 10 -58 -20 create_contour:contour_stairs[facing=east,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 12 -58 -20 create_contour:contour_stairs[facing=south,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 14 -58 -20 create_contour:contour_stairs[facing=west,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
clear @s
give @s create:wrench 1
setblock 7 -61 -14 minecraft:barrier
tp @s 7.5 -60 -13.5 180 -12
