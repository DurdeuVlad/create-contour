function promo:clear
function promo:setup
setblock 0 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 0 -60 -20 create_contour:contour_pillar[axis=y]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 0 -59 -20 create_contour:contour_pillar[axis=y]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 0 -58 -20 create_contour:contour_pillar[axis=y]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 1 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 2 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 3 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 4 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 5 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 6 -61 -20 create_contour:contour_slab[type=top]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 6 -60 -20 create_contour:contour_pillar[axis=y]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 6 -59 -20 create_contour:contour_pillar[axis=y]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 6 -58 -20 create_contour:contour_pillar[axis=y]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 1 -58 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"minecraft:polished_andesite"}} replace
setblock 2 -58 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"minecraft:polished_andesite"}} replace
clear @s
give @s create_contour:contour_placer 1
item replace entity @s hotbar.1 with minecraft:polished_andesite 64
item replace entity @s hotbar.2 with minecraft:cut_copper 64
item replace entity @s hotbar.3 with minecraft:oak_planks 64
tp @s 4.5 -60 -16.5 facing 4.0 -58.0 -20.5
