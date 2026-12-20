function promo:clear
function promo:setup
fill -10 -61 -40 30 -61 0 minecraft:light_gray_concrete
setblock 0 -60 -24 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 3 -60 -24 create_contour:contour_stairs[facing=east,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 6 -60 -24 create_contour:contour_stairs[facing=south,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 9 -60 -24 create_contour:contour_stairs[facing=west,half=bottom,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 0 -60 -21 create_contour:contour_stairs[facing=north,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 3 -60 -21 create_contour:contour_stairs[facing=east,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 6 -60 -21 create_contour:contour_stairs[facing=south,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 9 -60 -21 create_contour:contour_stairs[facing=west,half=top,shape=straight]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 4 -57 -15 minecraft:barrier
tp @s 4.5 -56 -14.5 180 30
