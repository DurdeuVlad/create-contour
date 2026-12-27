# Changelog

All notable changes to Create: Contour will be documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Changed

- New logo: the Contour Texture Gun loaded with copper, captured in the
  game, on a blue blueprint background.

## [1.1.3+mc1.20.1] - 2026-12-26

For **Minecraft 1.20.1 Forge** (Forge 47.1.10 or newer, also NeoForge 47.1
for 1.20.1) with **Create 6.0.8** and Java 17.

### Fixed

- Painted cogwheels take the light around them. They were always drawn at
  full brightness, so they glowed at night and in caves.
- The Contour Texture Gun always shows the loaded block in its tank. The
  glass could hide it from some angles.

## [1.1.2+mc1.20.1] - 2026-12-26

For **Minecraft 1.20.1 Forge** (Forge 47.1.10 or newer, also NeoForge 47.1
for 1.20.1) with **Create 6.0.8** and Java 17.

### Fixed

- An edit of `create_contour-server.toml` was undone if you stopped the
  server, or left the world, within about two seconds of saving the file.
  The edit now stays.
- If the file has a typing mistake that makes it unreadable, stopping the
  server still puts the last working settings back, so the server can
  start. Your text is now kept beside it as
  `create_contour-server-1.toml.bak`; before, it was gone.

## [1.1.1+mc1.20.1] - 2026-12-26

For **Minecraft 1.20.1 Forge** (Forge 47.1.10 or newer, also NeoForge 47.1
for 1.20.1) with **Create 6.0.8** and Java 17.

### Fixed

- A new world could start with a default instead of the value a modpack
  ships in `defaultconfigs/create_contour-server.toml`, if that file came
  from an older version of the mod. It was rare: 3 of 600 first starts in
  our test. Updating an existing world was not affected.

## [1.1.0+mc1.20.1] - 2026-12-26

For **Minecraft 1.20.1 Forge** (Forge 47.1.10 or newer, also NeoForge 47.1
for 1.20.1) with **Create 6.0.8** and Java 17.

Server owners and pack makers can now shape the mod without code. All
defaults play like 1.0.2, and existing config files keep their values.

### Added

- `/contour config`: list, get, set and reset every server setting, and add
  to or remove from lists, from chat, the console or a command block.
  Changes are saved and apply at once, also for players who are online.
- `shapes.disabled`: turn off single shapes, a tag of shapes, or all of
  them. For example ghost blocks and one-way windows on a PvP server.
- `paint.disabled`: block ids, tags or whole mods that can't be used as
  paint. The block tag `create_contour:unpaintable` still works.
- Contour Placer: turn it off, set its price in blanks and its speed, or
  stop it from taking shapes back. The Contour Texture Gun has an off
  switch too.
- Buttons and pressure plates: how long they stay pressed, and whether
  plates react to mobs and players, only players, or items too.
- Permission nodes `create_contour.config`, `create_contour.placer` and
  `create_contour.texture_gun` for mods such as LuckPerms.
- Your own looks in `create_contour-client.toml`: hide or recolour the
  placement preview, hide its arrow, hide the small icons on the tools,
  or stop textures from blending between neighbouring shapes.

### Changed

- The Schematicannon now skips shapes that wear a paint the server forbids,
  also when it is forbidden with the `create_contour:unpaintable` tag.

## [1.0.2+mc1.20.1] - 2026-12-22

For **Minecraft 1.20.1 Forge** (Forge 47.1.10 or newer, also NeoForge 47.1
for 1.20.1) with **Create 6.0.8** and Java 17.

### Fixed

- Bytes, panels, panes and boards can be placed into the free part of a
  shared block by aiming at the floor, wall or ceiling behind it. Before,
  nothing happened unless you aimed at a piece that was already there.
- Clicking the top of a low byte puts the next byte directly on it. It
  used to skip the free half and land in the block above.
- The placement preview shows the exact spot a piece takes in a shared
  block, and follows the crosshair with the Contour Placer too.
- Adding a piece to a shared block makes the placing sound, is refused
  where a player or mob stands, and asks land-claim mods first.

## [1.0.1+mc1.20.1] - 2026-12-22

The same release as 1.0.1 for Minecraft 1.21.1, for **Minecraft 1.20.1
Forge** (Forge 47.1.10 or newer, also NeoForge 47.1 for 1.20.1) with
**Create 6.0.8** and Java 17.

