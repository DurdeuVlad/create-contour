#!/usr/bin/env python3
"""Generate the Contour handheld tool models and textures.

Original procedural art for Create: Contour (MIT). Every element of the
Contour Placer and the Contour Texture Gun is declared below as a box
with a material; this script packs each face into a per-tool texture
atlas at one texel per model pixel, paints the face with the material's
bevel/shading rules, and writes the item model JSON files:

  models/item/<tool>.json            base model (solid parts)
  models/item/<tool>/glow.json       parts drawn full-bright
  models/item/<tool>/spin.json       the part the renderer spins
  models/item/<tool>/glass.json      translucent parts (texture gun only)
  textures/item/<tool>.png           the shared atlas

No pixels are copied from Create or any other mod: the palette and every
shape are authored here. Run from the repository root:

  python3 tools/gen_tool_models.py
"""
import json
import math
import os
import random

from PIL import Image

ASSETS = "src/main/resources/assets/create_contour"
ATLAS = 64  # atlas edge in texels; uv unit = ATLAS / 16 texels

# --- palette (original) -------------------------------------------------

def hexc(s, a=255):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)

PAL = {
    "brass": [hexc("#FBE7A1"), hexc("#EBC062"), hexc("#CF9A3E"),
              hexc("#9C6B2C"), hexc("#66421D")],
    "andesite": [hexc("#D4D6CC"), hexc("#B0B3A7"), hexc("#94978C"),
                 hexc("#6E7168"), hexc("#4B4D47")],
    "copper": [hexc("#F7B489"), hexc("#E08B57"), hexc("#C26A3B"),
               hexc("#8E4826"), hexc("#5E2E17")],
    "steel": [hexc("#7C8594"), hexc("#5C6370"), hexc("#454B56"),
              hexc("#2F333B"), hexc("#1C1F24")],
    "wood": [hexc("#B07A45"), hexc("#916238"), hexc("#764C2B"),
             hexc("#5A3820"), hexc("#3E2615")],
    "blank": [hexc("#B3ACA2"), hexc("#9C958B"), hexc("#888178"),
              hexc("#6D675F"), hexc("#55504A")],
}
GLOW = [hexc("#E6FFFB"), hexc("#8CF7EA"), hexc("#3FD9C9"), hexc("#1E9C92")]
SCREEN = [hexc("#0A1B1E"), hexc("#10292C"), hexc("#163538")]
GLASS = [hexc("#E8F7FB", 45), hexc("#F4FDFF", 140), hexc("#BFE3EC", 100)]
DIAL = [hexc("#F1EEE4"), hexc("#D8D3C4"), hexc("#C0392B"), hexc("#2A2A2A")]
CLEAR = (0, 0, 0, 0)

# --- elements -------------------------------------------------------------

class El:
    def __init__(self, frm, to, mat, rot=None, faces=None, layer="base",
                 paint=None, seed=0):
        self.frm = list(frm)
        self.to = list(to)
        self.mat = mat
        self.rot = rot  # (axis, angle, origin)
        self.faces = faces or ["north", "south", "east", "west", "up", "down"]
        self.layer = layer
        self.paint = paint or {}  # face -> painter override
        self.seed = seed

    def face_size(self, face):
        dx = self.to[0] - self.frm[0]
        dy = self.to[1] - self.frm[1]
        dz = self.to[2] - self.frm[2]
        return {
            "north": (dx, dy), "south": (dx, dy),
            "east": (dz, dy), "west": (dz, dy),
            "up": (dx, dz), "down": (dx, dz),
        }[face]


def shade_index(face):
    # light from the top: up faces brightest, down faces darkest
    return {"up": -1, "down": 1}.get(face, 0)


def plate(mat):
    """Bevelled plate: light top/left edge, dark bottom/right edge."""
    def p(w, h, face, rng):
        c = PAL[mat]
        s = shade_index(face)
        base = c[min(4, max(0, 2 + s))]
        img = [[base for _ in range(w)] for _ in range(h)]
        for y in range(h):
            for x in range(w):
                if rng.random() < 0.10:
                    img[y][x] = c[min(4, max(0, 2 + s + rng.choice((-1, 1))))]
        if w >= 3 and h >= 3:
            for x in range(w):
                img[0][x] = c[max(0, 1 + s)]
                img[h - 1][x] = c[min(4, 3 + s)]
            for y in range(h):
                img[y][0] = c[max(0, 1 + s)]
                img[y][w - 1] = c[min(4, 3 + s)]
            img[0][0] = c[0]
        elif h >= 2:
            for x in range(w):
                img[0][x] = c[max(0, 1 + s)]
        return img
    return p


