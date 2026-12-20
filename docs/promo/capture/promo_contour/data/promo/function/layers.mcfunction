function promo:clear
function promo:setup
fill -6 -61 -22 26 -46 -22 minecraft:light_gray_concrete
fill -6 -61 -21 26 -61 -6 minecraft:light_gray_concrete
setblock 0 -60 -20 create_contour:contour_layers[layers=1]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 0 -57 -20 create_contour:contour_half_layer[layers=1]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 2 -60 -20 create_contour:contour_layers[layers=2]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 2 -57 -20 create_contour:contour_half_layer[layers=2]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 4 -60 -20 create_contour:contour_layers[layers=3]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 4 -57 -20 create_contour:contour_half_layer[layers=3]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 6 -60 -20 create_contour:contour_layers[layers=4]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 6 -57 -20 create_contour:contour_half_layer[layers=4]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 8 -60 -20 create_contour:contour_layers[layers=5]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 8 -57 -20 create_contour:contour_half_layer[layers=5]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 10 -60 -20 create_contour:contour_layers[layers=6]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 10 -57 -20 create_contour:contour_half_layer[layers=6]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 12 -60 -20 create_contour:contour_layers[layers=7]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 12 -57 -20 create_contour:contour_half_layer[layers=7]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 14 -60 -20 create_contour:contour_layers[layers=8]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 14 -57 -20 create_contour:contour_half_layer[layers=8]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 7 -60 -11 minecraft:barrier
tp @s 7.5 -59.5 -10.5 180 -8
