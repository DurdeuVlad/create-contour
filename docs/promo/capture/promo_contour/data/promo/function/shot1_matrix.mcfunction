function promo:clear
function promo:setup
setblock 0 -60 -20 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 0 -58 -20 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"create:brass_casing"}} replace
setblock 0 -56 -20 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 0 -54 -20 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 0 -52 -20 create_contour:contour_stairs[facing=north,half=bottom,shape=straight]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 2 -60 -20 create_contour:contour_slope[facing=north,half=bottom]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 2 -58 -20 create_contour:contour_slope[facing=north,half=bottom]{Material:{Name:"create:brass_casing"}} replace
setblock 2 -56 -20 create_contour:contour_slope[facing=north,half=bottom]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 2 -54 -20 create_contour:contour_slope[facing=north,half=bottom]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 2 -52 -20 create_contour:contour_slope[facing=north,half=bottom]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 4 -60 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 4 -58 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"create:brass_casing"}} replace
setblock 4 -56 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 4 -54 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 4 -52 -20 create_contour:contour_gothic_arch[axis=x]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 6 -60 -20 create_contour:contour_sphere{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 6 -58 -20 create_contour:contour_sphere{Material:{Name:"create:brass_casing"}} replace
setblock 6 -56 -20 create_contour:contour_sphere{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 6 -54 -20 create_contour:contour_sphere{Material:{Name:"minecraft:cut_copper"}} replace
setblock 6 -52 -20 create_contour:contour_sphere{Material:{Name:"minecraft:oak_planks"}} replace
setblock 8 -60 -20 create_contour:contour_cylinder[axis=z]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 8 -58 -20 create_contour:contour_cylinder[axis=z]{Material:{Name:"create:brass_casing"}} replace
setblock 8 -56 -20 create_contour:contour_cylinder[axis=z]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 8 -54 -20 create_contour:contour_cylinder[axis=z]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 8 -52 -20 create_contour:contour_cylinder[axis=z]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 10 -60 -20 create_contour:contour_dome[facing=down]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 10 -58 -20 create_contour:contour_dome[facing=down]{Material:{Name:"create:brass_casing"}} replace
setblock 10 -56 -20 create_contour:contour_dome[facing=down]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 10 -54 -20 create_contour:contour_dome[facing=down]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 10 -52 -20 create_contour:contour_dome[facing=down]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 12 -60 -20 create_contour:contour_cone[facing=up]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 12 -58 -20 create_contour:contour_cone[facing=up]{Material:{Name:"create:brass_casing"}} replace
setblock 12 -56 -20 create_contour:contour_cone[facing=up]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 12 -54 -20 create_contour:contour_cone[facing=up]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 12 -52 -20 create_contour:contour_cone[facing=up]{Material:{Name:"minecraft:oak_planks"}} replace
setblock 14 -60 -20 create_contour:contour_torus[axis=z]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 14 -58 -20 create_contour:contour_torus[axis=z]{Material:{Name:"create:brass_casing"}} replace
setblock 14 -56 -20 create_contour:contour_torus[axis=z]{Material:{Name:"minecraft:deepslate_tiles"}} replace
setblock 14 -54 -20 create_contour:contour_torus[axis=z]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 14 -52 -20 create_contour:contour_torus[axis=z]{Material:{Name:"minecraft:oak_planks"}} replace
fill -8 -61 -22 22 -46 -22 minecraft:light_gray_concrete
fill -8 -61 -21 22 -61 -8 minecraft:light_gray_concrete
setblock 7 -58 -11 minecraft:barrier
tp @s 7.5 -57 -10.5 180 0
