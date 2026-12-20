function promo:clear
function promo:setup
fill -6 -61 -22 26 -46 -22 minecraft:light_gray_concrete
fill -6 -61 -21 26 -61 -6 minecraft:light_gray_concrete
setblock 0 -60 -20 create_contour:contour_door[facing=south,half=lower,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:spruce_planks"}} replace
setblock 12 -60 -20 create_contour:contour_door[facing=south,half=lower,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:spruce_planks"}} replace
setblock 0 -59 -20 create_contour:contour_door[facing=south,half=upper,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:spruce_planks"}} replace
setblock 12 -59 -20 create_contour:contour_door[facing=south,half=upper,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:spruce_planks"}} replace
setblock 3 -60 -20 create_contour:contour_sliding_door[facing=south,half=lower,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:birch_planks"}} replace
setblock 15 -60 -20 create_contour:contour_sliding_door[facing=south,half=lower,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:birch_planks"}} replace
setblock 3 -59 -20 create_contour:contour_sliding_door[facing=south,half=upper,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:birch_planks"}} replace
setblock 15 -59 -20 create_contour:contour_sliding_door[facing=south,half=upper,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:birch_planks"}} replace
setblock 6 -60 -20 create_contour:contour_folding_door[facing=south,half=lower,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 18 -60 -20 create_contour:contour_folding_door[facing=south,half=lower,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 6 -59 -20 create_contour:contour_folding_door[facing=south,half=upper,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 18 -59 -20 create_contour:contour_folding_door[facing=south,half=upper,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:cherry_planks"}} replace
setblock 9 -60 -20 create_contour:contour_iron_door[facing=south,half=lower,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 21 -60 -20 create_contour:contour_iron_door[facing=south,half=lower,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 9 -59 -20 create_contour:contour_iron_door[facing=south,half=upper,hinge=left,open=false,powered=false]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 21 -59 -20 create_contour:contour_iron_door[facing=south,half=upper,hinge=left,open=true,powered=false]{Material:{Name:"minecraft:cut_copper"}} replace
setblock 24 -60 -20 create_contour:contour_trapdoor[facing=south,half=bottom,open=false]{Material:{Name:"minecraft:dark_oak_planks"}} replace
setblock 11 -60 -9 minecraft:barrier
tp @s 11 -59.4 -8.5 180 0
