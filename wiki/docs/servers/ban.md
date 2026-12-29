---
title: Forbid shapes and paints
description: For PvP servers, for balance, or to keep a build style.
keywords: [ban, disable, blacklist, pvp, ghost, one-way, xray, bedrock, protect]
---
## Two shapes to look at first

{{ see("ghost", "one_way") }}

- **Ghost:** looks like a full block, and players walk through it. That is a hidden door into every base.
- **One-Way Glass:** players look out, and nobody looks in.

<div class="pair" markdown="1">

{{ picture("ghost", "Ghost: a player steps out of a wall of two ghost blocks.", "A player comes out of a stone wall that looks solid") }}

{{ picture("one-way", "One-Way Glass from inside: you see the street, the street does not see you.", "From a dim room with a lantern you look out at a player on a village street") }}

</div>

This forbids both:

{{ chat("/contour config add shapes.disabled contour_ghost", "/contour config add shapes.disabled contour_one_way") }}

## What a forbidden shape does

Nobody can place it: not by hand, not with the Contour Placer, not with a Deployer, the wrench or the Schematicannon. The player reads "Contour Ghost can't be placed here", and nothing is used up.

Shapes that already stand stay, and players can break them.

## Forbid a paint

{{ chat("/contour config add paint.disabled minecraft:bedrock", "/contour config add paint.disabled #c:ores") }}

Now nobody can build a wall that looks like bedrock or a fake diamond ore. Shapes that already have this paint keep it.

Think of `minecraft:obsidian` too, if TNT matters on your server: a shape painted with obsidian [resists explosions](../start/paint.md#what-a-shape-takes-from-its-paint).

## What you can write into the lists

| Entry | Means | Shapes | Paints |
|---|---|---|---|
| `contour_ghost` | One block. The mod's name in front can be left out for shapes. | Yes | Yes |
| `minecraft:bedrock` | One block of Minecraft or of a mod. | | Yes |
| `#c:ores` | All blocks with this tag. | Yes | Yes |
| `create:*` | All blocks of one mod. | | Yes |
| `*` | Everything. | Yes | Yes |

`/contour config add paint.disabled *` allows only plain shapes, without any paint.
