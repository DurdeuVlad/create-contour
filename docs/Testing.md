# Testing - Create: Contour

Phase status: **1.0.2**. The section
[1.0.0 evidence](#100-evidence-2026-12-22) at the end lists what was run
for this release and what was not. The traceability matrix below is the
record of the earlier prototype phase; where it says NOT RUN for a row
that the 1.0.0 section covers, the 1.0.0 section is current.

## Evidence layers

| Layer | What it proves | Environment |
| --- | --- | --- |
| L0 static | Docs/spec consistency, provenance, license | Shell/grep, no game |
| L1 compile | Code compiles under both planned target profiles (legacy 6.0.8-168/NF21.1.213 and primary pack 6.0.10/NF21.1.248) | `gradlew build` per profile, Java 21 |
| L2 automated | Unit/GameTest-level behavior that can run headless | Gradle test tasks |
| L3 real client | Rendering, models, particles, tooltips, Ponder, JEI | Launched client; headless cannot render - L2 never substitutes |
| L4 pack profile | PACK COMPATIBILITY (mandatory): addon on isolated RC2 client AND server inputs identified under ADR-011 (2.2.2 stable / NF 21.1.248 / exact cached Create 6.0.10 + declared mods); join, renderer, recipe, train, schematic, save/reload regressions. Only permitted official Create hashes; competing jars use catalog/loaded metadata, not byte-hash proof. | Real client/server, MC Pilot where available or owned-window native input; isolated copies only - never the original modpack repo or live worlds |
| L4m minimal profile | Clean reproduction/bisection env (loader + Create + deps + addon); does NOT prove pack compatibility | Separate minimal profile |
| L5 contraption/schematic | Trains, contraptions, rotate/mirror, schematicannon (on both pack and minimal fixtures where relevant) | Real world fixtures |
| L6 secondary profiles | JEI-on profile; Connector profile (never in the minimal profile) - supplementary reproduction only, explicitly not a replacement for the mandatory pack proof | Separate profiles only |

## Six-material matrix

Executed fixture (Contour QA superflat, y=-60): x97 neutral, 100 stone,
103 oak_slab, 106 glass (cutout), 109 oak_log axis X, 112 oak_leaves,
115 create:andesite_casing (CTM), 118 oak_log axis Z,
121 white_stained_glass (translucent); rows z100 slab / 104 vertical /
108 stairs; vanilla references row z96. Evidence: `qa-material-reference-fixed.png`,
`qa-live-sync-{stone,glow}.png` (slab), `qa-live-{vertical,stairs}-{stone,glow}.png`,
`qa-painted-items-transform-fixed.png`, `qa-resource-reload-items.png`.

Every shape issue must be tested against: `stone`, `oak_slab`, `glass`,
`oak_log`, `oak_leaves`, and Create `andesite_casing`. Per case also verify:
waterlogging where the shape supports it, light emission, sound, tint
(leaves), transparency (glass), collision shape equals rendered geometry,
and null/missing-registry/unloaded-neighbour variants.

## Traceability matrix

Status column values: PASS / PARTIAL / NOT RUN / BLOCKED / NOT IMPLEMENTED (honest per-layer).

| Requirement | Issue | Layer(s) | Status |
| --- | --- | --- | --- |
| Two compile profiles; primary vs secondary runtime deps explicit | 01 | L1 | PASS (both `gradlew build` + 4 logic tests each) |
| RC2 pack profile record: Compatibility.md settled snapshot + hash-verified isolated client/server copies prepared | 01 | L0 | NOT RUN |
| Two planned target profiles compile: primary pack (6.0.10/NF21.1.248/bundled+67/FW1.0.6/Ponder1.0.82/JEI19.57 opt) and legacy (6.0.8-168/NF21.1.213; +67 deviation, Ponder 1.0.66 explicit) | 01 | L1 | DONE 2026-11-03 (both `gradlew build`; logs in docs/evidence/logs/) |
| Dedicated server boots with no client-class loads | 01 | L4m (server only) | PASS (GameTest server + runserver-shapes.log; shipped `create_contour-0.1.0-alpha.jar` + Create 6.0.10-280 on clean NeoForge 21.1.248 install reached `Done (5.046s)` with zero mod errors - `.cache/server-prod/server.log`) |
| License/credits correct; provenance register; no competitor code/assets | 02 | L0 | PASS (licenses/Create-MIT.txt shipped, Provenance.md) |
| Original neutral texture/model renders when no material | 02, 03 | L3 | PASS (neutral-own-sprites smoke + visual) |
| Versioned BE NBT; migration 0->1; malformed/partial/future-version safety | 03 | L2 | PASS (bePersistence); L3 PARTIAL |
| Material survives load when the paid ledger is intentionally empty under consumption-off; base `read` would erase the material via null acceptance - override verified | 03, 07 | L2 | PASS (bePersistence; paid ledger is independent of the empty Item hint) |
| Recursive copycat material rejected | 03 | L2 | PASS (materialAcceptance) |
| Render safety: empty/null ModelData, inventory null state, no material -> neutral, no meshing crash | 03 | L3 | PASS; THROWING material model fixture NOT RUN |
| Model cache / chunk remesh correctness across resource reload | 03, 09 | L3 | PASS (F3+T reload, qa-resource-reload-items.png) |
| Slab top/bottom/double merge (same material only), waterlog, collision=render, resources | 04 | L2 + L3 | PARTIAL: L2 state/merge tests and L3 model variants/default material matrix PASS; complete native waterlogging/placement matrix NOT RUN |
| Vertical slab 4 facings, edge placement, waterlog, collision=render | 05 | L2 + L3 | PARTIAL: L2 state tests and L3 model variants/default material matrix PASS; complete native placement/waterlogging matrix NOT RUN |
| Stairs facing/half + straight/inner/outer connections incl. neighbour removal | 06 | L2 + L3 | PARTIAL: L2 vanilla parity/connections and L3 model variants/default material matrix PASS; complete native corner-placement matrix NOT RUN |
| Material precedence: stored item > offhand > look sample > neutral; server-validated sampling | 07 | L2 + L3 + L4 | PARTIAL: L2 itemPlaceAccounting PASS; native survival/full-pack cases NOT RUN |
| Items always blank (ADR-014): no game path writes material/paid onto a stack; legacy payloads remain parseable | 07 | L2 + L3 | PASS (pickBlockIsBlank, blankPickupAndReplace, survivalBreakDropsBlankAndMaterial, waveLedgerDrops in `.cache/gt_ledger2.log`) |
| Break/sneak-wrench/swoop drops blank shape items + paid material refund; double break yields 2 blanks + refund stack | 07 | L2 + L3 | PASS (survivalBreakDropsBlankAndMaterial, blankPickupAndReplace, waveLedgerDrops all 106 shapes, doubleMergeLedger drops assert) |
| In-world paint consumes exactly 1 item + records 1 paid unit (config on); placement escrow charges once | 07 | L2 + L3 + L4 | PARTIAL: L2 itemPlaceAccounting/paintEconomics PASS; native survival journey NOT RUN |
| No matching item: application rejected without consuming shape/material | 07 | L2 + L3 + L4 | PARTIAL: L2 missing-payment/rollback tests PASS; native survival/full-pack journey NOT RUN |
| Ledger server-authoritative; forged client payload never trusted | 07 | L4 | NOT RUN |
| Config off: zero paid units on new applications; accounting survives reload, cycling, schematic; toggles preserve pre-existing credit, no minting | 07, 08 | L4 + L5 | NOT RUN |
| Creative: free, no refund; pick-block yields BLANK item; survival pick-block selects existing only, no spawn | 07 | L2 + L3 | PARTIAL: L2 creativeBreakRefundAndBlankPlace + pickBlockIsBlank PASS; native creative paint PASS; complete native pick-block/survival journey NOT RUN |
| Wrench one-click family cycle preserves material + orientation; doubled-slab conversion rejected; no loss/dup | 07 | L2 + L3 + L4 | PARTIAL: L2 wrenchCycleAndPickup PASS; complete native/full-pack journey NOT RUN |
| Sneak-wrench pickup returns blank items + material refund | 07 | L2 + L3 | PARTIAL: L2 blankPickupAndReplace PASS; complete native journey NOT RUN |
| Sneak + shape item on a shape = plain adjacent placement (no stored-paint gestures) | 07 | L2 | PASS (sneakPlaceAdjacent) |
| Contour Placer: LMB place consumes contour_blank, RMB swoop refunds blank+material, sneak+RMB selector, selection validated server-side, non-shape targets ignored | 07 | L2 | PASS (placerPlace/placerNoAmmo/placerSwoop incl. painted refund/placerSwoopNonShape/placerSelect in `.cache/gt_ledger2.log`) |
| Texture rotation config on/off both correct | 07, 08 | L3 + L5 | NOT RUN |
| Creative tab: exactly one neutral item per shape, sorted | 07 | L3 | NOT RUN |
| Moving contraption assemble/render/disassemble; real train carriage ride | 08 | L5 | NOT RUN |
| Place-adjacent vs modify-assembled distinguished; latter explicitly unsupported | 08 | L5 | NOT RUN |
| 90/180/270 rotation + mirror on asymmetric materials (oak_log, stairs) | 08 | L5 | NOT RUN |
| Schematicannon: capture imports no ledger as currency; consume-on requests shape units + 1 material/unit (double=2); consume-off requests 0; print ledger = items actually consumed; no dup | 08 | L2 + L5 | PARTIAL: L2 requirement surface PASS (schematicRequirements in `.cache/gt_wave49.log`: painted slab req = material x1, double slab = material x2 + 0 host extras (default covers slab-double), unpainted = NONE; writeSafe exports PaidUnits=hostUnits when painted+consume-on, 0 otherwise, strips item hints). Real cannon capture/print journey NOT RUN |
| SafeNBT keeps version/material/orientation, strips paid credit and unwanted components; printed ledger derives from actually consumed inputs | 08 | L2 + L5 | PARTIAL: L2 PASS (writeSafe: material/facing/top kept; PaidUnits exported = hostUnits iff painted+consumeMaterial, else 0 - ledger mirrors what the checklist charges; Item hint always stripped). Known boundary: printing a consume-on schematic under consumeMaterial=false config grants the ledgered paint uncharged (server-config edge). Real print journey NOT RUN |
| PACK: isolated RC2 copies identified under ADR-011 (catalog/side metadata, permitted official Create hash); baseline WITHOUT addon recorded first - failures documented, never blamed on addon or waived | 13 | L4 | BLOCKED: input filename sets and Create identity verified; server starts with errors; strict client crashes in CustomSkinLoader; modified bypass join is not an accepted baseline |
| PACK: dedicated pack server + 2 pack clients join with addon, zero regressions (effective loaded mods/configs captured per side) | 13 | L4 | PARTIAL: two instrumented clients joined and bounded BE sync passed on fixed jar; regression sweep and per-side config capture remain NOT RUN |
| PACK: Connector/ConnectorExtras present; JEI 19.57 recipe visibility; KubeJS reload + original Create recipe regressions | 13 | L4 | NOT RUN |
| PACK: all 3 shapes x 6 materials place/paint/cycle/break on pack runtime, screenshots+logs both clients | 13 | L4 | PARTIAL: instrumented paint matrix PASS on fixed jar (18 creative + 3 survival, incl. leaves) + bounded two-client BE sync + native place/break/drop trace PASS with correct tool (pack denies bare-hand drops for mineable/pickaxe - identical to create:andesite_casing); wrench cycle and strict placement coverage remain NOT RUN; see Pack-Diagnostic-Assessment |
| PACK: shaders OFF and Solas ON render profiles; Sodium/Iris never disabled; tinted/glass/leaves correctness; resource reload + Excalibur pack appearance | 13 | L4 | NOT RUN |
| PACK: train incl Threaded Trains; adjacent Create Connected geometry; Aeronautics assembly/render/disassembly | 13 | L4 + L5 | NOT RUN |
| PACK: Schematic Checker allow-list/item requirements verified, or explicit blocker recorded (entry is catalog `unverified:true`) | 13 | L4 + L5 | NOT RUN |
| PACK: world save/reload incl missing-material fixture; chunk remesh across repeated resource reloads | 13 | L4 | PARTIAL: same-world save/reload PASS on fixed jar (distinct material+paid states persist server+client); missing-material fixture and repeated resource-reload remesh NOT RUN |
| Gate: issue 13 result consumed; minimal clean profile reproduces the same matrix as separate environment (not pack proof) | 09 | L4 + L4m | NOT RUN |
| Save/reload + two-client sync on pack runtime | 09 | L4 | PASS (bounded instrumented): world save/reload persisted distinct material+paid states; second client observed identical BE state + live cross-client repaint; same-host offline-mode, not WAN/strict |
| JEI recipes visible with JEI; full function without JEI | 11 | L6 | PARTIAL: clean client/server runs without JEI PASS; JEI-on recipe visibility NOT RUN |
| Two original Ponder scenes; concise per-shape wrench tooltips | 11 | L3 | PARTIAL: placer Ponder scene implemented (`ContourPonderScenes.placer` + `placer.nbt`, registered via `ContourPonderPlugin`/`PonderIndex` on placer + blank) - registration compiles, in-client render verification NOT RUN; second scene not yet written; tooltips implemented, native inspection NOT RUN |
| Wave catalog (114 shapes): all blockstate variants resolve, all quads finite/in-bounds/correctly wound, material xform + item models + live sync | 12 | L3 | PASS (`runClientQA` + `-Dcreate_contour.renderSmoke`, `Contour QA` world: `[contour-smoke] COMPLETE passed=318503 failed=0 total=318503`, log `.cache/client_qa94.log`; zero missing-texture/model errors incl. the 3D placer item model; `PonderIndex: Registering Ponder Scenes` clean (ContourPonderPlugin/placer board compiled, `.cache/client_qa94.log`)) |
| Wave catalog visual review: 102-shape painted scene screenshots | 12 | L3 | PASS (`run/screenshots/wave-visual-{a,b,c,d,e,f,g}.png` from `runClientQA` visual stage, `.cache/client_qa84.log`; the QA platform is now catalog-sized (rows*6+2 deep) with the camera pulled back, so every shape lands on stone; earlier grass-spill caveat resolved) close-up confirms cylinder round column, arch semicircular band + open passage, vertical stairs L-corner, gutter trough, bracket corbel, pilaster half-column, stair corner L-step, sphere ball, cone point, capital stepped flare, bullnose convex edge round, cornice stepped crown, baluster turned vase profile, finial pointed knob, scotia mini cove, ogee S-sweep, torus closed ring + open hole, crenellation merlon teeth, barrel vault half-cylinder shell + gable cap, scaffold lattice + platform, gothic arch pointed opening, elbow quarter-torus bend + tube-cross-section mouths, handrail tilted rail + posts, newel turned post + knob, balustrade rail/baluster/post line, i-beam flange/web girder section, portcullis pointed bar grid, flange ring plate + stud bumps, buttress descending steps, arrow slit panel gap, dentil tooth row, tee crossed-tube junction + three mouths, palisade pointed post row, alternating quoin corner stones, triangular truss frame, sloped window sill, turned bollard post, mullion casement frame, coffer recessed panel, keystone tapered wedge, pedestal stand, lancet pointed window, valley V-flashing, pipe cross 4-way, pipe cap end plug, pediment stepped gable, chimney stack, half-timber frame + diagonal brace, spandrel corner triangle, arc wall quarter-annulus curve, rosette domed medallion, flying buttress pier + arc strut, coping wall cap, oculus open ring, awning sloped canopy, buffer stop plate + raked struts, smokestack flared funnel + open bore, semaphore blade + counterweight, pilot stepped wedge; wave-visual-g shows the wall sign's block-entity renderer drawing "CONTOUR / SIGNS / WORK" on the plate face in earlier captures; z-fighting of interior double quads and per-orientation material alignment not assessable from stills) |
| Catalog-wide GameTest matrix: rotate CW90 x4 + mirror x2 round-trip, wrench preserves material+paid on all wave shapes | 12 | L2 | PASS (144/144 required tests incl. placer set, ADR-014 blank-drop economy, wave-49+50 shapes + schematicRequirements + iron-variant redstone gating + layer/slice snow-style stack-merge QoL + sliding+folding door leaf/pairing + catwalk grate/rails, `.cache/gt_wave53.log`) incl. cone stepped collision + capital flare + bullnose stepped cover + baluster/finial lathe bands + scotia/ogee edge-profile covers + sign BE type/lines/cap/NBT round-trip + torus annulus-corner/hole/rim cover + crenellation merlon/crenel/machicolation geometry + barrel vault crown/foot/inverted cover + cog plate/teeth/axis geometry + wheel rim/hub/axis silhouette + scaffold posts/platform/isLadder + gothic arch wall/apex/opening cover + louver plate/slat/pitch geometry + elbow leg/bend cover across all 12 edges + handrail band/post/mirror geometry + newel plinth/shaft/knob bands + balustrade rail/baluster/post/run-swap geometry + i-beam flange/web/Y-flange section + portcullis bar/tip/strap/panel-swap geometry + flange strip/stud/bore/mirror cover + buttress band/mirror steps + arrow slit bar/sill/lintel/open-gap/panel-swap + dentil band/teeth/half-flip geometry + tee main/branch tubes on all 12 orientations + palisade post/tip/rail/panel-swap geometry + quoin alternating legs/cubes on all 12 edges + truss members/slope/panel-swap + sill slope/step/facing-flip + bollard 4-band profile on 3 axes + mullion frame/cross/open-pane + coffer frame/field on all 6 faces + keystone taper/panel-swap + pedestal 3-band profile on 3 axes + lancet jamb/head/opening + valley V steps + cross arm/closed-axis + cap stub/plug + pediment stepped rows + chimney bands + half-timber rail/stile/brace-cover counts + spandrel shrink/mirror + arc wall end/open/corner-swap + rosette plate/boss + flyer pier/abut/arc counts + coping seat/cap axis-swap + oculus band/center-bore/ring-coverage/axis-swap + awning segment/facing-swap + buffer plate/foot/facing-swap + smokestack skirt/barrel/rim/axis-swap + semaphore blade/mast/counterweight/facing-swap + pilot skid/tip/top rows, `.cache/gt_wave48.log`; `waveLedgerDrops` covers all 106 wave blocks) |
| Sign behavior: dedicated ContourSignBlockEntity (4 lines, sanitize 24-char cap, NBT/writeSafe persistence), SignTextPayload server-authoritative update, edit screen, BER text on plate face per facing | 12 | L2 | PASS (`signLinesRoundTrip` GameTest in `.cache/gt_wave25.log`; visual text evidence `wave-visual-g.png` from `.cache/client_qa49.log`; the edit-screen interaction path is exercised only by hand - the smoke does not click the UI) |
| Milestone-1 issues #3/#4: native `useItemOn` repaint route (dirt->stone on byte/slab/panel, offhand override, refunds) | GH #3 | L2 | PASS (`repaintNativeRoute` GameTest, 146/146 run 17:13) |
| Byte octant composition (ADR-016a): disjoint add/refuse, per-occupant paint+paid, union shape, 1 blank/occupant drops, per-occupant schematic requirement, save/load + `writeSafe` round-trip, item-route merge, wrench skips occupied octants | GH #4 | L2 | PASS (`byteComposition` GameTest, 146/146 run 17:13) |
| Ponder tutorial real-open path (`PonderUI.of(placer)` opens, not just registry) | GH #2 | L3 | PASS (`.cache/client_qa_m3.log`: `ponder placer=true blank=true nbt=true` + `ponder OPEN ok`; 318504/0 render smoke incl. byte extras model path; physical W-keypress is a keybind concern outside this evidence) |
| contour_layers resizable SIZE 1..8 (ADR-018): snow-style merge growth to 8 = full block, 2px/layer collision, size-scaled blank drops, whole-eighth material billing (size 8 = 1 item; sizes 1-7 free remainder), delta-billed place/merge, free regrow of paid cells, wrench top-layer removal preserving paid, schematic requirement + `writeSafe` proportional to size | GH #20 | L2 | PASS (`growthToFull`, `perSizeCollisionAndDrops`, `layerLedgerFractions`, `schematicLayers` GameTests; 155/155 required tests, `.cache/gt_i20.log`) |
|| Universal host occupant model (ADR-018): unified `Occupants` NBT + legacy `ByteExtras`/`PanelExtras` migration, byte+panel and byte+board and panel+board co-residence where disjoint, geometric-overlap rejection (board shell vs occupied octant, pane plane vs byte host), item-route cross-kind merge (board item onto byte cell), unified multi-kind drops + schematic requirement | GH #22 | L2 | PASS (`bytePlusPanelCoResidence`, `bytePlusBoardCoResidence`, `panelPlusBoardCoResidence`, `geometricOverlapRejected`, `legacyNbtMigration`, `unifiedDropsMultiKind` GameTests in `ContourUniversalHostGameTests`; 173/173 required tests, `logs/gametest-unihost.log`) |

