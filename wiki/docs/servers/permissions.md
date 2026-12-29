---
title: Permissions
description: Three permissions, for LuckPerms and similar mods.
keywords: [luckperms, permission nodes, ranks, groups]
---
| Permission | Allows | Without a permission mod |
|---|---|---|
| `create_contour.config` | `/contour config` | Operators, level 2 and higher |
| `create_contour.placer` | The [Contour Placer](../start/placer.md) | Everyone |
| `create_contour.texture_gun` | The [Texture Gun](../start/gun.md) | Everyone |

## With LuckPerms

Nobody may use the Contour Placer, except the group `builder`:

```
/lp group default permission set create_contour.placer false
/lp group builder permission set create_contour.placer true
```

A player without the permission reads "Contour Placer is turned off here". Shapes can still be placed and painted by hand.

!!! warning "Not LuckPerms 5.4.140 on Minecraft 1.21.1"
    That version of LuckPerms refuses every player who joins a NeoForge 1.21.1 server, with or without Contour. Version 5.4.150 works.
