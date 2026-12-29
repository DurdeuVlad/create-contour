---
title: Contour Placer
description: One tool that places all 117 shapes from a stack of blanks.
keywords: [gun, tool, blanks, search shapes, picker]
---
{{ shot("10-placer", "The Contour Placer shows the shape before you place it.", "The Contour Placer in the hand with a blue preview") }}

With the placer you don't carry a slot for each shape. You carry Contour Blanks, and choose the shape on its screen.

| You do this | It does this |
|---|---|
| Left-click | Places the chosen shape. It uses up 1 blank. Hold the button to go on. |
| Right-click a shape | Takes it back: a blank and its paint. |
| Sneak and right-click | Opens the list of shapes. |
| Pick block (middle mouse button) on a shape | Chooses that shape. |

## The list of shapes

{{ shot("11-picker", "Type a part of the name, or take one of the shapes you used before.", "The screen of the Contour Placer with a search field and all shapes") }}

A new placer starts with the slab.

## Painted from the start

Hold a block in your other hand and each shape comes out in that paint. Hold a loaded [Texture Gun](gun.md) there and it takes the paint of the gun. The blocks come out of your inventory.

## It does not place anything

- **"No Contour Blanks left to place".** The placer needs blanks. Finished shapes in your inventory do not count. [Cut them back](craft.md#one-shape-into-another) in a stonecutter.
- **"Contour Placer is turned off here".** The [server settings](../servers/settings.md#placerenabled) or a [permission](../servers/permissions.md) say so.
- **"Contour Ghost can't be placed here".** This one shape is [forbidden](../servers/ban.md) on the server.

<div class="recipes">
{{ recipe("placer") }}
</div>