## Evidence record template

Copy per executed case (fill every field; artifacts go under
`docs/evidence/` whose manifest is tracked and bulk captures ignored):

```text
Case id:          <requirement row + variant>
Result:           PASS | FAIL | UNSUPPORTED
Command/entry:    <exact command or in-game action>
Environment:      <MC/NeoForge/Create/addon versions, profile, dist>
World fixture:    <world name/version or schematic id>
Action:           <steps performed>
Expected:         <contract expectation>
Actual:           <observed result>
Artifacts:        <screenshot path> <log path> <jar SHA-256> <recording path>
Notes:            <assumptions, flakes, follow-up issue>
```

## Rules

- A unit test, GameTest, or compile profile is never a substitute for the
  L3/L4/L5 evidence the gate requires.
- Pack-proof isolation: L4 pack cases run only on isolated copies of the
  RC2 client and server runtime. Never mutate the original modpack repo,
  its tracked worlds, or live servers; any live/external server action
  requires explicit owner permission recorded in the case evidence.
- `UNSUPPORTED` is a recorded, blocking outcome where the matrix marks a
  case required (M2 gate) - not a skip.
- MC Pilot (issue 09) must only send input to the focused target window
  (user32 fallback); never launch or steal focus from unrelated apps.

## v0.4.0 client QA evidence (2026-11-14)

