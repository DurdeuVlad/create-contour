![Create: Contour](https://media.forgecdn.net/attachments/2459/881/contour-banner-1-0-png.png)

**One block per shape. Every material in your pack.** Contour adds 117 shape blocks to Create, from stairs and vertical slabs to arches, domes, cornices and gothic windows. Place a shape, paint it with any full block, and it looks and collides like that block.

## Why it belongs in your pack

*   **117 shapes, no registry bloat.** Each shape is one block that takes its look from the block you paint it with. Your players get stairs, slopes and arches in every stone, wood and metal from every mod in the pack, without thousands of extra block IDs.
*   **Built on Create's own copycat system.** Shapes ride on contraptions and trains, the Create wrench rotates them, and Create schematics list the materials a build needs.
*   **Works with other mods' blocks.** Any full cube block can be the paint, vanilla or modded. Blocks that cannot be used, such as ones with block entities, are refused without eating the item.
*   **Nothing lost, nothing duplicated.** Breaking a painted shape gives back the blank shape and the material. Material credit survives saving, loading and schematics.
*   **Tested the way servers run it.** Dedicated server, two players at once, up to 198 mods beside it, and long memory runs. Worlds from 0.5 open unchanged.
*   **Yours to tune, without code.** Turn off single shapes, paints or tools, set the price of placing and painting, and change redstone timing. In a config file or with `/contour config` while the server runs. Recipes are plain datapack recipes.
*   **MIT licensed.** Put it in any modpack, public or private.

## Features

*   **Place blank, paint after.** Shapes start blank. Use any full block on one to paint it.
*   **Cut any shape from any shape.** A stonecutter turns a blank into every shape and back, one for one.
*   **The Contour Placer.** A place gun for shapes. Sneak and right-click to search for a shape, or pick-block one you see. Left-click to place, right-click to swoop a placed shape back into blank ammo and refund its material.
*   **The Contour Texture Gun.** Sneak and right-click any block to load it as paint, right-click a shape to paint it, left-click to strip a shape back to blank and get its material refunded. Works on doors, panels and panes too.
*   **Shapes share a block.** Bytes, panels, panes and boards fit together in one block, each with its own paint.
*   **Layers stack like snow.** Layers, half-layers and slices grow one step per click when the material matches.
*   **Everything waterlogs.** Build piers, fountains and flooded ruins without air pockets.
*   **Any orientation.** The wrench cycles a placed shape through every facing and half.
*   **Painted cogwheels that turn.** The Contour Cogwheel is a real Create small cogwheel. Paint it any material and it still meshes, drives shafts and spins.

## Create integration

*   Shapes ride on contraptions and come back exactly as they were. Doors, trapdoors and levers still work while moving.
*   Create schematics list the materials each shape needs, and paid material credit is kept when a schematic is saved and loaded.
*   Every shape has a mechanical crafting recipe.
*   Ponder tutorials for painting, the placer and shapes that share a block.

## Every shape (117)

Arc Wall, Arch, Arrow Slit, Awning, Baluster, Balustrade, Barrel Vault, Beam, Board, Bollard, Bracket, Buffer, Bullnose, Button, Buttress, Byte, Byte Panel, Capital, Catwalk, Chain, Chimney, Coffer, Cone, Coping, Corner Slice, Corner Slope, Cornice, Crenellation, Cross, Cylinder, Dentil, Dome, Door, Elbow, Fence, Fence Gate, Finial, Flange, Flat Pane, Flying Buttress, Folding Door, Frame, Ghost, Gothic Arch, Gutter, Half Layer, Half Panel, Half Slope, Half Timber, Handrail, I-Beam, Inner Slope, Iron Door, Iron Trapdoor, Keystone, Ladder, Lamp, Lancet, Lattice, Layers, Lever, Louver, Mullion, Newel, Notch, Oculus, Ogee, One-Way Glass, Palisade, Pane, Panel, Pedestal, Pediment, Pilaster, Pillar, Pilot, Pipe Cap, Portcullis, Post, Pressure Plate, Pyramid, Quarter Round, Quoin, Ridge, Rod, Rosette, Round Corner, Scaffold, Scotia, Semaphore, Sign, Sill, Slab, Slice, Sliding Door, Slope, Slope Layer, Smokestack, Spandrel, Sphere, Stair Corner, Stairs, Tee, Torch, Torus, Trapdoor, Trim, Truss, Tube, Valley, Vertical Slab, Vertical Stairs, Vertical Step, Wall and Wheel. Plus the decorative Cog and the working Contour Cogwheel.

## For server owners and pack makers

Everything below works from the config file, or live from chat, the console or a command block. Changes are saved and apply at once. The defaults play like before.

*   **Ban shapes.** `/contour config add shapes.disabled contour_ghost` turns off walk-through blocks. Useful on PvP servers, together with `contour_one_way`. Accepts ids, block tags and `*`.
*   **Ban paints.** `/contour config add paint.disabled minecraft:bedrock`. Accepts ids, block tags, `modid:*` and `*`.
*   **Tools.** Turn the Contour Placer or the Texture Gun off, set the placer's price in blanks and its speed, or stop it from taking shapes back.
*   **Costs and looks.** `consumeMaterial`, `copyClickedBlock` and `rotateTextures`.
*   **Redstone.** How long buttons and pressure plates stay pressed, and whether plates react to mobs, players or items.
*   **Permissions.** `create_contour.config`, `create_contour.placer` and `create_contour.texture_gun`, for mods such as LuckPerms.

`/contour config` lists every setting and marks what you changed. The file is `create_contour-server.toml`: in the `config` folder on Minecraft 1.21.1, in the world's `serverconfig` folder on 1.20.1. Packs ship it in `config` on 1.21.1 and in `defaultconfigs` on 1.20.1.

Players can recolour or hide the placement preview in `config/create_contour-client.toml`.

## Requirements

*   Minecraft 1.21.1: NeoForge 21.1.x, Create 6.0.x, Java 21.
*   Minecraft 1.20.1: Forge 47.1.10 or newer (NeoForge 47.1 also works), Create 6.0.8, Java 17. Download the file marked "1.20.1 Forge".
*   Install on both the client and the server.

## Status

Stable on both versions. All in-game tests pass, among them a real train ride and a real schematicannon print with every shape. Looks the same with Sodium and Iris, or Embeddium and Oculus, installed. Tried with the shader packs Complementary Reimagined, BSL and MakeUp Ultra Fast on 1.21.1.

Source: [GitHub](https://github.com/DurdeuVlad/create-contour) · Issues: [GitHub issues](https://github.com/DurdeuVlad/create-contour/issues)

***

Found a bug, or have an idea for this mod? Tell us in the [Dwurdy Workshop Discord](https://discord.gg/JEEffxDDMW), where we maintain it. Developers, testers, 3D modellers and 2D artists are welcome, and any help is appreciated.

We also maintain: [Dawnmine](https://www.curseforge.com/minecraft/mc-mods/dawnmine), [Dungeon World](https://www.curseforge.com/minecraft/mc-mods/dungeon-world), [Dwurdy Sharks](https://www.curseforge.com/minecraft/mc-mods/dwurdy-sharks), [Gatehouse](https://www.curseforge.com/minecraft/mc-mods/gatehouse), [HeapHammer](https://www.curseforge.com/minecraft/mc-mods/heaphammer), [ItemGraph](https://www.curseforge.com/minecraft/mc-mods/itemgraph), [Lifepath](https://www.curseforge.com/minecraft/mc-mods/lifepath), [Straja](https://www.curseforge.com/minecraft/mc-mods/straja), [StoryNPCs](https://www.curseforge.com/minecraft/mc-mods/storynpcs).
