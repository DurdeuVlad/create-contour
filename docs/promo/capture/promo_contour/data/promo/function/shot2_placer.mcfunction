function promo:clear
function promo:setup
fill -6 -61 -21 14 -50 -21 minecraft:light_gray_concrete
fill -6 -61 -20 14 -61 -12 minecraft:light_gray_concrete
fill 0 -60 -18 8 -60 -18 minecraft:polished_andesite
setblock 0 -59 -18 create_contour:contour_slope[facing=south,half=bottom]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 1 -59 -18 create_contour:contour_slope[facing=south,half=bottom]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 2 -59 -18 create_contour:contour_slope[facing=south,half=bottom]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 3 -59 -18 create_contour:contour_slope[facing=south,half=bottom]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 4 -59 -18 create_contour:contour_slope[facing=south,half=bottom]{Material:{Name:"minecraft:cut_copper"}} replace
clear @s
give @s create_contour:contour_placer 1
item replace entity @s hotbar.1 with minecraft:cut_copper 64
item replace entity @s hotbar.2 with minecraft:polished_andesite 64
item replace entity @s hotbar.3 with minecraft:oak_planks 64
tp @s 4.5 -60 -14.5 -163.6 10