def brass_band():
    """Brass with a polished centre band and corner rivets on big faces."""
    inner = plate("brass")
    def p(w, h, face, rng):
        img = inner(w, h, face, rng)
        c = PAL["brass"]
        if h >= 4 and face not in ("up", "down"):
            mid = h // 2
            for x in range(1, w - 1):
                img[mid - 1][x] = c[1]
        if w >= 5 and h >= 4:
            for (x, y) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
                img[y][x] = c[0] if y == 1 else c[3]
        return img
    return p


def grip():
    """Wrapped wooden grip: alternating bands every two texels."""
    def p(w, h, face, rng):
        c = PAL["wood"]
        img = []
        for y in range(h):
            row = []
            for x in range(w):
                band = (y // 2) % 2
                col = c[2] if band == 0 else c[3]
                if y % 2 == 0 and band == 0:
                    col = c[1]
                if x == 0:
                    col = c[1] if band == 0 else c[2]
                if x == w - 1:
                    col = c[4] if band else c[3]
                row.append(col)
            img.append(row)
        return img
    return p


def screen():
    def p(w, h, face, rng):
        st = PAL["steel"]
        img = [[st[2] for _ in range(w)] for _ in range(h)]
        if face == "south" and w >= 4 and h >= 3:
            for y in range(h):
                for x in range(w):
                    if x == 0 or y == 0:
                        img[y][x] = st[1]
                    elif x == w - 1 or y == h - 1:
                        img[y][x] = st[3]
                    else:
                        img[y][x] = SCREEN[1] if y % 2 else SCREEN[0]
            img[1][1] = SCREEN[2]
        else:
            img = plate("steel")(w, h, face, rng)
        return img
    return p


def solid(color):
    def p(w, h, face, rng):
        return [[color for _ in range(w)] for _ in range(h)]
    return p


def glow_lamp():
    def p(w, h, face, rng):
        img = [[GLOW[2] for _ in range(w)] for _ in range(h)]
        if w >= 1 and h >= 1:
            img[0][0] = GLOW[0]
        if w >= 2 and h >= 2:
            img[h - 1][w - 1] = GLOW[3]
        return img
    return p


def stair_stencil():
    """The Contour stair silhouette: muzzle die opening (glow layer)."""
    def p(w, h, face, rng):
        img = [[CLEAR for _ in range(w)] for _ in range(h)]
        if face != "north":
            return img
        # 3x3 stair: bottom row full, middle row two, top row one
        cells = {
            (0, 2), (1, 2), (2, 2),
            (1, 1), (2, 1),
            (2, 0),
        }
        for y in range(h):
            for x in range(w):
                cx = min(2, x * 3 // max(1, w))
                cy = min(2, y * 3 // max(1, h))
                if (cx, cy) in cells:
                    img[y][x] = GLOW[1] if (cx + cy) % 2 == 0 else GLOW[2]
        return img
    return p


def die_face():
    """Muzzle die block: andesite with a dark stair-shaped bore."""
    inner = plate("brass")
    def p(w, h, face, rng):
        img = inner(w, h, face, rng)
        if face == "north" and w >= 4 and h >= 4:
            for y in range(1, h - 1):
                for x in range(1, w - 1):
                    img[y][x] = PAL["steel"][4]
        return img
    return p


def glass():
    def p(w, h, face, rng):
        img = [[GLASS[0] for _ in range(w)] for _ in range(h)]
        for y in range(h):
            for x in range(w):
                if x == 0 or y == 0 or x == w - 1 or y == h - 1:
                    img[y][x] = GLASS[2]
        # diagonal glint
        for i in range(min(w, h) - 2):
            x, y = 1 + i, h - 2 - i
            if 0 < x < w - 1 and 0 < y < h - 1 and i < 2:
                img[y][x] = GLASS[1]
        return img
    return p


def dial():
    def p(w, h, face, rng):
        b = PAL["brass"]
        if face != "west":
            return plate("brass")(w, h, face, rng)
        img = [[DIAL[0] for _ in range(w)] for _ in range(h)]
        for y in range(h):
            for x in range(w):
                if x == 0 or y == 0:
                    img[y][x] = b[1]
                elif x == w - 1 or y == h - 1:
                    img[y][x] = b[3]
        # 2x2 face: white, red needle tip, dark hub, white
        if w >= 4 and h >= 4:
            img[1][1] = DIAL[0]
            img[1][2] = DIAL[2]
            img[2][1] = DIAL[3]
            img[2][2] = DIAL[1]
        return img
    return p


def cog_plate(mat):
    inner = plate(mat)
    def p(w, h, face, rng):
        img = inner(w, h, face, rng)
        return img
    return p


MATERIALS = {
    "brass": plate("brass"),
    "brass_band": brass_band(),
    "andesite": plate("andesite"),
    "copper": plate("copper"),
    "steel": plate("steel"),
    "wood": grip(),
    "blank": plate("blank"),
    "screen": screen(),
    "glow": glow_lamp(),
    "stencil": stair_stencil(),
    "die": die_face(),
    "glass": glass(),
    "dial": dial(),
    "cog": cog_plate("andesite"),
    "brass_cog": cog_plate("brass"),
}

# --- shared parts -----------------------------------------------------------

GRIP_ROT = ("x", 22.5, [8, 7, 12])


def handle_parts():
    return [
        El([7, 2.5, 11], [9, 7, 13.5], "wood", rot=GRIP_ROT, seed=11),
        El([6.75, 1.75, 10.75], [9.25, 2.5, 13.75], "brass", rot=GRIP_ROT, seed=12),
        # trigger guard + trigger
        El([7.5, 5, 7.75], [8.5, 5.5, 10.75], "steel", seed=13),
        El([7.5, 5.5, 7.75], [8.5, 7, 8.25], "steel", seed=14),
        El([7.75, 5.75, 9.25], [8.25, 7, 9.75], "copper", seed=15),
    ]


def cog_parts(axis, centre, radius, thick_lo, thick_hi, mat, layer="spin",
              seed=0):
    """A six-plate cog: hub, two tooth bars and two 45-degree tooth bars.

    axis is the spin axis ('z' or 'x'); centre is the hub centre in the
    two perpendicular coordinates; thick_lo/hi the extent along axis.
    """
    a, b = centre
    hub = radius - 1.0
    tooth = 0.75
    parts = []

    def box(u0, u1, v0, v1, rot=None, s=0, inset=0.0):
        # coplanar plates z-fight in game: the hub stands 0.1 proud and
        # the 45-degree bars sit 0.05 inside the straight ones
        lo, hi = thick_lo + inset, thick_hi - inset
        if axis == "z":
            frm = [u0, v0, lo]
            to = [u1, v1, hi]
            origin = [a, b, (thick_lo + thick_hi) / 2]
        else:
            frm = [lo, u0, v0]
            to = [hi, u1, v1]
            origin = [(thick_lo + thick_hi) / 2, a, b]
        r = (axis, rot, origin) if rot else None
        return El(frm, to, mat, rot=r, layer=layer, seed=seed + s)

    parts.append(box(a - hub, a + hub, b - hub, b + hub, s=1, inset=-0.1))
    parts.append(box(a - radius, a + radius, b - tooth, b + tooth, s=2))
    parts.append(box(a - tooth, a + tooth, b - radius, b + radius, s=3))
    parts.append(box(a - radius, a + radius, b - tooth, b + tooth, rot=45, s=4,
                     inset=0.05))
    parts.append(box(a - tooth, a + tooth, b - radius, b + radius, rot=45, s=5,
                     inset=0.05))
    return parts


# --- tools --------------------------------------------------------------------

SCREEN_ROT = ("x", -45, [8, 11, 14.25])


def placer():
    p = []
    # receiver + side plates
    p.append(El([5.5, 7, 6], [10.5, 11, 13], "brass_band", seed=1))
    p.append(El([5, 7.5, 7], [5.5, 10.5, 12], "andesite", seed=2))
    p.append(El([10.5, 7.5, 7], [11, 10.5, 12], "andesite", seed=3))
    # barrel and muzzle die
    p.append(El([6.5, 7.5, 2.5], [9.5, 10.5, 6], "steel", seed=4))
    p.append(El([6, 7, 0.5], [10, 11, 2.5], "die", seed=5))
    p.append(El([6.25, 7.25, 2.5], [9.75, 10.75, 3], "brass", seed=21))
    p.append(El([6.5, 7.5, 0.45], [9.5, 10.5, 0.5], "stencil",
                faces=["north"], layer="glow", seed=6))
    # feed pipe and blank hopper on top
    p.append(El([7.5, 11, 4.5], [8.5, 11.75, 8], "copper", seed=7))
    p.append(El([6.5, 11, 8], [9.5, 12, 12], "andesite", seed=8))
    p.append(El([6, 12, 7.5], [10, 12.5, 8], "brass", seed=9))
    p.append(El([6, 12, 12], [10, 12.5, 12.5], "brass", seed=9))
    p.append(El([6, 12, 8], [6.5, 12.5, 12], "brass", seed=9))
    p.append(El([9.5, 12, 8], [10, 12.5, 12], "brass", seed=9))
    p.append(El([6.75, 12, 8.75], [9.25, 14, 11.25], "blank", seed=10))
    # rear housing and the angled shape screen (issue #32 geometry:
    # ContourPlacerItemRenderer's SCREEN_Y/SCREEN_Z depend on it)
    p.append(El([5.75, 6.5, 13], [10.25, 11, 14.5], "brass", seed=16))
    p.append(El([5.75, 11, 14.0], [10.25, 14.5, 14.45], "screen",
                rot=SCREEN_ROT, seed=17))
    p.append(El([5.75, 10.8, 13.95], [10.25, 11.2, 14.55], "steel", seed=18))
    p += handle_parts()
    # status lamps on both side plates
    p.append(El([4.75, 9, 10], [5, 10, 11], "glow", layer="glow", seed=19))
    p.append(El([11, 9, 10], [11.25, 10, 11], "glow", layer="glow", seed=20))
    # the spinning accelerator cog around the barrel
    p += cog_parts("z", (8, 9), 3.5, 3.5, 4.5, "cog", seed=30)
    return p


def texture_gun():
    p = []
    p.append(El([5.5, 7, 6], [10.5, 11, 13], "copper", seed=1))
    p.append(El([5, 7.5, 7], [5.5, 10.5, 12], "brass", seed=2))
    p.append(El([10.5, 7.5, 7], [11, 10.5, 12], "brass", seed=3))
    # spray nozzle
    p.append(El([7, 8, 2], [9, 10, 6], "brass", seed=4))
    p.append(El([6.5, 7.5, 0.75], [9.5, 10.5, 2], "copper", seed=5))
    p.append(El([7, 8, 0.7], [9, 10, 0.75], "glow", faces=["north"],
                layer="glow", seed=6))
    p.append(El([7.5, 10, 3], [8.5, 11, 6], "steel", seed=7))
    # paint tank: brass caps + corner posts, glass in its own layer
    p.append(El([5.75, 11, 6.75], [10.25, 11.5, 11.25], "brass", seed=8))
    p.append(El([5.75, 15.5, 6.75], [10.25, 16, 11.25], "brass", seed=9))
    for i, (x0, z0) in enumerate(((5.75, 6.75), (9.75, 6.75),
                                  (5.75, 10.75), (9.75, 10.75))):
        p.append(El([x0, 11.5, z0], [x0 + 0.5, 15.5, z0 + 0.5], "brass",
                    seed=40 + i))
    p.append(El([6, 11.5, 7], [10, 15.5, 11], "glass", layer="glass",
                seed=10))
    # rear cap with a status lamp
    p.append(El([6, 7.5, 13], [10, 10.5, 14], "brass", seed=16))
    p.append(El([7.5, 10.5, 13.25], [8.5, 11, 13.75], "glow",
                layer="glow", seed=17))
    # pressure gauge on the left plate
    p.append(El([4.5, 7.25, 8], [5, 11.25, 12], "dial", seed=18))
    p += handle_parts()
    # pump cog on the right plate, spinning about X
    p += cog_parts("x", (9, 9.5), 2.5, 11, 11.75, "brass_cog", seed=30)
    return p


TOOLS = {
    "contour_placer": placer,
    "contour_texture_gun": texture_gun,
}

# Spin pivots (model px) the renderer uses; kept here so the Java
# constants can be checked against the generated geometry.
PIVOTS = {
    "contour_placer": {"axis": "z", "pivot": [8, 9, 4]},
    "contour_texture_gun": {"axis": "x", "pivot": [11.375, 9, 9.5]},
}

DISPLAY = {
    # Tuned against the in-game captures (toolShots run, issue #36):
    # third person holds the grip with the barrel forward and the top
    # up; first person sits low right at about half the old size so it
    # no longer covers the view; gui is a side view, muzzle right.
    "thirdperson_righthand": {"rotation": [90, 0, 0],
                              "translation": [0, 3.5, 3],
                              "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [90, 0, 0],
                             "translation": [0, 3.5, 3],
                             "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [4, 8, 0],
                              "translation": [-1, 1, -1.5],
                              "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [4, -8, 0],
                             "translation": [1, 1, -1.5],
                             "scale": [0.6, 0.6, 0.6]},
    "ground": {"rotation": [0, 0, 90], "translation": [0, -1.3, 0],
               "scale": [0.6, 0.6, 0.6]},
    "gui": {"rotation": [20, -120, 0], "translation": [0, -0.5, 0],
            "scale": [0.9, 0.9, 0.9]},
    "head": {"translation": [0, 8, 0], "scale": [1.4, 1.4, 1.4]},
    "fixed": {"rotation": [0, 90, 0], "translation": [0.5, 0.5, -1],
              "scale": [0.72, 0.72, 0.72]},
}

# --- atlas packing ----------------------------------------------------------------

class Atlas:
    def __init__(self, size):
        self.size = size
        self.img = Image.new("RGBA", (size, size), CLEAR)
        self.x = 0
        self.y = 0
        self.row_h = 0

    def alloc(self, w, h):
        if self.x + w > self.size:
            self.x = 0
            self.y += self.row_h
            self.row_h = 0
        if self.y + h > self.size:
            raise RuntimeError("atlas full")
        pos = (self.x, self.y)
        self.x += w
        self.row_h = max(self.row_h, h)
        return pos


def r4(v):
    return round(v, 4)


def build(tool):
    parts = TOOLS[tool]()
    # pack bigger faces first for a tidy atlas
    faces = []
    for idx, el in enumerate(parts):
        for f in el.faces:
            w, h = el.face_size(f)
            if w <= 0 or h <= 0:
                continue
            faces.append((idx, f, w, h))
    faces.sort(key=lambda t: (-math.ceil(t[3]), -math.ceil(t[2])))
    atlas = Atlas(ATLAS)
    uv = {}
    k = ATLAS / 16.0
    for idx, f, w, h in faces:
        tw, th = max(1, math.ceil(w - 1e-6)), max(1, math.ceil(h - 1e-6))
        x0, y0 = atlas.alloc(tw, th)
        el = parts[idx]
        painter = el.paint.get(f) or MATERIALS[el.mat]
        rng = random.Random(el.seed * 131 + sum(map(ord, f)))
        pix = painter(tw, th, f, rng)
        for yy in range(th):
            for xx in range(tw):
                atlas.img.putpixel((x0 + xx, y0 + yy), pix[yy][xx])
        uv[(idx, f)] = [r4(x0 / k), r4(y0 / k), r4((x0 + w) / k),
                        r4((y0 + h) / k)]

    def model_for(layer):
        elements = []
        for idx, el in enumerate(parts):
            if el.layer != layer:
                continue
            e = {"from": [r4(v) for v in el.frm], "to": [r4(v) for v in el.to],
                 "faces": {}}
            if el.rot:
                axis, ang, origin = el.rot
                e["rotation"] = {"angle": ang, "axis": axis,
                                 "origin": [r4(v) for v in origin]}
            for f in el.faces:
                if (idx, f) in uv:
                    e["faces"][f] = {"uv": uv[(idx, f)], "texture": "#0"}
            elements.append(e)
        return elements

    tex = f"create_contour:item/{tool}"
    head = {"credit": "Create: Contour - original model (tools/gen_tool_models.py)",
            "texture_size": [ATLAS, ATLAS],
            "textures": {"0": tex, "particle": tex}}
    out = {}
    base = dict(head)
    base["elements"] = model_for("base")
    base["display"] = DISPLAY
    out[f"{tool}.json"] = base
    for layer in ("glow", "spin", "glass"):
        els = model_for(layer)
        if not els:
            continue
        m = dict(head)
        m["elements"] = els
        if layer == "glass":
            m["render_type"] = "minecraft:translucent"
        out[f"{tool}/{layer}.json"] = m
    return out, atlas.img


def main(dest=ASSETS):
    for tool in TOOLS:
        models, img = build(tool)
        for name, m in models.items():
            path = os.path.join(dest, "models/item", name)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", newline="\n") as fh:
                json.dump(m, fh, indent=2)
                fh.write("\n")
        tpath = os.path.join(dest, "textures/item", f"{tool}.png")
        os.makedirs(os.path.dirname(tpath), exist_ok=True)
        img.save(tpath)
        print(tool, sorted(models), tpath)


if __name__ == "__main__":
    import sys
    main(sys.argv[1] if len(sys.argv) > 1 else ASSETS)
