---
title: Preview, icons and shaders
description: What each player can change for themselves, and which shaders were tried.
keywords: [client, colour, color, iris, sodium, shader, complementary, bsl, hud, resource pack]
---
## Your own settings

They are in `config/create_contour-client.toml`, and behind the **Config** button in the list of mods. They change nothing for other players.

{{ looks() }}

## Shaders

Contour {{ version() }} was tried on Minecraft 1.21.1 with Sodium 0.8.13, Iris 1.8.14-beta.1 and these shader packs:

- Complementary Reimagined r5.10.1
- BSL 10.1.10
- MakeUp Ultra Fast 9.6b

All shapes, the two tools and the preview look right in the three packs. Two things come from the shaders and not from Contour:

- The blue preview can turn grey or white. Choose [another colour](#placementpreviewfillcolor) if you don't see it well.
- Cogwheels that turn cast no shadow with Iris alone, Create's own ones neither. They do with the mod Colorwheel.