First stable release. Worlds from 0.4 and 0.5 load as they are.

### Added

- Contour Placer: the shape screen has a search box, a row of recently
  used shapes and a scroll bar. Pick block (middle click) with the placer
  in hand loads the shape you are looking at, in survival too.
- Stonecutter: any Contour piece can be cut into any other shape or back
  into a blank, one for one.
- Signs take dyes and glow ink, and pick a readable text colour for their
  paint until you dye them.
- Ponder: "Painting Contour shapes" on every shape and the texture gun,
  and "Shapes that share a block" on bytes, panels, panes, boards, layers
  and slices.
- Recipes unlock in the recipe book as you get andesite alloy and blanks.
- `copyClickedBlock` server config: switch off painting a new shape with
  the block it is placed against.
- Block tag `create_contour:unpaintable`: packs can list blocks that must
  not be used as paint.

### Changed

- Levers and buttons can be placed on floors and ceilings, and levers
  show which way they point.
- Fences, walls and panes connect by tag, so they meet other mods' fences,
  walls and gates. Vanilla fences still do not reach for a Contour gate.

### Fixed

- Every piece in a shared block is drawn. Only the first byte, panel or
  pane of a block was visible, and boards never showed their paint. The
  pieces and paint were always saved, so existing builds look right after
  updating.
- Schematicannon: paint and extra pieces are taken from your chests.
  Create 6.0.8 for 1.20.1 only charged for the bare shape, so breaking a
  printed build gave out its paint for free.
- Unpainted shapes show their frame texture instead of one flat colour.
- Turning and mirroring: every shape now turns its geometry with trains,
  bearings and schematics. Doors no longer swap hinges on each ride, and
  barrel vaults no longer take a quarter turn on a half turn.
- Placing and breaking gives back exactly what was spent, for every shape.
- Doors, trapdoors and gates make sounds again.
- Lamps and torches, and shapes painted with light blocks, give light.
- Levers and buttons power through the block they sit on, and fall when
  it goes.
- Fences, walls and gates can no longer be jumped over.
- Wall torches can be placed on walls.
- Ghost blocks, levers and ladders are no longer left behind or dropped
  by moving contraptions, and doors, trapdoors and levers can be used on
  a moving one.
- The placer and texture gun respect spawn protection, land claims and
  adventure mode. Adventure players can no longer repaint shapes by hand.
- Painted shapes show their paint in schematic previews and in Ponder,
  and the placer's Ponder scene shows text instead of translation keys.
- A client memory leak in painted cogwheels.

## [1.0.1] - 2026-12-22

### Fixed

- Every piece in a shared block is drawn. Only the first byte, panel or
  pane of a block was visible, and boards never showed their paint. The
  pieces and paint were always saved, so existing builds look right after
  updating.

## [1.0.0] - 2026-12-22

First stable release. Worlds from 0.4 and 0.5 load as they are.

### Added

- Contour Placer: the shape screen has a search box, a row of recently
  used shapes and a scroll bar. Pick block (middle click) with the placer
  in hand loads the shape you are looking at, in survival too.
- Stonecutter: any Contour piece can be cut into any other shape or back
  into a blank, one for one.
- Signs take dyes and glow ink, and pick a readable text colour for their
  paint until you dye them.
- Ponder: "Painting Contour shapes" on every shape and the texture gun,
  and "Shapes that share a block" on bytes, panels, panes, boards, layers
  and slices.
- Recipes unlock in the recipe book as you get andesite alloy and blanks.
- `copyClickedBlock` server config: switch off painting a new shape with
  the block it is placed against.
- Block tag `create_contour:unpaintable`: packs can list blocks that must
  not be used as paint.

### Changed

- Levers and buttons can be placed on floors and ceilings, and levers
  show which way they point.
- Fences, walls and panes connect by tag, so they meet other mods' fences,
  walls and gates. Vanilla fences still do not reach for a Contour gate.

### Fixed

- Turning and mirroring: every shape now turns its geometry with trains,
  bearings and schematics. Doors no longer swap hinges on each ride, and
  barrel vaults no longer take a quarter turn on a half turn.
- Placing and breaking gives back exactly what was spent, for every shape.
- Doors, trapdoors and gates make sounds again.
- Lamps and torches, and shapes painted with light blocks, give light.
- Levers and buttons power through the block they sit on, and fall when
  it goes.
