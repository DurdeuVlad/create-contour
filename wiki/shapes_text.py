"""What the wiki says about each of the 117 shapes. The key is the block id without `contour_`.

(sentence, how it is placed, view). The view is the angle of the drawing in degrees; 45 when left out.
How often the wrench turns a shape is counted from the game and stands in content/shapes.json.
"""
AXIS = "Runs straight away from the face you click."
LOOK = "Turns to where you look."
WALL = "Turns to the wall you click. On the floor, to where you look."
EDGE = "Goes to the edge nearest to your click."
CORNER = "Goes to the corner nearest to your click."
FACE = "Lies flat on the face you click: floor, wall or ceiling."
OUT = "Points away from the face you click."
FLIP = "Turns to where you look. Click a ceiling, or the upper half of a wall, to put it upside down."
CFLIP = "Goes to the corner nearest to your click. Click a ceiling, or the upper half of a wall, to put it upside down."
JOIN = "Joins its neighbours by itself."
FREE = ""

FAMILIES = {
 "slopes": {
  "slope": ("A ramp of 45 degrees, from the floor to full height. The first piece of every roof.", FLIP),
  "half_slope": ("The same ramp, but only half a block high. For flat roofs and driveways.", FLIP),
  "corner_slope": ("The outer corner where two roof sides meet.", CFLIP),
  "inner_slope": ("The inner corner where two roof sides meet.", CFLIP),
  "slope_layer": ("A slope in eight thin slices. Click it with another one and it grows. Eight are a full slope.", "The high side is where you look."),
  "ridge": ("A steep roof on its own, one block wide.", LOOK),
  "valley": ("Two sheets that fall to the middle. For the line where two roofs meet.", LOOK),
  "pyramid": ("Four sides that meet at a point. The top of a post or a small tower.", "Click a ceiling, or the upper half of a wall, to hang it."),
  "cone": ("A round spire. Also a spike or an icicle.", OUT),
  "dome": ("Half a ball. A cupola, or a big rivet.", FACE),
  "sphere": ("A ball that touches all six sides of its block.", FREE),
  "round_corner": ("The rounded corner of a big ball. Eight of them make one that is two blocks wide.", CORNER),
  "truss": ("The wooden triangle under a roof, open between the beams.", WALL),
  "pediment": ("The stepped triangle above a door or a temple front.", LOOK),
  "awning": ("A thin sloped sheet that keeps the rain off a shop window.", "Hangs on the wall you click."),
  "chimney": ("A foot, a shaft and a lip.", "Stands upright when you look steeply up or down, otherwise it lies along your view."),
 },
 "steps": {
  "slab": ("Half a block. Two with the same paint make a full one.", "Goes to the lower or upper half, where you click."),
  "vertical_slab": ("Half a block, standing.", "Stands against the face you click."),
  "stairs": ("Stairs that form corners by themselves, also with the stairs of the game.", FLIP),
  "stair_corner": ("Only the corner piece of a stair, inner or outer.", CORNER + " Sneak for the inner corner."),
  "vertical_stairs": ("A stair on its side: an L from floor to ceiling.", LOOK, 135),
  "vertical_step": ("A thin back with one step in front.", WALL, 225),
  "beam": ("A bar, half a block high and half a block deep.", "Lies in the direction of the face you click."),
  "layers": ("Plates of 2 pixels, like snow. Click them with another one to add a layer. Eight are a full block.", FREE),
  "half_layer": ("The same with 1 pixel. Eight are half a block.", FREE),
  "slice": ("Layers for walls and ceilings, 2 pixels each, up to a full block.", "Grows out of the face you click."),
  "corner_slice": ("A strip in the corner of the block. The wrench makes it thicker, in four steps.", LOOK + " Sneak to turn it around.", 315),
  "notch": ("A full block with one corner cut out.", CORNER, 225),
 },
 "walls": {
  "wall": ("A thin wall with a post. It also joins walls and gates of the game and of other mods.", JOIN),
  "fence": ("A post with two rails. Nobody can jump over it.", JOIN),
  "fence_gate": ("Opens with a click or with redstone.", LOOK),
  "balustrade": ("A railing for balconies and terraces.", LOOK),
  "handrail": ("A sloped rail that follows a stair.", "Rises to where you look."),
  "catwalk": ("A floor sheet with a low rail on both sides.", LOOK),
  "lattice": ("A thin grid, for climbing roses that do not climb.", FACE),
  "palisade": ("Pointed logs with two rails.", WALL),
  "portcullis": ("The iron gate of a castle. It does not open.", WALL),
  "crenellation": ("The teeth on top of a castle wall. Hung under an edge, it is the part guards drop things from.", "Faces the wall you click, or away from you. Click a ceiling, or the lower half of a wall, to hang it."),
  "buttress": ("Steps that lean against a wall and hold it up.", WALL, 225),
  "flying_buttress": ("The same for cathedrals: a pier and an arch to the wall.", "Leans on the wall you click."),
  "arc_wall": ("A quarter of a round wall. Four make a small round tower.", CORNER, 225),
  "coping": ("The flat cap on top of a wall.", LOOK),
  "half_timber": ("A frame with one diagonal beam, for old town houses. The wrench also flips the diagonal.", LOOK),
  "scaffold": ("Four posts and a platform. You can climb it from every side and stand on top.", FREE),
  "ladder": ("A plate you can climb. It needs a solid block behind it.", "Hangs on the wall you click.", 225),
 },
 "openings": {
  "arch": ("A round arch, one block wide. You can walk through.", LOOK),
  "gothic_arch": ("A pointed arch.", LOOK),
  "keystone": ("The wedge at the top of an arch.", WALL),
  "spandrel": ("Fills the corner beside an arch or under a stair.", LOOK),
  "barrel_vault": ("A half round roof. Hung from above, it makes a curved ceiling.", "Runs along the wall you click. Click a ceiling, or the upper half of a wall, to hang it."),
  "oculus": ("A round window frame.", "Faces you, also from above."),
  "lancet": ("A narrow window with a pointed top.", WALL),
  "arrow_slit": ("A wall with a narrow slit.", WALL),
  "mullion": ("A window frame with a cross.", WALL),
  "sill": ("The sloped ledge under a window.", "Sits at the wall you click."),
  "louver": ("A plate with four tilted slats in front, for vents.", OUT, 225),
  "pane": ("Thin like a glass pane. It also joins panes and bars of the game.", JOIN),
  "one_way": ("You can look through from one side. From the other sides it is a full block. You can't walk through.", "The see-through side is yours.", 315),
  "door": ("Two blocks high. Opens with a click or with redstone.", "The hinge is on the side you click."),
  "iron_door": ("The same, but only redstone opens it.", "The hinge is on the side you click."),
  "sliding_door": ("Slides to the side.", "Slides to the side you click."),
  "folding_door": ("Folds to half its width.", "Folds to the side you click."),
  "trapdoor": ("Opens with a click or with redstone.", FLIP),
  "iron_trapdoor": ("The same, but only redstone opens it.", FLIP),
 },
 "columns": {
  "post": ("A square bar, 8 pixels thick.", AXIS),
  "rod": ("A thin bar, 4 pixels thick.", AXIS),
  "pillar": ("A post with a wider top and bottom.", AXIS),
  "cylinder": ("A round column, 12 pixels thick.", AXIS),
  "pilaster": ("Half a column on a wall.", "Bulges out of the wall you click.", 225),
  "capital": ("The wide head of a column. Turned over, it is the foot.", OUT),
  "pedestal": ("A square stand for a statue.", AXIS),
  "baluster": ("A small turned post in the form of a vase.", AXIS),
  "newel": ("The thick post at the end of a stair rail.", AXIS),
  "bollard": ("A heavy round post for docks and streets.", AXIS),
  "finial": ("The knob on top of a post or a roof.", OUT),
  "bracket": ("A plate on the wall with an arm, to hold a shelf or a balcony. The wrench flips the arm up or down.", "Sits on the wall you click, arm up or down, where you click.", 225),
  "i_beam": ("A steel beam.", AXIS),
  "frame": ("Only the twelve edges of a block.", FREE),
 },
 "trim": {
  "trim": ("A plain strip along one edge: skirting boards, corner boards.", EDGE),
  "cornice": ("Four steps between wall and ceiling.", "Turns to the wall you click. Click the upper half of the wall for the ceiling."),
  "dentil": ("A row of teeth under the edge of a roof.", WALL, 225),
  "quarter_round": ("A big quarter of a circle along one edge.", EDGE),
  "bullnose": ("A full block with one rounded edge.", EDGE, 135),
  "scotia": ("A small round strip along one edge.", EDGE),
  "ogee": ("A strip with an S curve.", EDGE),
  "quoin": ("Long and short stones along a corner, one after the other.", EDGE),
  "coffer": ("A sunken panel for grand ceilings.", FACE),
  "rosette": ("A round ornament, for example above a chandelier.", FACE),
  "torus": ("A ring.", AXIS),
 },
 "pieces": {
  "byte": ("An eighth of a block. Up to eight fit into one block, each with its own paint.", CORNER),
  "panel": ("A plate of 2 pixels. It goes flat on a face, along an edge, through the middle, or diagonally across the block.", "Near the rim of the face it hugs that edge, in the middle it stands in the middle."),
  "half_panel": ("Half of such a plate. The wrench moves it to the other half.", "Goes to the half of the face you click."),
  "byte_panel": ("A quarter of a face, 1 pixel thick.", "Goes to the quarter of the face you click."),
  "flat_pane": ("A sheet through the middle of the block. Up to three cross each other in one block.", FREE),
  "board": ("A sheet of 1 pixel on a face. Six fit into one block, one on each side. The wrench takes off the one you click.", FACE),
 },
 "pipes": {
  "tube": ("A square pipe you can look through.", AXIS),
  "gutter": ("Open on one side: a gutter, or a chute when it stands.", "Runs along the wall you click. Sneak to make it stand."),
  "elbow": ("A bend of a round pipe.", EDGE),
  "tee": ("A round pipe with one branch.", "Runs away from the face you click, and the branch goes to where you look."),
  "cross": ("Two round pipes that cross.", "Lies flat on the face you click."),
  "flange": ("The ring with bolts where a pipe meets a wall.", FACE),
  "pipe_cap": ("Closes the end of a round pipe.", LOOK),
 },
 "rail": {
  "cogwheel": ("A real small cogwheel of Create. It meshes, drives shafts and turns, in any paint.", "Like Create's own cogwheel."),
  "cog": ("Looks like a cogwheel and stands still. For clocks and walls.", AXIS),
  "wheel": ("A wheel with four spokes.", AXIS),
  "chain": ("Four links of a chain.", AXIS),
  "buffer": ("The bumper at the end of a track.", WALL, 315),
  "pilot": ("The cowcatcher in front of an old locomotive.", WALL, 135),
  "smokestack": ("The funnel of a steam engine.", AXIS),
  "semaphore": ("The arm of an old railway signal. It does not move.", WALL, 225),
 },
 "use": {
  "lamp": ("Lights up with redstone, as bright as a lamp can be: 15.", FREE),
  "torch": ("Gives light 14 without redstone. Only the look of the stick changes.", "On the floor or on a wall."),
  "lever": ("A lever, on floors, walls and ceilings.", FACE),
  "button": ("A button. Your server can set [how long it stays pressed](../servers/settings.md#redstonebuttonpressticks).", FACE),
  "pressure_plate": ("Reacts to players and mobs. Your server can [change that](../servers/settings.md#redstonepressureplatetrigger).", "Needs a solid block below."),
  "sign": ("Click it with an empty hand to write four lines. Dyes and glow ink work.", FACE),
  "ghost": ("Looks like a full block, and you walk right through. For secret doors.", FREE),
 },
}

# What is not as it should be in the released version
FAULTS = {
 "pyramid": "In version 1.1.1 four thin triangles stand around it, one on each side of the block.",
 "crenellation": "The wrench skips one of the four directions. Break it and place it again to face that way.",
 "cornice": "The wrench skips one of the four directions. Break it and place it again to face that way.",
}
