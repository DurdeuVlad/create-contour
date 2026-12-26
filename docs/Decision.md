# Decisions - Create: Contour

Durable architecture/product decision records. Dates are decision dates, not
schedules. All issue-level priorities and dates remain proposed/unscheduled
until the owner approves them.

## ADR-001: Name and mod id

- Status: accepted (bounded). Date: 2026-11-02.
- Context: the project needs a display name and mod id. Name research on
  2026-11-02 found no exact "Create: Contour" / `create_contour` /
  `create-contour` addon on checked surfaces, but the bare name `contour` is
  taken on Modrinth by an unrelated mod
  (<https://modrinth.com/mod/contour>, "Lights on! Visible players and armor
  stands get the spotlight treatment.", source metadata only). CurseForge
  direct checks returned HTTP 403 and remain unsupported.
- Decision: display name **Create: Contour**; mod id `create_contour`.
  The bare name/id `contour` is never used. Full name-check table:
  [Research.md](Research.md).
- Consequences: the collision check is bounded, not a legal clearance; the
  CurseForge check and a fresh Modrinth/GitHub re-check must run before any
  publication decision. No external name reservation was made.

## ADR-002: ModDevGradle, single NeoForge project

- Status: accepted. Date: 2026-11-02.
- Context: build tooling for a NeoForge 1.21.1 mod.
- Decision: use [ModDevGradle](https://github.com/neoforged/ModDevGradle)
  with a single NeoForge project.
- Alternatives: NeoGradle (viable, no advantage for this scope);
  Architectury multi-loader (rejected: NeoForge-only constraint, extra
  complexity with no target second loader).
- Consequences: one toolchain to learn and pin; bootstrap is issue 01.

## ADR-003: Extend Create copycat machinery with own BE type and neutral fallback

- Status: accepted. Date: 2026-11-02.
- Context: pinned Create 6.0.8-168 sources were read (four classes, see
  [Research.md](Research.md)). `CopycatBlock` is abstract,
  `IBE<CopycatBlockEntity>` + `IWrenchable`; the block entity type getter
  returns Create's `AllBlockEntityTypes.COPYCAT`; `CopycatBlockEntity` keeps
  `material` and `consumedItem` private; `CopycatModel.getMaterial` falls back
  to Create's `COPYCAT_BASE`, not our own neutral texture.
- Decision: register our own `BlockEntityType` + `ContourBlockEntity extends
  CopycatBlockEntity`; each block overrides the BE type/class getters (the
  IBE generic seam must be verified during implementation). Own neutral
  baked-model assets supply the fallback instead of `COPYCAT_BASE`. Override
  only where Create behavior fails our contract (wrench stripping, pick-block
  returning the material item, material acceptance for non-full shapes), with
  a short rationale comment on each override; inherit everything else
  (material delegation of sound/light/tint/particles, contraption transform,
  SafeNBT/writeSafe, getRequiredItems).
- Consequences: strong upstream reuse at the cost of tracking Create API
  changes; the 6.0.10 cross-compile profile (issue 01) guards drift.

## ADR-004: First-three gate before expansion

- Status: accepted. Date: 2026-11-02.
- Context: each new shape multiplies geometry, model, resource, and
  regression-test surface.
- Decision: implement and fully prove slab, vertical_slab, and stairs first
  (milestones M1-M2). Shape 4+ work remains gated until issue 09's
  real-game matrix produces a PASS verdict (which requires issue 13's
  pack proof). Later families (issue 12) are backlog until each family's geometry
  is specified in its own sub-issue.
- Consequences: slower breadth, far lower risk of scaling an unproven
  material/model pipeline.

## ADR-005: Original assets only; MIT code

- Status: accepted. Date: 2026-11-02.
- Context: Create's code is MIT but its art assets are All Rights Reserved
  (<https://github.com/Creators-of-Create/Create/blob/mc1.21.1/dev/LICENSE.md>).
- Decision: license this project's code MIT ("Create: Contour contributors",
  2026). All textures/models/lang are original works; the neutral fallback
  texture is authored here, not copied or recolored from Create or any other
  mod. Any adapted third-party MIT snippet is recorded in the provenance
  register (issue 02).
- Consequences: no dependency on Create asset licensing; provenance is
  auditable.

## ADR-006: Versioned block-entity NBT schema

- Status: accepted (concept; not yet compiled/verified). Date: 2026-11-02.
- Context: material accounting and orientation metadata must survive
  save/reload, cycling, schematics, and future mod updates.
- Decision: the block entity writes an explicit schema `version` field
  (v1 initially); reads migrate 0 -> 1 and tolerate missing/partial/
  malformed tags by falling back to neutral. On an unknown FUTURE version
  the policy is preserve-raw: keep the unknown fields and the version on
  save so no future data is silently lost. Non-destructive rejection/
  quarantine is the accepted alternative where preservation is
  impossible - a best-effort "load known fields" downconvert that
  silently drops future data is explicitly rejected.
- Consequences: migration policy is defined before the first save exists;
  exact key names are an implementation detail of issue 03.

## ADR-007: Local private planning; publication undecided

- Status: accepted. Date: 2026-11-02.
- Context: the owner wants a local repo and a plan in issues/milestones; no
  external records were authorized.
- Decision: repository stays local and private; no remotes, commits (beyond
  local history if later authorized), tags, or publications. MIT intent does
  not authorize public hosting. Any future publication requires explicit
  owner authorization plus the pre-publication re-checks in ADR-001.
- Consequences: issue drafts live as Markdown under `docs/issues/` until the
  owner decides otherwise.

## ADR-008: Rustic Craft 2 pack compatibility is a mandatory gate

- Status: accepted (user requirement, 2026-11-02; pack profile settled).
- Context: the owner requires the addon to be compatible with our modpack,
  Rustic Craft 2. Compatibility must be proven against the pack's exact
  installed/catalog profile, not approximated. The settled profile
  (RusticCraft2 2.2.2 stable, NF 21.1.248, Create 6.0.10, declared mod
  list, jar hash evidence, config surfaces) is recorded in
  [Compatibility.md](Compatibility.md) from a read-only manifest read.
- Decision: RC2 compatibility is part of the strict M2 expansion/release
  gate for the first three shapes. Proof = issue 13 running the addon on
  hash-verified isolated copies of the RC2 client and server runtime,
  covering join, renderer/shader, KubeJS recipe, train, schematic, and
  save/reload regressions; issue 09 is the gate that requires it. Testing
  never mutates the original modpack repo or live worlds, and any
  live/external server action requires explicit permission. A clean
  minimal profile is retained as a reproduction/bisection environment
  only - it does not prove pack compatibility (Testing.md L4m).
- Consequences: two planned target profiles (primary pack
  6.0.10/NF21.1.248; legacy 6.0.8-168/NF21.1.213); the requested
  NF21.1.213/Ponder1.0.66 tuple is invalid under 6.0.10's declared
  minimums; every declared pack risk surface becomes a required acceptance
  case; "Connector smoke test" is not an acceptable substitute; no pack
  mod becomes a hard dependency.

## ADR-009: Material credit model - unpaid TEMPLATE vs PREPAID ledger

- Status: superseded by ADR-014 (2026, owner directive "items only
  exist without texture; breaking returns both"). The in-world paid
  ledger on the block entity survives; item-carried paint does not.
  Historical text kept for the design rationale that still applies to
  the BE-side ledger.
- Context: "consume exactly one at application/placement" would
  double-charge a prepaid pickup, and Create's single `consumedItem`
  (clamped to `copyWithCount(1)`) cannot represent the two paid units of a
  merged double slab.
- Decision: a painted shape's material exists as an unpaid TEMPLATE
  (sneak-copy, creative pick-block only; zero credit) or a PREPAID ledger
  (paid units of verified server origin: sneak-wrench pickup, break
  drop). Ledger is server-authoritative; client payloads never trusted.
  Rules: TEMPLATE paint consumes one matching item (consumption on);
  PREPAID placement transfers credit exactly once; no matching item ->
  reject without consuming; config-off writes zero paid units while
  preserving pre-existing credit across toggles; break/pickup drops the
  materialled item with ledger, never ledger + loose refund; double-slab
  break splits two shape items' ledgers; schematics never import ledger
  as currency and on print record only units actually consumed. Paid unit
  count is stored independently of base `consumedItem`; own
  `getRequiredItems`/`read`/`write`/`writeSafe`/drop overrides.
- Consequences: binding rules restated in Business.md rules 2-7 and
  Architecture.md MaterialPolicy; issue 07 acceptance criteria test every
  edge (no double-charge, no credit minting, split on double break,
  toggle preservation).

## ADR-010: Agent-selected UX implementation defaults

- Status: accepted (agent-selected implementation defaults, reversible;
  not separately owner-approved). Only the project name/id and the pack
  compatibility requirement were explicitly user-selected; the following
  are working defaults chosen for implementation, not user mandates.
- Decisions:
  - Java package root: `net.createcontour` (provisional namespace; no
    domain-ownership claim). Formerly OD-3.
  - No disambiguating modifier: sneak gestures are already disjoint -
    sneak-click WITH A WRENCH = pickup preserving data; sneak-click WITH
    A SHAPE ITEM = copy material into held item. Formerly OD-4.
  - Mixed-material slab merge: REJECT - consume and place nothing on
    that target; adjacent placement only where click context allows.
  - No double vertical slab state.
  - Stairs connect to our stairs AND vanilla `StairBlock` when half and
    orientation match vanilla corner rules, independent of paint
    material; connections recompute on neighbour removal.
  - Expansion order is final as listed in issue 10 with per-shape
    train-use rationale (carriage skin, station edge, ballast edging,
    frame supports, column posts, barriers, glazing); per-shape
    dimensions may stay draft/needs-spec entering issue 10.
- Consequences: open-decision list shrinks to genuinely open items;
  implementers do not guess these defaults.

## ADR-011: Black-box isolated pack runtime preparation

- Status: accepted by owner, 2026-11-03, through "Allow Isolated Pack Setup".
- Authority: copy/load existing pack binaries solely as runtime test
  dependencies and download missing artifacts from official pack sources
  into this project's ignored test workspace.
- Limits: no competing source/art inspection, hashing, decompilation,
  comparison or reuse in Contour. No original-repository/world writes,
  publication, commits or real-world service actions are authorized.
- Identity: retain catalog file IDs/names and effective loaded-version
  metadata for third-party runtime jars. Verify the permitted Create
  artifact against the recorded identity. Do not claim that the entire
  runtime is byte-hash-verified; the no-competing-hash constraint remains.
- Execution: baseline without Contour first, then the built addon.
  Missing/private/blocked artifacts and baseline failures are explicit
  blockers, not permission to omit mods or substitute versions.

## ADR-012: Labeled diagnostic pack profile

- Status: accepted by owner, 2026-11-03, through "Allow Diagnostic Profile".
- Scope: continue isolated Contour diagnostics with
  `-Dcustomskinloader.ignorePatchFailure=true` after preserving the strict
  pre-addon failure. The owner also requested autonomous reversible
  technical decisions rather than repeated questions.
- This permits a separately labeled diagnostic baseline and addon
  comparison, not a waiver of issue 13 or proof that CustomSkinLoader's
  skipped transformations/skin behavior work.
- Keep all pack jars/versions and clean-room boundaries unchanged. Do not
  alter the original pack repository, original worlds or live servers.
  No publication, commits or external service actions are authorized.
- Strict pack acceptance and shape-4 expansion remain blocked until their
  actual requirements are satisfied. Record diagnostic results separately.

## ADR-013: Expansion spec defaults - positional panels, codex, automation

- Status: accepted (agent-selected spec defaults, reversible; not
  separately owner-approved). Date: 2026-11-03. Owner direction:
  "more blocks, panels at edges/middle/diagonally, a book to select
  blocks, manual + Create-automated crafting".
- Decisions:
  - Positional panels (issue 14) are ONE panel per block space with a
    `position` blockstate enum (face/edge/middle/diagonal). True
    multipart (several panels sharing a block space) is a separate
    later-family subsystem decision, deliberately deferred.
  - Sub-block shapes keep the flat ledger rule: 1 material item
    consumed = 1 paid unit = 1 ledger item on drop, regardless of
    rendered volume (slab precedent; integer invariant preserved).
  - The selector (issue 15) is a book item (`contour_codex`) that emits
    TEMPLATE items (paid 0) only, in all game modes - ADR-009 forbids
    GUI-minted paid units. Shape + material selection both allowed.
  - Issue-10 shape order stays final (ADR-010); the panel family joins
    as its own spec (issue 14) and must resolve its overlap with
    `carriage_panel`/`pane` before implementation.
  - Crafting (issue 16): recipe-produced PREPAID is ledger-legit only
    when the recipe provably consumes the material input; deployer
    painting reuses MaterialPolicy, never a machine-only side path.
  - Spec docs land now; implementation stays gated behind issue 09
    PASS per ADR-004 (docs work is not implementation).
  - Golden rule for ALL shipped forms (owner, 2026-11-03): every shape
    must sit correctly next to any other block - occlusion, culling,
    lighting, and connectivity right against arbitrary neighbors.
    Recorded as a per-family acceptance criterion in issue 12.
  - Breadth strategy: prefer parametric families (position/thickness/
    size enums) over per-shape blocks, matching how the genre achieves
    form coverage - expanded catalog in issue 12 from a feature-level
    public survey (names only; no source/assets/binaries inspected).
- Consequences: expansion contract is written before code; all three
  issues are `draft`/`dependency-blocked`, none authorize starting
  shape 4.

## ADR-014: Owner-lifted shape gate and the AABB-box shape architecture

- Status: accepted (implementation authority: owner instruction
  "implement all the shapes of blocks that a builder might ever need",
  2026-11-05; verification gates in issue 09 remain required evidence,
  they are deferred not waived). Date: 2026-11-05.
- Context: ADR-004 hard-gated shape 4+ behind the first-three pack
  verification (issue 09 PASS). The owner's explicit all-shapes
  directive supersedes the ordering constraint: implementation may
  proceed, but the issue-09/issue-13 evidence obligations now apply to
  ALL shipped shapes before any pack-compatibility claim.
- Decisions:
  - Render and collision share ONE geometry source per shape:
    pixel-space AABB box lists. `ShapeQuads.emitBoxes` generalizes the
    octant emitter; connective shapes build their VoxelShape from the
    same list the model renders (render == collision by construction).
  - `ContourModel.boxesFor(state)` is the new geometry hook alongside
    `maskFor`; `extraQuads` covers non-AABB faces (diagonal plates).
  - `ContourBlock.wrenchTarget` is the wrench hook: family-chain hops
    for the slab family, same-block property cycles (LAYERS, AXIS,
    OCTANT, POSITION) for parametric shapes. `carryOrientation` is
    dispatched on the destination block (each shape maps facing/top to
    its own properties).
  - Waves shipped: layers (1-8), post (axis), byte (octant), panel
    (39 positions incl. 6 diagonals), wall, pane, fence (shared
    connective base), slope (4 facing x 2 half, stepped collision +
    true wedge render), trapdoor (click/redstone openable, paint
    clicks still route through useItemOn), ladder (climbable 2px
    plate, sturdy-back survival rule). All reuse the shared
    BE/ledger/payload pipeline; flat 1-unit ledger per placed host
    (ADR-013).
  - Diagonal panels: stepped 5-slice collision approximation; band
    faces rendered double-sided, corner strips as AABB boxes.
    Documented approximation, not exact 45-degree collision.
- Consequences: 13 registered shapes; remaining catalog families
  (corner slopes, doors, fence gates, slices, functional
  attachments, specials, multipart) stay in issue 12 as backlog.
  Pack verification is owed on all 13 before any compatibility claim.

## ADR-014: Blank item economy - paint lives on the world block only

- Status: accepted by owner directive ("remove the idea of having the
  contour block with texture in inventory; you only have them without
  texture and when breaking a contour block you get them both back").
- Decision: shape items are ALWAYS blank. Nothing may write
  `contour_material`/`contour_paid` onto an inventory stack: no
  sneak-copy gesture, no pick-block payload, no codex template, no
  drop-carried ledger.
  - Break / sneak-wrench pickup / placer swoop share `ledgerDrops`:
    `hostUnits` blank shape items + `paidUnits` material items.
  - The paid ledger stays on the world block entity only: it records
    whether the applied paint was charged, which drives the refund.
  - Codex emits blank shapes only; its material strip is removed.
- RETIRED (2026-11-14): the `contour_codex` item, screen, and select
  payload are removed. The Contour Placer owns shape selection
  (sneak+RMB -> placer screen -> PlacerSelectPayload); the codex's
  blank-template grant was convenience-only and is subsumed by
  placer ammo handling. Saves containing a codex get a missing-item
  registry warning - acceptable at alpha.
  - Placement still resolves paint from offhand then clicked-block
    look (escrowed, charged once); painting a placed shape with a held
    BlockItem via MaterialPolicy is unchanged.
  - Legacy stacks carrying a `contour_*` payload remain parseable and
    their escrow placement paths are retained so old saves neither
    crash nor silently void paid credit; nothing mints new ones.
- Consequences: ADR-009's TEMPLATE/PREPAID item states are dead;
  `sampleOrPaint` and the item-side sneak gestures are removed; the
  Contour Placer consumes `contour_blank` feedstock and returns
  feedstock + material on swoop.

## ADR-015: Sliding-door motion is a state toggle, never a sweep

- Context: issue-13 family B (sliding/folding doors) needs a motion
  contract before code. Two options were weighed: physically swept
  motion (a moving contraption or per-tick animated sub-block) vs an
  instant OPEN/CLOSED state swap whose leaf renders translated along
  the frame.
- Decision: sliding and folding doors are state toggles. OPEN and
  CLOSED are distinct baked states whose `boxesFor` geometry places
  the leaf along the track/pocket instead of across the opening, and
  the swap is instantaneous - exactly how the hinged door already
  swaps its leaf onto the hinge side. No per-tick animation, no
  moving block entity, no intermediate collision states.
- Rationale: every openable in the catalog already toggles
  instantaneously, so pathing, redstone edge semantics, ledger and
  payload rules, drops, rotate/mirror and schematic transforms are
  inherited unchanged. A physically swept variant would need an
  entirely new BE/motion architecture for no builder-visible gain at
  block scale; sliding doorways read as "leaf in the pocket" either
  way between two clicks.
- Consequences: `contour_sliding_door` subclasses the hinged door
  and differs only in `boxesFor` (open leaf slides along the wall
  plane instead of pivoting); `contour_folding_door` follows the same
  contract stacking the leaf against the jamb. Issue-13 family B
  acceptance contract: ledger identical to hinged door, canonical-
  segment drops, same interactive test suite.
- Folding remains optional under the same contract; sliding ships
  first.

## ADR-016: Multipart occupancy is slot-based, not free geometry

- Context: issue-13 family A (true multipart panels) needs an
  occupancy model. Options: free-form occupant boxes with arbitrary
  overlap tests vs a fixed slot grid whose cells either merge or
  reject.
- Decision: occupants live on a fixed slot grid - the 24 byte-panel
  slots (6 faces x 4 quadrants). Panel-family members declare a slot
  footprint: `byte_panel` = 1 slot, `half_panel` = the 2 adjacent
  slots on its face half, `panel` = all 4 on its face, `flat_pane`
  = a full-face sheet that rejects all other slots on that face.
  A new occupant is accepted iff its slot set is disjoint from all
  existing occupants'. Everything else (non-panel shapes, full
  blocks) remains strictly one-occupant-per-cell.
- Representation: `ContourMultipartBlock` + `ContourMultipartBlockEntity`
  carrying an occupant list (slot id, panel kind, material,
  paidUnits) instead of blockstate combinations - 24^N states are
  not representable. The blockstate carries WATERLOGGED only.
  Placement raycasts into the cell to resolve the clicked
  face+quadrant; conflicts reject and fall through to the adjacent
  cell like every other merge. Wrench hits the targeted occupant.
- Ledger/drops: each occupant keeps its own paidUnits; breaking
  drops one blank host per occupant + summed material via the same
  `ledgerDrops` path. Schematic serializes the occupant list through
  the existing writeSafe/read NBT contract.
- Consequences: this closes the "boards/box" parity semantics - any
  combination of panel-family plates in one cell - without a new
  render architecture (the model emits one box per occupied slot
  through the existing ContourBoxModel path via BE model data).
  Catwalk and all non-panel shapes stay single-occupant.

## ADR-016a: Bounded multipart extension - Byte octants and Flat Panes

- Context: milestone issue #4 asks to compose multiple `contour_byte`
  (8px octants) in one cell - four make a slab, eight a cube.
  Issue #5 asks for panel composition; its interior/positional
  variants are needs-input pending the matrix below.
- Decision: add a SECOND occupancy channel for Bytes: 8 octant slots
  (x<8/x>=8) x (y<8/y>=8) x (z<8/z>=8). A Byte occupant claims exactly
  one octant; octants are disjoint by construction so any subset is
  legal. Bytes never share a channel with panels - the two channels
  are independent cells (a cell is either a Byte-composition cell or
  a panel-composition cell, never mixed in v1).
- Flat Pane matrix proposal for issue #5 (owner confirmation
  pending): `contour_flat_pane` is an INTERIOR horizontal sheet
  (y=7..9), not a face sheet. Proposed third channel: interior
  mid-planes on X/Y/Z axes (each a 2px-thick center sheet). A flat
  pane occupies its axis channel only; it physically cannot overlap
  face-mounted panels (1px at cell boundary vs 7..9 interior), so
  the matrix is: face slots <-> face slots = disjoint-slot check;
  interior plane <-> interior plane = same-axis exclusive;
  face <-> interior = always allowed.
- RESOLVED (2026-11-08, evidence + builder-demand analysis):
  interior mid-plane option A confirmed - matches the interior/
  centered-sheet category builders use for ceilings/floors/trim
  (the gap face-mounted panels cannot fill), and makes all three
  channels collision-free by construction. Face-mounted pane
  (option B) rejected: adds no capability over the panel family.
- NOT in v1 scope (named unsupported, per issue-5 honesty rule):
  Panel mid/edge/diagonal positions (interior/touching geometry the
  slot grid does not describe), mixed Byte+panel cells, and any
  arbitrary sub-volume microblocks.
- Migration rule: existing single-occupant saves keep their blocks
  and paid data byte-for-byte; multipart cells are a new host block
  + BE created on the first multi-occupant placement, never by
  rewriting old state.
- IMPLEMENTED (byte channel, 2026-11-08): lighter than the migration
  rule - no second host block. Occupant #0 stays in the blockstate
  `OCTANT` + BE material/paid (old saves byte-for-byte); occupants
  1..7 live in `ContourBlockEntity.byteOccupants` (octant, material,
  paid) serialized as `ByteExtras`. Merge gesture: clicking a free
  octant of a byte cell with a byte frame adds an occupant
  (canBeReplaced on the raw hit). Shape/collision unions occupied
  octants; drops = 1 blank per occupant + per-occupant material
  refunds; schematic requirement and `writeSafe` export each
  occupant's own material/paid; paint and wrench target the
  hit occupant (wrench skips occupied octants). Evidence:
  `byteComposition` GameTest.

## ADR-017: The Contour design system - unified lattice + seam continuation

- Status: accepted direction (owner confirmed 2026-11-08); binding on
  all new shapes and families from this point.
- Context: 114 forms exist as individual objects. The enduring product
  rule - usable with ANY other blocks next to it and look good - is a
  continuation requirement, not a shape-count requirement. Owner picked
  the A+C+D+E composite: one sub-voxel lattice governing both
  cell-internal composition and cell-boundary continuation, plus
  texture-continuation and curated mate kits. Auto-morph (neighbor-
  driven state changes) is REJECTED: it fights determinism, the paid
  ledger, and writeSafe identity.
- Lattice contract: the cell is a 16x16x16 px grid. Every shape's
  collision/shape boxes have vertices on integer-px coordinates; every
  planar face is axis-parallel or a documented lattice diagonal whose
  start/end edges are lattice-aligned. Testable: a GameTest may assert
  grid conformance of every `getShape`/`boxesFor` box.
- Occupancy channels (inside a cell): octant channel (8px cubes,
  SHIPPED), face-quadrant channel (panels - pending #5 matrix),
  interior-plane channel (flat panes - pending #5 matrix). Channels
  never overlap within a cell; cross-channel co-residence is allowed
  only where the geometries cannot intersect (e.g., face panel at cell
  boundary vs interior mid-plane).
- Boundary continuation: two forms on adjacent cells "continue" when
  their interface shares a lattice plane, overlapping lattice area, and
  a compatible edge profile. Edge-profile vocabulary to be documented
  per family (flat, step-N, diagonal, lip/round, open). Profile
  compatibility is a provable property, not a visual judgment - the
  continuation gallery fixture makes it screenshot-verifiable.
- Texture continuation: painted-material quads should anchor to the
  cell grid so the same material flows across Contour neighbors and
  Contour<->vanilla seams where the geometry permits. Requires a UV
  audit of the emitted quads first (what anchoring exists today);
  lattice diagonals can never align perfectly - those seams are
  documented as inherent, not defects.
- Curated kits: new shapes ship with a declared mate table (which
  profiles they continue and on which faces). The continuation gallery
  QA fixture grows per kit: rendered pair shots are the acceptance
  evidence, not prose claims.
- Consequences: issue #5's matrix pick now happens inside this lattice
  contract; Family A's remaining work is channel completion (panels/
  panes), not a second architecture. "Looks good next to anything"
  becomes the enforced invariant: lattice conformance (geometry) +
  anchored UVs (texture) + declared mates (intent).
- Spec surface: docs/Continuation.md (vocabulary + mate tables).

## ADR-019: contour_layers SIZE semantics - per-eighth billing, top-layer wrench

- Status: accepted implementation semantics (issue #20, ADR-019, 2026); binding
  on `contour_layers` only - every other shape keeps the flat
  `materialUnits = hostUnits` rule from ADR-013.
- Context: `contour_layers` is a resizable snow-style plate (LAYERS
  1..8, 2px per layer, 8 = full block). The issue contract bills
  material at 1/8 of the full block cost per layer, but Minecraft item
  stacks are integers - a literal fractional ledger is impossible, so
  the eighth resolves as whole-item billing at the 8-layer boundary.
- Property/geometry: `layers` 1..8 (name kept for parity with slice /
  half_layer / corner_slice). Shape is a single AABB 0..2*LAYERS px;
  collision, baked model, light occlusion (`< 8`), and drops all key
  on the same value.
- Host units: `hostUnits(state) = LAYERS`. Each layer is one blank
  frame unit - break drops, sneak-wrench pickup, schematic host-item
  requirements, placer ammo billing, and placer swoop reclaim all
  scale 1:1 with size.
- Material units: `materialUnits(state) = floor(LAYERS / 8)`.
  Material is billed and refunded in whole items only: a full 8-layer
  block costs one material item to paint and refunds one on break;
  sizes 1-7 paint free (the fraction rounds to zero). The free
  remainder is deliberate - it can never become a material source
  because refunds only ever return recorded paid units.
- Placement billing is delta-based: the charge is
  `materialUnits(proposed) - max(materialUnits(before), paidAlready)`.
  Only the placement or merge that completes an unpaid 8-stack is
  charged; growth below the boundary is free, and regrowing a cell
  that already paid its whole-eighth is free.
- Merge: clicking an existing plate with the same-kind item and the
  same full paint grows it +1 via `canBeReplaced`, capped at 8; paint
  mismatches fall through to adjacent placement like the slab.
- Wrench removes the TOP layer (chosen over cycling: decrement is the
  inverse of growth, and it never silently destroys recorded credit).
  Each removal drops one blank frame; at LAYERS=1 the wrench is inert
  (sneak-wrench is the pickup). The paid ledger is PRESERVED across
  the shrink - paid units are real historical charges that stay
  refundable on break. This keeps the catalog-wide "one wrench use
  preserves material + paid" invariant every other shape obeys.
- Schematic: `getRequiredItems` charges `materialUnits` material items
  plus `LAYERS - 1` extra blank host items (Create unions the default
  1x host item itself); `writeSafe` exports
  `PaidUnits = materialUnits` under consume-on, so a printed block
  refunds exactly what the cannon charged and free paint can never
  round-trip into a refund.
- Consequences: a painted partial stack (sizes 1-7) is genuinely free
  paint - documented remainder policy, not an exploit. Shrinking a
  paid block does not refund early; the charge releases on break.
- Evidence: `growthToFull`, `perSizeCollisionAndDrops`,
  `layerLedgerFractions`, `schematicLayers` GameTests.

## Open decisions (tracked, not resolved)

| ID | Question | Where resolved |
| --- | --- | --- |
| OD-1 | ~~6.0.10 Maven coordinate~~ RESOLVED 2026-11-03: `create-1.21.1:6.0.10-280` - manifest Git-Hash matches the recorded source commit (compile identity). Jar bytes differ from pack cache; cause uninvestigated - pack runtime uses the exact recorded jar + hash or provider-verified artifact | - |
| OD-2 | ~~Registrate +62 vs +67~~ RESOLVED 2026-11-03 (technical deviation, not owner-approved): +62 absent from tterrag maven; Create bundles +67 `[+67,)`; legacy uses REQUIRED +67. Ponder 1.0.66 kept as explicit legacy runtime pin | - |
| OD-3 | ~~Package root~~ RESOLVED: `net.createcontour` provisional (ADR-010) | - |
| OD-4 | ~~Sneak gesture disambiguation~~ RESOLVED: gestures disjoint, no modifier (ADR-010) | - |
| OD-5 | Publication target(s) and timing | Owner only |
| OD-6 | ~~RC2 pack profile tuple~~ RESOLVED: settled inventory in Compatibility.md; residual - live-server deployed tuple unverified (issue 13 captures effective runtime) | Issue 13 |

## ADR-018: Universal host - one occupant model for all channels

- Status: accepted 2026-11-14 (milestone v0.4.0, issue #22);
  implemented on branch `issue/22-unihost`
- Context: ADR-016a shipped three parallel channels - ByteOccupant
  (octant), PanelOccupant (face-quadrant), PaneOccupant (interior
  axis); issue #24 added a fourth (BoardOccupant, face shell). Four
  record types, four NBT extras, four render extras duplicate one
  idea: a cell hosts disjoint occupants.
- Decision: unify into one host model. `ContourBlockEntity` holds a
  single `Occupant` list; every occupant is (kind, slot, material,
  paid) where kind is BYTE/PANEL/PANE/BOARD and slot is
  channel-specific (octant 0-7, face-quadrant encoded as
  `subKind*24+faceSlot` 0-71, axis X/Y/Z 0-2, face 0-5). Occupant #0
  remains in blockstate (legacy path unchanged).
- Placement: clicking a Contour cell with a Contour shape item
  resolves an `OccupantSpec` (kind+slot) and checks TWO layers:
  (a) the intra-kind lattice claim - octants form a set, panel slot
  claims are disjoint, pane axes are exclusive, board faces are
  unique - and (b) CROSS-KIND geometric disjointness: the candidate's
  occupied boxes must not intersect any different-kind occupant's
  boxes or a different-kind host's own footprint. Same-kind
  co-residence keeps each channel's documented semantics (pane sheets
  on different axes still cross by design; face plates on adjacent
  faces still share edge corners) - a pure overlap-everything rule
  would have destroyed them. Refinement recorded during
  implementation; the ADR's "geometric only" wording applies to the
  cross-kind gate.
- Consequences: boards (#24), slope slices, and future occupant kinds
  become occupants without new channels; per-occupant drops/
  requirements/writeSafe/paint/wrench run one path instead of four;
  cross-kind co-residence (byte + panel + board in one cell) is legal
  iff disjoint. Extras exist only on the four multipart host families
  (byte, byte_panel/half_panel/panel, flat_pane, board) - their
  models emit occupant quads and their shapes union occupant boxes.
  A BOARD record on a board host requires the face flag present (the
  flag is the channel's claim surface); on a non-board host the
  record carries the face shell directly.
- Migration: read legacy ByteExtras/PanelExtras/PaneExtras/
  BoardExtras into the unified list on load (every entry re-passes
  the insertion gate, so malformed/overlapping records still drop);
  write only the unified `Occupants` NBT ({Kind, Slot, Material,
  Paid}). Old saves keep working; new saves are forward-only.
- Rejected: per-kind parallel lists (quadruple bookkeeping); free-form
  geometry placement (ADR-016 already rejected non-lattice geometry);
  geometric-only gating for same-kind claims (would break pane
  crossing and plate corner-sharing).

## ADR-020: Handheld tools - Create-style animated models, Texture Gun

- Status: accepted (owner request 2026-12-21: "remake the placer gun to
  look better and in minecraft and add the texture gun"; earlier: "a
  paint gun that can take paint out and replace it"). Issue #36.
- Context: the placer's old model was flat-colour boxes, and its shape
  icon was placed with centre-origin offsets in a corner-origin pose, so
  it never landed on the screen. Painting had no way back: paint could
  only be replaced by other paint, never removed without breaking.
- Decision (art): tool models are generated by
  `tools/gen_tool_models.py` (original boxes + procedural palette,
  one texel per model pixel). Following how Create builds its own tools
  (static base model + separately baked parts the renderer moves),
  each tool has `glow` (drawn full-bright), `spin` (cog: idle turn plus
  one extra turn per gesture) and, for the gun, `glass` parts. One
  BEWLR (`ContourToolItemRenderer`) draws both tools.
- Decision (texture gun gestures):
  - Sneak+RMB a block loads its item-form block as paint; a Contour
    shape loads the targeted occupant's or host's material; an
    unpainted shape or sneak+RMB in air empties the gun.
  - RMB on a shape paints through the block's own `useItemOn` with a
    one-item key stack of the loaded block, so targeting, MaterialPolicy
    billing (from the inventory, never the key) and refunds are those
    of painting by hand. RMB with an empty gun strips.
  - LMB on a shape strips (`MaterialPolicy.strip` for hosts,
    `paintOccupant(neutral, 0)` for extras) and refunds paid units in
    survival. The gun never breaks blocks.
  - Gestures run from `PlayerInteractEvent` handlers before the block's
    own interaction, so doors/levers/buttons are painted, not toggled.
- Consequences: no new NBT fields on block entities; the gun's only
  state is `contour_paint` (block id) in item custom data. Stripping is
  the explicit clear action MaterialPolicy's contract reserved.
- Rejected: storing the exact sampled blockstate (hand painting resolves
  orientation from the clicked face; the gun must match it); a
  separate refill/ammo item for paint (inventory billing already exists).

## ADR-021: What 1.0.0 leaves out

- Status: accepted. Date: 2026-12-22.
- Context: issue 13 kept three families open. Shared blocks shipped with
  ADR-016a and ADR-018, and the painted cogwheel with issue #23.
- Decision: painted shafts, large cogwheels, pipes and other fluid
  disguises are not part of Contour. Create ships its own encased shafts,
  cogwheels and pipes, which cover the need, and each one would be a copy
  of a Create machine to keep in step with every Create update.
- Consequences: issue 13 is closed. New shapes are welcome after 1.0.0,
  new machines are not.

## ADR-022: Stonecutting between all pieces

- Status: accepted. Date: 2026-12-22.
- Context: 117 crafting recipes are hard to remember, and a wrong craft
  could not be undone. Vanilla solved the same problem for stone stairs,
  slabs and walls with the stonecutter.
- Decision: one stonecutting recipe per piece, all reading the item tag
  `create_contour:contour_pieces`, one for one, generated by
  `tools/gen_stonecutting.py`. The placer already converts blanks at the
  same rate, so nothing becomes cheaper.
- Rejected: only blank to shape, which would still strand wrong crafts.

## ADR-023: One mixin into Create's schematic printer (1.20.1 only)

- Status: accepted. Date: 2026-12-22.
- Context: Create 6.0.8 for 1.20.1 prices the block a schematicannon is
  about to print from a blank block entity. Paint and extra pieces were
  printed for free, and breaking the print gave them out. Create's 1.21.1
  line reads the block in the schematic, so `main` is not affected.
- Decision: `SchematicPrinterMixin` hands Create the block entity from the
  schematic, for Contour's blocks only. It is Contour's only mixin.
- Rejected: exporting schematics without paid credit, which would stop
  the refund for paint but still give out the extra pieces of a shared
  block.

## ADR-023: Server settings, their command and what they reach

- Status: accepted. Date: 2026-12-26.
- Context: owners of public servers and packs want to change the mod
  without code. The loader sends server settings to a client only when it
  joins, and its config screen can't edit a remote server.
- Decision: `ContourConfig` stays the single list. `/contour config` and
  the sync packet read the config spec itself, so a new setting needs no
  second entry. After every save or file edit the server sends all values
  to its players; a 1.0 client logs a line about it and plays on.
- Turned-off shapes are enforced where shapes come into being:
  `ContourBlockItem.place` (hand, placer, Deployer), the wrench family
  cycle and `getRequiredItems` (Schematicannon). `/setblock` and world
  editors stay free, for admins.
- Permission nodes are never asked before the player is in the world: the
  first command list goes out earlier, when a permission mod may not know
  the player yet. The defaults count until then.
- Only on 1.20.1: `ConfigFile` looks at the two settings files once a
  second instead of Forge's watcher, which misses edits and works on
  another thread. Forge still saves the server settings when a world
  closes, so `ConfigFile.closing` takes in the last edit just before. There is no config screen here, NeoForge has one from
  1.21 on.
- Rejected: the bans as datapack tags only (the paint tag stays, but a
  list can be changed from chat); an operator bypass, because then a
  setting seems to do nothing in single player.