- Fences, walls and gates can no longer be jumped over.
- Wall torches can be placed on walls.
- Ghost blocks, levers and ladders are no longer left behind or dropped
  by moving contraptions, and doors, trapdoors and levers can be used on
  a moving one.
- The placer and texture gun respect spawn protection, land claims and
  adventure mode. Adventure players can no longer repaint shapes by hand.
- Painted shapes show their paint in schematic previews and in Ponder,
  and the placer's Ponder scene shows text instead of translation keys.
- A client memory leak in painted cogwheels.

## [0.5.0-alpha+mc1.20.1] - 2026-12-21

First build for **Minecraft 1.20.1 Forge** (Forge 47.1.7 or newer, also
runs on NeoForge 47.1 for 1.20.1), with **Create 6.0.8** and Java 17.

Same content as 0.5.0-alpha for 1.21.1: all 114 shape blocks, the Contour
Placer and the Contour Texture Gun, paint billing and refunds, wrench
cycling, layer stacking, paired doors, Create schematics and contraption
support.

Notes for this line:

- Shape payloads and tool settings are stored in the item's NBT tag
  (`contour_material`, `contour_paid`, ...) instead of 1.21's
  `minecraft:custom_data` component. Worlds do not move between the two
  Minecraft versions, so this only matters to datapack and command users.
- Recipes use the 1.20.1 tag `forge:glass/colorless` for glass shapes.
- Tested on a real dedicated server with Create 6.0.8 on Forge 47.1.7,
  the latest recommended Forge 47.4 and NeoForge 47.1.106, plus the full
  GameTest suite (181 tests).

## [0.5.0-alpha] - 2026-12-21

### Added

