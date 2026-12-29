---
title: Modpacks and datapacks
description: Ship your own settings, change recipes, and forbid paints with a tag.
keywords: [modpack, kubejs, datapack, tag, recipe, defaultconfigs]
---
## Ship your settings

| Minecraft | Put your file here |
|---|---|
| 1.21.1 | `config/create_contour-server.toml` |
| 1.20.1 | `defaultconfigs/create_contour-server.toml`. New worlds start with it. |

Set everything with [`/contour config`](../servers/commands.md) in a test world and copy the file.

## Recipes

Datapacks and KubeJS can change all recipes. They lie under `create_contour:`, for example `create_contour:contour_blank`. The ones for the stonecutter start with `create_contour:stonecutting/`, the ones for Mechanical Crafters with `create_contour:mechanical_crafting/`.

If the blank costs more, every shape costs more.

## Tags

| Tag | What it is for |
|---|---|
| Block tag `create_contour:unpaintable` | Blocks in it can't be paint. It does the same as [`paint.disabled`](settings.md#paintdisabled). |
| Item tag `create_contour:contour_pieces` | Every shape. Useful for recipes and quests. |

## Texts

A resource pack can change all texts.

## May I put Contour into my modpack?

Yes. The mod has the MIT licence.
