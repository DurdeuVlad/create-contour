# Create: Contour

![Create: Contour banner](docs/media/contour-banner.png)

A Create addon for Minecraft 1.20.1 (Forge) and 1.21.1 (NeoForge) that
gives builders **117 Create-native
shape blocks** which copy the material of any block you paint them with -
slabs, stairs, panels, slopes, doors, catwalks and many more - so trains,
contraptions and builds can take any shape in any material.

- **Any block, any shape** - paint a Contour form with a neighboring block's
  material; the shape renders, collides and stacks in that material.
- **Contour Placer** - a tool that places blank shapes as ammunition:
  search for a shape on its screen or pick-block a placed one, left-click
  to place, right-click to swoop a placed shape back into blank ammo and
  refund its material.
- **Contour Texture Gun** - repaint without breaking anything:
  sneak+right-click any block to load it as paint, right-click a shape to
  paint it, left-click to strip the paint off and get the material back.
- **Real builder QoL** - wrench orientation cycling, snow-style stacking for
  layers/half-layers/slices, waterlogging, paint-mismatch merge rules, and
  paired doors (normal, iron/redstone-only, sliding, folding).
- **Shapes that share a block** - bytes, panels, panes and boards fit
  together in one block, each piece with its own paint.
- **Create-integrated** - rides on contraptions and trains, and Create
  schematics list the materials a build needs.

## Requirements

This is the **1.20.1 branch** (`ver/1.20.1`). The 1.21.1 NeoForge line
lives on `main`. Both lines have the same blocks, tools and save format.

| Minecraft | Loader | Java | Create | Branch | Release tags |
|---|---|---|---|---|---|
| **1.20.1** | Forge **47.1.10+** (also runs on NeoForge 47.1) | **17** | **6.0.8** | `ver/1.20.1` | `v<version>-mc1.20.1` |
| 1.21.1 | NeoForge 21.1.x | 21 | 6.0.x | `main` | `v<version>` |

[Create](https://github.com/Creators-of-Create/Create) bundles Flywheel and
Ponder; nothing else is needed.

## Install

1. Grab `create_contour-1.20.1-<version>.jar` (1.20.1 Forge) or
   `create_contour-<version>.jar` (1.21.1 NeoForge) from
   [Releases](https://github.com/DurdeuVlad/create-contour/releases) and
   verify the `.sha256` against the checksums attached there.
2. Drop it into `mods/` alongside Create.

## In-game quick start

1. Craft **Contour Blanks** from andesite alloy. Cut them into any shape
   in a stonecutter, or load them into the Contour Placer.
2. Place a shape, then right-click it with any full block to paint it.
3. The wrench turns a shape; sneak with it to pick the shape up. Breaking
   a shape returns the blank shape **plus** the material used.
4. Hold W on any Contour item for the Ponder tutorials.

## For server owners and pack makers

Rules live in `<world>/serverconfig/create_contour-server.toml`, one file
per world. A pack ships `defaultconfigs/create_contour-server.toml`, which
Forge copies into every new world.
Everything can also be changed while the server runs, from chat, the
console or a command block. Changes are saved and apply at once, for
players who are online too. The defaults play like 1.0.

| Setting | Default | What it does |
|---|---|---|
| `consumeMaterial` | `true` | Painting uses up a block in survival. |
| `rotateTextures` | `true` | Paint turns with contraptions and schematics. |
| `copyClickedBlock` | `true` | New shapes take the look of the block they are placed against. |
| `placer.enabled` | `true` | Turns the Contour Placer on or off. |
| `placer.blanksPerShape` | `1` | Blanks the placer uses per shape, 0 to 64. |
| `placer.placeDelayTicks` | `4` | Ticks between two placements while the button is held, 1 to 200. |
| `placer.reclaimShapes` | `true` | Right-click with the placer takes a shape back. |
| `textureGun.enabled` | `true` | Turns the Contour Texture Gun on or off. |
| `shapes.disabled` | `[]` | Shapes nobody can place: ids, block `#tags`, or `*`. |
| `paint.disabled` | `[]` | Blocks nobody can paint with: ids, block `#tags`, `modid:*`, or `*`. |
| `redstone.buttonPressTicks` | `20` | How long a button stays pressed, 1 to 1200. |
| `redstone.pressurePlateTicks` | `20` | How long a pressure plate stays pressed, 1 to 1200. |
| `redstone.pressurePlateTrigger` | `LIVING` | `LIVING`, `PLAYERS` or `EVERYTHING` (items too). |

```
/contour config                                   list everything, changes marked
/contour config get placer.enabled
/contour config set placer.blanksPerShape 2
/contour config reset placer.blanksPerShape
/contour config add shapes.disabled contour_ghost
/contour config remove shapes.disabled contour_ghost
```

For a PvP server, `contour_ghost` (walk-through blocks) and
`contour_one_way` (one-way windows) are the shapes to look at first. A
disabled shape can't be placed by hand, by the placer, by a Deployer, by
the wrench or by the Schematicannon. Shapes that already stand stay.

Permission nodes for mods such as LuckPerms: `create_contour.config` (the
command, operators level 2 by default), `create_contour.placer` and
`create_contour.texture_gun` (the tools, everyone by default).

Datapacks: the block tag `create_contour:unpaintable` forbids paints like
`paint.disabled` does, the item tag `create_contour:contour_pieces` lists
every piece, and every recipe is a normal recipe. Texts can be reworded
with a resource pack. Create is the only required mod.

Players choose their own looks in `config/create_contour-client.toml`:
`placementPreview` (`enabled`, `showArrow`, `fillColor`,
`fillOpacityPercent`, `outlineOpacityPercent`) and `looks` (`toolIcons`,
`blendEdges`).

## Evidence

What was run for 1.0.0, with commands and results, is in
[docs/Testing.md](docs/Testing.md): the GameTest suite, every shape on a
real mechanical bearing, a dedicated server alone and beside 50 popular
mods, two clients on one server, and HeapHammer memory runs.

## Project docs

- `docs/Business.md` / `docs/Decision.md` - product contract and ADRs
- `docs/Architecture.md` / `docs/Testing.md` - internals and evidence model
- `docs/Continuation.md` - edge-profile vocabulary + per-family mate tables (ADR-017)
- `docs/issues/` - per-issue contracts with acceptance criteria
- `docs/publishing/curseforge-page.md` - CurseForge publishing package

## Contributing & license

Contributions welcome - see [CONTRIBUTING.md](CONTRIBUTING.md) (note the
clean-room rule: no code or assets may be taken from competitor mods).
Security reports: [SECURITY.md](SECURITY.md).

Licensed **MIT** ([LICENSE](LICENSE)), copyright (c) 2026 DurdeuVlad and
Create: Contour contributors. Built on
[Create](https://github.com/Creators-of-Create/Create) by the Create team:
Create's code is MIT-licensed; Create's art assets are All Rights Reserved
and are **not** reused here - all Contour textures and models are original.
Not affiliated with, endorsed by, or sponsored by the Create team, CurseForge
or Modrinth.
