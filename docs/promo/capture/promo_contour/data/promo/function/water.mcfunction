function promo:clear
function promo:setup
fill -2 -63 -24 12 -61 -14 minecraft:prismarine_bricks
fill -1 -62 -23 11 -61 -15 minecraft:water
setblock 0 -61 -19 create_contour:contour_stairs[waterlogged=true]{Material:{Name:"minecraft:mossy_stone_bricks"}} replace
setblock 2 -61 -19 create_contour:contour_slope[waterlogged=true]{Material:{Name:"minecraft:mossy_stone_bricks"}} replace
setblock 4 -61 -19 create_contour:contour_slab[waterlogged=true]{Material:{Name:"minecraft:mossy_stone_bricks"}} replace
setblock 6 -61 -19 create_contour:contour_sphere[waterlogged=true]{Material:{Name:"minecraft:mossy_stone_bricks"}} replace
setblock 8 -61 -19 create_contour:contour_dome[waterlogged=true]{Material:{Name:"minecraft:mossy_stone_bricks"}} replace
setblock 10 -61 -19 create_contour:contour_pillar[waterlogged=true]{Material:{Name:"minecraft:mossy_stone_bricks"}} replace
setblock 5 -59 -13 minecraft:barrier
tp @s 5.5 -58 -12.5 180 30