- Contour Texture Gun (`contour_texture_gun`, issue #36): sneak+right-click
  a block to load it as paint (a painted shape loads its material),
  right-click a shape to paint it through the normal paint rules (one
  item per unit in survival, old paint refunded), left-click to strip a
  shape back to neutral and refund its paid material. An empty gun
  strips on right-click too; sneak+right-click the air empties it. Works
  per occupant on bytes, panels, panes and boards, and on doors.
  Craftable by hand and with the mechanical crafter.
- Slot icons: the placer shows its selected shape and the texture gun
  its loaded paint in the corner of the inventory slot.

### Changed

- Contour Placer remade with a new original model in Create's tool
  style: brass receiver, andesite plates, an accelerator cog that spins
  and bursts on each shot, a glowing stair-stencil muzzle die, a blank
  hopper and status lamps. The shape icon now sits on the rear screen.

### Fixed

- Doors and trapdoors no longer slam shut on any neighbor update: they
  follow vanilla redstone rules and only move when their power changes
  (PR #35). Clicking a door or trapdoor while holding the block it is
  painted with now toggles it instead of doing nothing. Trapdoors gain
  a POWERED blockstate property.

## [0.1.0-alpha] - 2026-11-06

First public alpha. Private prototype; play-testing and API feedback welcome -
recipes, ledger rules, and shape set may still change.

### Added

- 106 paintable Contour shapes across architectural, railway, and utility
  families: slabs/vertical slabs/stairs, fences, walls, panes, panels,
  doors/trapdoors, ladders, layers/slices, bytes, ghosts, mouldings,
  arches/vaults, roof forms, columns/capitals, windows (lancet, oculus,
  arrow slit, awning, mullion), train pieces (buffer, smokestack,
  semaphore, pilot), and utility forms (beam, vertical step, half panel,
  flat pane, i-beam, cog, wheel, lamp, lever, button, pressure plate,
  sign, torch, lattice, scaffold, tube/pipe forms, and more).
- Material-copying: right-click a Contour shape with a solid block to
  copy its appearance; wrench cycles orientation/family; sneak-wrench
  picks the block up.
- Blank-item economy (ADR-014): shape items are always unpainted;
  breaking, wrenching, or swooping returns the blank shape item(s) plus
  the copied material. Multi-unit hosts refund per unit.
- Contour Placer (`contour_placer`): places any catalog shape from
  `contour_blank` feedstock. Sneak+right-click opens the rear-screen
  selector, left-click places, right-click swoops a shape back into
  feedstock + material. Craftable manually and via mechanical crafting.
- Contour Codex: in-game shape catalog/selector for the full registry.
- Original Ponder tutorial scene for the placer (Create's ponder engine,
  registers on the placer and blank items).
- Create schematic compatibility: SafeNBT keeps material/orientation
  with the printed-ledger rule (paid credit mirrors what the checklist
  charges); material requirements union correctly with host items.
- Contour block entity: owned material/paid-ledger fields, schema
  versioning, frozen unknown-future-version projection, canonical
  orientation, transform support for rotation/mirror (trains,
  contraptions, schematics).
- Full recipe coverage (manual + Create mechanical crafting), creative
  tab, loot tables, waterlogging on every shape.

### Fixed

- Placement merge/sneak placement resolves the clicked Contour block's
  material correctly during context construction.
- Schematic checklist for multi-unit hosts (double slab) no longer
  under- or over-charges shape items.

### Verification

- 136/136 required GameTests pass (`.cache/gt_wave49.log`).
- 309,575/0 client render-smoke assertions across all blockstates,
  materials, item models, and grid masks (`.cache/client_qa89.log`).
- Ponder scenes register cleanly in-client.

## [Unreleased]

### Added (prototype - private, NOT for installation)

- First three shape families (slab, vertical slab, stairs) with owned
  block entity (material, paid-ledger, canonical orientation, frozen
  future-version projection), reservation-based placement accounting,
  sneak sample/paint, wrench cycle/pickup, ledger-split drops.
- Client render pipeline: `ContourModel` (extends Create CopycatModel)
  wraps every blockstate + inventory model; 2x2x2 occupancy-grid quad
  emission (`ShapeQuads`); owned `refreshMaterialAppearance` seam for
  aux light + live remesh; item binding through `applyTransform` +
  render passes/types; CTM UV-shift handling; block/item colors;
  opt-in `create_contour.renderSmoke` runtime assertions.
- Verification: 23/23 GameTests (current log indexed in
  `docs/evidence/manifest.md`), 4292/4292
  client smoke (`runclient-qa-leaf.log`), earlier native live-paint screenshots
  (slab/vertical/stairs stone->glow), both build profiles green with
  persisted logs and own-jar inventories.
- Registrate pin settled to `+67` (recorded deviation: official Create
  6.0.8 declares +67, not the originally requested +62).

### Fixed

- Creative placement no longer copies an unconsumed prepaid frame's credit.
- Unsupported stored materials fall back to neutral before material billing.
- Explicit missing/invalid stored material cannot retarget stale credit to
  the offhand or looked-at material.
- Slab merges preserve pre-placement credit rather than trusting vanilla
  Ctrl+pick block-entity data imported during placement. Fresh neutral
  placements explicitly commit zero credit.
- These regressions were reproduced before correction; current development
  verification is recorded in `docs/evidence/Accounting-Regression-Assessment.md`.

### Added

- Noncolliding visual-source regression: registered torch eligibility and
  paid survival paint on all three hosts; empty-outline sources stay rejected.
- Corrected material validation to use selection outline, not collision.
  Pack leaf rejection was observed before correction; fixed-jar runtime
  re-verification is pending, not a strict pack compatibility pass.

- ModDevGradle bootstrap (historical foundation of the prototype above):
  Gradle 8.14.6 wrapper (checksum-pinned), Java 21 toolchain,
  `compatProfile` guard with `pack` (default; Create 6.0.10-280 /
  NeoForge 21.1.248) and `legacy` (Create 6.0.8-168 / NeoForge 21.1.213)
  profiles, minimal dependencies (Create transitive-off, JEI
  compile-time-only), `@Mod` entrypoint `net.createcontour.CreateContour`,
  own `neoforge.mods.toml` and MIT license resources.
- Planning documentation set: Business, Decision (ADRs), Milestones,
  Architecture, Testing, Research documents.
- Compatibility record for the Rustic Craft 2 pack profile snapshot.
- Local issue drafts 01-13 covering build foundation, legal/asset provenance,
  versioned block entity foundation, the first three shapes (slab, vertical
  slab, stairs), material/shape workflows, contraption/schematic fidelity,
  the Rustic Craft 2 pack compatibility proof, the expansion proof gate,
  expansion to ten shapes, discoverability, and later shape families.

### Status

- Bootstrap stage: pack profile builds and dev-server smoke verified;
  legacy profile builds with the +67 Registrate deviation. No shapes, no
  gameplay code, no in-game proof yet.
