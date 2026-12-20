# Promo screenshot capture

How the CurseForge gallery screenshots for Create: Contour are taken. Scenes are
built by commands, so every shot can be retaken after a change.

## Scenes

`gen_datapack.py` writes the `promo_contour` datapack (functions in
`data/promo/function/`). Each `shotN_*` function clears the stage, builds the
scene and teleports the player to the camera position.

| Function | Gallery card | HUD |
| --- | --- | --- |
| `promo:shot1_matrix` | 8 shapes x 5 materials | hidden (F1) |
| `promo:shot2_placer` | Contour Placer in hand | visible, chat cleared |
| `promo:shot3_pavilion` | Pavilion built only from Contour shapes | hidden (F1) |
| `promo:shot4_before_after` | Same facade, blank vs painted | hidden (F1) |

## Client settings

`run/options.txt` keys: `fov:0.0` (70), `guiScale:3`, `renderDistance:16`,
`pauseOnLostFocus:false`, `onboardAccessibility:false`, `tutorialStep:none`.
Fullscreen (F11), default resource pack, no shaders.

## Steps

1. `gradlew runClient`.
2. Singleplayer, Create New World named `promo`: Game Mode Creative, World Type Superflat (Classic Flat).
3. Copy `promo_contour/` into `run/saves/promo/datapacks/`, then run `/reload`.
4. Per shot: `/function promo:<name>`, wait 3 s for chunks, F1 (if HUD hidden), F2, F1.
5. Screenshots land in `run/screenshots/`.

## Full-mod scenes (round 2)

`cat1`..`cat4` show every shape (default state, one material per page; names per page in
`promo_contour/catalogue.txt`). `layers`, `water`, `doors`, `orient` (Create wrench in hand,
HUD visible), `cogs` (painted Contour cogwheels on a creative motor), `medieval`, `industrial`.
Run each function twice, 1 s apart, so the camera lands on its barrier.