- runClientQA: `[contour-smoke] COMPLETE passed=319575 failed=0 total=319575`;
  continuation gallery rebuilt with 10 groups (7 legacy + slopelayer,
  board, cogwheel); 10/10 `continuum-*` captures in `run/screenshots/`;
  `ponder OPEN ok`. Evidence: `run/logs/latest.log` @21:10-21:24.
  Re-run 2026-11-15 on the gap-fix build: same
  `passed=319575 failed=0` under both runClientQA and
  runClientQAnoBlend; `runGameTestServer`:
  `173 GAME TESTS COMPLETE`, `All 173 required tests passed`
  (`run-gametest/logs/latest.log` @03:22).
- Edge blending (#19): VERIFIED by fixed-camera A/B pixel diff on the
  SAME build (2026-11-15). New test-only switch
  `-Dcreate_contour.noEdgeBlend=true` early-returns
  `ContourModel.blendBoundaryQuads`; run config `clientQAnoBlend`
  (task `runClientQAnoBlend`) sets it - confirmed present in
  `build/moddev/clientQAnoBlendRunVmArgs.txt`. Captures:
  `.cache/qa_after_blend/` (runClientQA) vs `.cache/qa_after_noblend/`
  (runClientQAnoBlend), same world + deterministic gallery camera.
  Raw whole-frame diffs are dominated by ambient animation noise
  (sky/water/light shimmer), but at delta>40 the signal is 100%
  seam-localized - every strong-diff pixel in every pair sits in the
  y=155..190 seam band, zero outside:

  | pair | differing px (any) | strong-diff px (>40), all in seam band |
  |---|---|---|
  | slope-slab | 89575 (21.85%) | 150 |
  | byte-pair | 59834 (14.60%) | 159 |
  | panel-stone | 46337 (11.30%) | 159 |
  | stairs-slab | 34445 (8.40%) | 149 |
  | round-slope | 22984 (5.61%) | 158 |
  | panel-bytes | 19888 (4.85%) | 149 |
  | vslab-byte | 12156 (2.97%) | 147 |

  Honest caveat: blending changes only ~150 pixels per pair at
  gallery distance; the effect is real and exactly where the issue-#19
  remap operates (block-edge UV re-sampling), but subtle at this zoom.
- Slope layer (#21): SIZE=4 + SIZE=8 stacks render (continuum-slopelayer.png).
- Board (#24): per-face 1px sheets render (continuum-board.png).
- Cogwheel (#23): RESOLVED 2026-11-15. Root cause was twofold:
  (a) Flywheel's BlockModelBuilder/BakedModelBufferer path silently
  produced a SimpleModel with zero meshes for this model (direct
  getQuads and direct tesselateBlock both emitted geometry;
  md=verts=216); fixed by tessellating into MeshData directly and
  converting to a Flywheel SimpleQuadMesh locally (public API only).
  (b) the mesh was baked against a full-DARK virtual getter, so the
  painted mesh rendered near-black (~rgb(8,7,4)); switched to
  createFullBright() so instance relighting supplies real light.
  Separately, the gallery's plain level.getBlockEntity raced the
  just-placed BE and silently skipped the paint payload; switched to
  LevelChunk EntityCreationType.IMMEDIATE lookup.
  Verified: `[contour-cog] visual created pos=BlockPos{x=176,y=-60,
  z=112} mat=Block{minecraft:oak_planks} meshes=1` (paint payload
  applied before visual creation); `continuum-cogwheel.png` shows the
  lit oak-plank cog; kinetic spin via RotatingInstance + GameTest
  `cogwheelKinetic` (1:1 speed, counter-rotation).

## v0.4.2 placement preview evidence (issue #32, 2026-11-16)

- `./gradlew --offline compileJava`: BUILD SUCCESSFUL (4 existing
  EventBusSubscriber deprecation warnings only).
- `./gradlew --offline runClientQA`: `[contour-smoke] COMPLETE
  passed=319575 failed=0 total=319575`; smoke stages 20-27 hold the
  placer gun / shape item and aim at a staged stone target so the
  preview renders. Evidence: `run/logs/latest.log` @15:30,
  `run/screenshots/`:
  - `placer-firstperson.png` - gun held in first person; the selected
    shape icon renders on the gun's angled back screen via the
    NeoForge BEWLR (`[contour-smoke] placer customRenderer=true`
    proves `isCustomRenderer()` dispatch; the crosshair HUD layer is
    deleted, so nothing draws beside the cursor).
  - `preview-gun-slope.png` - pale-blue chevron decal on the clicked
    face + translucent ghost fill + white outline of the resolved
    slope state.
  - `preview-shape-stairs.png` - same for the stairs shape item.
  - `preview-board-face.png` - board item: decal aims along the
    inward clicked-face normal (boards have six face flags, no
    facing property).
- `./gradlew --offline runGameTestServer --console=plain -q`:
  `173 GAME TESTS COMPLETE`, `All 173 required tests passed`.
  Evidence: `run-gametest/logs/latest.log` @15:35.
- Known limits: the preview resolves the state through the same
  placement contexts the gestures use (`ContourPlaceContext` for
  shape items, the gun's own face-center `BlockPlaceContext`) but is
  client-side only; server-side item-economy edge cases are not
  previewed. Ghost fill uses a no-depth-write translucent render
  type and the decal uses `rendertype_text` at full-bright UV2 so
  both stay readable; the screen icon is small by design (~3px on
  the model's screen).

## Handheld tools evidence (issue #36, 2026-12-21)

- CI run 50769788856 (PR #37, GitHub Actions, ubuntu-latest):
  `./gradlew build` BUILD SUCCESSFUL; `./gradlew runGameTestServer`:
  `178 GAME TESTS COMPLETE`, `All 178 required tests passed` (173
  previous + 5 `ContourTextureGunGameTests`: load from blocks, paint +
  refund, strip + refund, empty-gun RMB strip in creative, byte
  occupant targeting).
- Same run, job "In-game tool screenshots (xvfb)": real NeoForge dev
  client under xvfb + Mesa llvmpipe, `./gradlew runToolShots`
  (`-Dcreate_contour.toolShots=true`). Log:
  `[contour-toolshots] paint=SUCCESS strip=SUCCESS paint2=SUCCESS
  materials=minecraft:oak_planks,create:copycat_base,minecraft:copper_block`
  then `COMPLETE`. Captures (uploaded as the `tool-screenshots`
  artifact): `tool-placer-firstperson`, `tool-texturegun-firstperson`,
  `tool-texturegun-firstperson-kick`, `tool-placer-thirdperson`,
  `tool-texturegun-thirdperson`, `tool-thirdperson-side`, `tool-gui`,
  `tool-paint-before`, `tool-paint-after`.
- Found in game and fixed: the placer's wrapper model returned the
  wrapped model from `applyTransform`, so ItemRenderer never reached
  the custom renderer (the issue #32 screen icon never drew); the
  paint cube in the tank was hidden by the glass until both were drawn
  in one translucent batch; coplanar cog plates z-fought.
- NOT RUN: multiplayer (dedicated server + remote client) gesture
  check, RC2 pack profile, left-hand/offhand visuals, JEI recipe view.

## 1.0.0 evidence (2026-12-22)

All on Minecraft 1.21.1, NeoForge 21.1.248, Create 6.0.10, Java 21, in a
Linux container without a GPU (Mesa llvmpipe).

| What | How | Result |
| --- | --- | --- |
| GameTest suite | `./gradlew runGameTestServer` | 206 of 206 passed |
| Turning | `turnsAddUp`: every block state of every shape, no turn and no mirror change nothing, two quarter turns equal a half turn | PASS |
| Contraptions | `everyShapeRidesABearing`: each painted shape assembled and disassembled on a real mechanical bearing, block state and block entity data compared | PASS |
| Schematics | `everyShapePrintsFromASchematic`: Create's `BlockHelper.prepareBlockEntityData` and `placeSchematicBlock`, the calls a schematicannon makes | PASS |
| Stonecutting | `stonecutterMakesEveryPieceFromEveryPiece` | PASS |
| Permissions | `adventurePlayersCannotRepaint` | PASS |
| Client visuals | `./gradlew runToolShots`: tools, placer screen and search, signs, gates, levers, Ponder scenes, and a check that every Ponder line is in en_us | COMPLETE, no missing text, screenshots looked at |
| Dedicated server | Release jar on an installed NeoForge server with Create | boots, 468 painted shapes placed and read back |
| Beside other mods | Same, with 50 mods, among them Sable, Create Aeronautics, Steam n Rails, Create Connected, Create Deco, Big Cannons, FramedBlocks, Supplementaries, Amendments, Diagonal Fences/Walls/Windows, Lithium, ModernFix, FerriteCore, KubeJS, EMI, WorldEdit | boots, 468 painted shapes placed, and identical after a restart |
| Upgrade | World filled on 0.5.0-alpha, opened with 1.0.0 | 468 of 468 block entities identical |
| Two players | `tools/two_players.sh`: two real clients on a dedicated server paint, write a sign and open a door, each waits to see the other's change | PASS |
| Memory | HeapHammer 1.2.4, see below | no leak found |

### Reading the memory runs

HeapHammer reported PASS for every run, but the first ones grew by a
steady 0.05 MB per cycle, so the heap was dumped. The objects were held
by `Level.freshBlockEntities`, NeoForge's queue of newly added block
entities. It is emptied when the world ticks, and a server without
players or forced chunks stops ticking a world after 300 ticks. Vanilla
block entities grew at the same rate (0.0498 MB per cycle) under the same
conditions, and the queue dropped from 10,404 Contour objects to 0 on the
first tick after `/forceload add`. Run memory tests with one chunk force
loaded, or with a player online.

| Run, world kept awake with one forced chunk | Cycles | Heap after GC |
| --- | --- | --- |
| Place and remove 100 Contour block entities per cycle, Create only | 150 | 260.11 to 260.14 MB, 0.0002 MB per cycle |
| Load and unload the chunks holding 468 painted shapes, beside 50 mods | 60 | no upward trend; steps of a few MB up and one of 68 MB down |
| Same as the first, vanilla block entities, as a control | 40 | 0.0002 MB per cycle |

### Added for 1.0.1 (2026-12-22)

1.0.0 drew only the first piece of a shared block and no paint on boards.
The GameTests read the stored data, so they passed. `runToolShots` now
builds a byte, panel, pane and board cell with several paints, collects
the quads a chunk would draw and stops without `COMPLETE` when a piece is
missing, which fails the CI job. It also photographs the same cells and a
sign on a running mechanical bearing (`shapes-shared`, `shapes-riding`).
Result on 1.0.1: COMPLETE, both pictures checked by eye; 206 of 206
GameTests pass.

### Added after 1.0.1 (2026-12-22, same versions unless noted)

| What | How | Result |
| --- | --- | --- |
| Train | `everyShapeTakesTheTrain`: a real train takes 121 blocks, every shape painted, to a station 40 blocks away; block state and block entity data compared, no drops | PASS |
| Schematicannon | `aSchematicannonPrintsEveryShape`: saves a schematic of every painted shape, a double slab and a shared block, fires a real cannon fed by barrels holding exactly what its checklist asks for, compares, then breaks the print | PASS: 123 blocks from 380 items, barrels empty, the same 380 items back |
| GameTest suite | `./gradlew runGameTestServer` | 208 of 208 passed |
| Sodium 0.8.15 with Iris 1.8.14-beta.1 | `./gradlew runToolShots -Pneoforge_pack=21.1.268` with both jars in `run-toolshots/mods` (this Sodium needs NeoForge 21.1.262) | COMPLETE, pictures of the shapes, shared blocks and a turning contraption match those without them |

### Added for 1.0.2 (2026-12-22)

Placing into the free part of a shared block did nothing when the player
aimed at the floor behind it. The older tests clicked points inside the
block, which no crosshair can hit, so they passed.

| What | How | Result |
| --- | --- | --- |
| Aiming | `ContourAimGameTests`: a line from the eye picks the surface. Eight bytes fill one block from above and from all six sides; byte panels, half panels, boards and panes lie on the surface aimed at; paint is charged once; no room, a pig in the way or a refusing claim mod leave the piece in hand | PASS. Before the fix all 5 failed |
| GameTest suite | `./gradlew runGameTestServer` | 213 of 213 passed |
| Client | `./gradlew runToolShots`: aims the crosshair, right-clicks four bytes into one block, counts them on the client after each click, photographs the preview by hand and with the placer (`fill-*`) | COMPLETE, 4 of 4 bytes, pictures checked by eye (run from stage 60) |

### Added for 1.1.0 (2026-12-26)

Real server: NeoForge 21.1.248 with Create 6.0.10-280 and Contour only,
real client connected to it, both on software rendering.

| What | How | Result |
| --- | --- | --- |
| Settings | `ContourConfigGameTests`: defaults are the 1.0.2 rules, each setting does what its comment says, the command lists, changes, saves and refuses nonsense | PASS |
| GameTest suite | `./gradlew runGameTestServer` | 222 of 222 passed |
| Old file | a 1.0.2 file with `consumeMaterial = false` | value kept, new sections added |
| Live changes | command from chat, console and a command block, and a file edit, with the client online | client knew at once without rejoining; values still there after a restart |
| Bans and prices | ghost block placed, then banned and tried again; price 3; placer off | refused with a message and nothing used up; 3 blanks taken; nothing placed |
| Many changes at once | 54 rounds of 8 commands without a pause and with 10 to 60 ms between them, file compared after each round | 432 changes, none lost |
| LuckPerms 5.4.150 | join with `config` granted to a non-operator, `placer` denied and allowed again | player joins, command usable, placer refused and then works (2 blanks at price 2) |
| Client looks | `./gradlew runToolShots` with a red preview at 70 percent, no arrow, no tool icons, no blending | COMPLETE, pictures checked by eye |

Use LuckPerms 5.4.150 on NeoForge 1.21.1. 5.4.140 drops every join there
by itself (LuckPerms issue 4235).

### Added for 1.1.1 (2026-12-26)

Shader packs: NeoForge 21.1.248, Create 6.0.10-280, Sodium 0.8.13, Iris
1.8.14-beta.1, software rendering at 854 x 480. The same scene was
photographed without mods and with Complementary Reimagined r5.10.1, BSL
10.1.10 and MakeUp Ultra Fast 9.6b, by day and at midnight: all shapes with
six paints, shapes beside the vanilla block of the same paint, painted cogs
in a row with Create's, the placement preview on white, dark and shared
blocks, both tools in first person and on armor stands.

| What | Result |
| --- | --- |
| Shapes | same look and shadows as the vanilla blocks beside them, also glowstone, leaves and stained glass paint |
| Painted cogwheels | FAULT, fixed: full light in the mesh, visible without shaders too. Now as dark as Create's cogs, also after a repaint |
| Texture Gun tank | FAULT, fixed: the paint cube shared a batch with the glass and disappeared, fully with BSL, in part with the others and at some angles without shaders |
| Placement preview | drawn at the right spot with fill, arrow and outline in all three |
| `runToolShots` | COMPLETE; new last step measures a painted cogwheel at midnight: red 45, with the old code 152 and a failed run |

Not ours:

- Shader packs tint and light the preview, so its blue turns grey or white
  and on bright ground it is paler than without shaders.
- They give full-bright parts a warm tone: the Placer's screen and lamps.
- Turning cogs, Create's own as well, cast no shadow with Iris alone. With
  Colorwheel 1.3.3 both cast one.

### NOT RUN

- The full Rustic Craft 2 pack.
