# Changelog

All notable changes to Create: Contour will be documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [0.5.0-alpha+mc1.20.1] - 2026-12-21

First build for **Minecraft 1.20.1 Forge** (Forge 47.1.3 or newer, also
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
- Tested on a real dedicated server with Create 6.0.8 on Forge 47.1.3,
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
