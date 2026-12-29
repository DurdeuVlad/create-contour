"""Everything the wiki takes from Create: Contour itself.

Settings, their defaults and limits, and the recipes come from the newest released
version (the git tag). The form of every shape was read from the running game and
lies in content/shapes.json; README.md says how. What the pages say about a shape
is in shapes_text.py.
"""
import html
import json
import re
import sys
from pathlib import Path

sys.path[:0] = [str(Path(__file__).parent / "shell"), str(Path(__file__).parent)]
from base import Base  # noqa: E402
from shapes_text import FAMILIES, FAULTS  # noqa: E402

E = html.escape
CONFIG = "src/main/java/net/createcontour/config/ContourConfig.java"
CLIENT = "src/main/java/net/createcontour/config/ContourClientConfig.java"
RECIPES = "src/main/resources/data/create_contour/recipe"
LANG = "src/main/resources/assets/create_contour/lang/en_us.json"

FAMILY = {  # menu title, page heading, sentence below it
    "slopes": ("Slopes and roofs", "Everything for a roof, from the first ramp to the spire on top."),
    "steps": ("Slabs, stairs and layers", "Parts of a block, from half of it down to one pixel."),
    "walls": ("Walls and fences", "What keeps people out, holds a wall up or stops a fall."),
    "openings": ("Arches, windows and doors", "Holes in a wall, and what goes into them."),
    "columns": ("Columns and posts", "What stands, holds or hangs."),
    "trim": ("Trim and ornaments", "Strips and ornaments for edges, walls and ceilings."),
    "pieces": ("Small pieces that share a block", "Several of these fit into one block, each with its own paint."),
    "pipes": ("Pipes", "Round and square pipes, for looks. Nothing flows through them."),
    "rail": ("Machines and railway", "One real cogwheel, and parts for trains and factories that are only for looks."),
    "use": ("Lamps, switches and signs", "Shapes that do something."),
}
VIEW = {  # the side a shape is best seen from: yaw, tip in degrees
    "round_corner": (45, 30), "flange": (45, -28), "rosette": (45, -28), "lattice": (45, -28),
    "coffer": (45, -28), "byte_panel": (45, -28), "half_panel": (45, -28),
}
STARS = ["slope", "arch", "dome", "stairs", "pillar", "cog", "lancet", "balustrade", "crenellation", "panel", "cone", "wheel"]
WRENCH = {
    "slab": "The wrench makes a vertical slab of it, then stairs, then a slab again.",
    "vertical_slab": "The wrench makes stairs of it, then a slab, then a vertical slab again.",
    "stairs": "The wrench makes a slab of them, then a vertical slab, then stairs again.",
    "layers": "The wrench takes the top layer off.",
    "half_layer": "The wrench takes the top layer off.",
    "slice": "The wrench takes the last layer off.",
    "slope_layer": "The wrench takes the last layer off.",
    "vertical_stairs": "The wrench flips them.",
    "corner_slice": "", "board": "", "half_panel": "", "bracket": "", "cogwheel": "",
    "crenellation": "The wrench turns it.", "cornice": "The wrench turns it.",
}
SETTINGS = {
    "consumeMaterial": "Painting uses up a block in survival. With `false`, paint is free.",
    "rotateTextures": "Paint turns with a train, a bearing or a schematic. With `false`, logs keep pointing the old way.",
    "copyClickedBlock": "A new shape takes the look of the block you place it against, if you carry that block to pay for it.",
    "placer.enabled": "The [Contour Placer](start/placer/) works. With `false`, shapes can still be placed by hand.",
    "placer.blanksPerShape": "Blanks the placer uses up for one shape in survival. Leave it at 1 or higher as long as `placer.reclaimShapes` is on: "
                             "taking a shape back always returns one blank, so with 0 players make blanks from nothing.",
    "placer.placeDelayTicks": "Ticks between two shapes while the button is held. 20 ticks are one second.",
    "placer.reclaimShapes": "Right-click with the placer takes a shape back. Breaking and the wrench always work.",
    "textureGun.enabled": "The [Texture Gun](start/gun/) works. With `false`, shapes can still be painted by hand.",
    "shapes.disabled": "Shapes nobody can place. More on [forbid shapes and paints](servers/ban/).",
    "paint.disabled": "Blocks nobody can paint with. More on [forbid shapes and paints](servers/ban/).",
    "redstone.buttonPressTicks": "How long a Contour button stays pressed. A stone button takes 20 ticks, a wooden one 30.",
    "redstone.pressurePlateTicks": "How long a Contour pressure plate stays pressed before it looks again, in ticks.",
    "redstone.pressurePlateTrigger": "What presses a Contour pressure plate: `LIVING` is players and mobs, `PLAYERS` is players only, "
                                     "`EVERYTHING` is dropped items too.",
}
LOOKS = {
    "placementPreview.enabled": "Show the blue shape that tells you where a piece will go.",
    "placementPreview.showArrow": "Show the arrow that tells you which way it will face.",
    "placementPreview.fillColor": "The colour of the preview, as `#RRGGBB`.",
    "placementPreview.fillOpacityPercent": "How solid the preview is, in percent.",
    "placementPreview.outlineOpacityPercent": "How solid its outline is, in percent.",
    "looks.toolIcons": "Show the chosen shape or paint as a small icon on the Contour Placer and the Texture Gun.",
    "looks.blendEdges": "Let the texture run on from one shape to the next one with the same paint. Turn it off if a resource pack shows wrong seams.",
}
ITEMS = {
    "create:andesite_alloy": "Andesite Alloy", "create:brass_ingot": "Brass Ingot", "create:cogwheel": "Create Cogwheel",
    "minecraft:iron_nugget": "Iron Nugget", "minecraft:copper_ingot": "Copper Ingot", "#c:glass_blocks/colorless": "Glass",
    "create_contour:contour_blank": "Contour Blank",
}


def rich(text, link):
    def anchor(m):
        return f'<a href="{link(m[2])}">{m[1]}</a>'
    text = re.sub(r"`([^`]+)`", r"<code>\1</code>", E(text, quote=False))
    return re.sub(r"\[([^]]+)\]\(([^)]+)\)", anchor, text)


def read_settings(source, words, where):
    """Key, default and range of each setting, in the order of the file."""
    out, section = {}, ""
    for m in re.finditer(r'\.push\("(\w+)"\)|BUILDER\.pop\(\)|\.(define\w*)\(\s*"(\w+)",\s*(.+?)(?:\);|, o ->|, \(\))', source, re.S):
        if m[1]:
            section = m[1] + "."
        elif not m[2]:
            section = ""
        else:
            args = [a.strip() for a in re.split(r",\s*", m[4])]
            default = {"List.of()": "[]"}.get(args[0], args[0]).split(".")[-1].strip('"')
            span = f"{args[1]} to {args[2]}" if m[2] == "defineInRange" else ""
            out[section + m[3]] = (default, span)
    if out.keys() != words.keys():
        raise SystemExit(f"{where} has other settings than the wiki explains: {out.keys() ^ words.keys()}")
    return out


class Wiki(Base):
    ARCHIVE = [CONFIG, CLIENT, RECIPES, LANG]
    LOGO = "src/main/resources/logo.png"

    def __init__(self, root):
        super().__init__(root)
        self.settings = read_settings(self.tree[CONFIG].decode("utf-8"), SETTINGS, self.ref)
        self.looks = read_settings(self.tree[CLIENT].decode("utf-8"), LOOKS, self.ref + " (client)")
        self.lang = json.loads(self.tree[LANG])
        self.shapes = json.loads((self.root / "content/shapes.json").read_text("utf-8"))
        self.text = {k: v for f in FAMILIES.values() for k, v in f.items()}
        released = {m[1] for p in self.tree if (m := re.fullmatch(RECIPES + r"/stonecutting/contour_(\w+)\.json", p))} - {"blank"}
        for name, ids in (("shapes.json", self.shapes.keys()), (self.ref, released)):
            if ids != self.text.keys():
                raise SystemExit(f"{name} and shapes_text.py hold different shapes: {ids ^ self.text.keys()}")

    # ---- pages and files ----------------------------------------------

    def name(self, k):
        return self.shapes[k]["name"].removeprefix("Contour ")

    def pages(self):
        return {f"shapes/{f}.md": self.family(f) for f in FAMILIES}

    def nav(self, name):
        return [{title: f"shapes/{f}.md"} for f, (title, _) in FAMILY.items()]

    def files(self):
        out = super().files()
        out["shapes.json"] = (self.root / "content/shapes.json").read_bytes()
        return out

    def turns(self, k):
        if k in WRENCH:
            return WRENCH[k]
        n = self.shapes[k]["turns"]
        return f"The wrench turns it to {n} positions." if n > 1 else ""

    def view(self, k):
        yaw = self.text[k][2] if len(self.text[k]) > 2 else 45
        yaw, tip = VIEW.get(k, (yaw, 30))
        return f'data-shape="{k}" data-yaw="{yaw}" data-tip="{tip}"'

    def canvas(self, k, extra="", label=None):
        return f'<canvas {self.view(k)}{extra} role="img" aria-label="{E(label or self.name(k))}"></canvas>'

    def family(self, f):
        title, say = FAMILY[f]
        out = [f"---\ntitle: {title}\ndescription: {say}\n---\n"]
        for k, t in FAMILIES[f].items():
            facts = " ".join(x for x in (t[1], self.turns(k)) if x)
            out.append(f'<div class="shape" markdown="1">\n<div class="stand">{self.canvas(k, " data-turn")}</div>\n'
                       f'<div class="about" markdown="1">\n## {self.name(k)} {{#{k}}}\n\n{t[0]}\n'
                       + (f"\n{facts}\n" if facts else "")
                       + (f"\n**A known fault.** {FAULTS[k]}\n" if k in FAULTS else "")
                       + f"\n`contour_{k}`{{.id}}\n</div>\n</div>\n")
        return "\n".join(out)

    # ---- macros --------------------------------------------------------

    def picker(self):
        where = {k: f for f, v in FAMILIES.items() for k in v}
        return "".join(f'<button type="button" data-id="{k}" data-href="shapes/{where[k]}/#{k}" aria-pressed="{str(k == STARS[0]).lower()}" title="{E(self.name(k))}">'
                       f'{self.canvas(k)}</button>' for k in STARS)

    def star(self):
        return self.canvas(STARS[0], " data-turn data-spin", "The chosen shape. Drag to turn it.")

    def star_name(self):
        return self.shapes[STARS[0]]["name"]

    def m_all_shapes(self, link):
        out = ""
        for f, ids in FAMILIES.items():
            for k in ids:
                words = f"{self.name(k)} {k.replace('_', ' ')} {FAMILY[f][0]} {self.text[k][0]}".lower()
                out += (f'<a href="{link(f"shapes/{f}/")}#{k}" data-words="{E(re.sub(chr(10), " ", words))}">'
                        f'{self.canvas(k)}<b>{E(self.name(k))}</b></a>')
        return ('<div class="filter"><label>Find a shape <input type="search" placeholder="roof, round, door..." autocomplete="off" '
                f'spellcheck="false"></label> <output>{len(self.shapes)} shapes</output></div><div class="all">{out}</div>')

    def m_see(self, link, *ids):
        """A row of shapes inside a text."""
        where = {k: f for f, v in FAMILIES.items() for k in v}
        return '<div class="all row">' + "".join(
            f'<a href="{link(f"shapes/{where[k]}/")}#{k}">{self.canvas(k)}<b>{E(self.name(k))}</b></a>' for k in ids) + "</div>"

    def m_count(self, link):
        return str(len(self.shapes))

    def setting_list(self, link, settings, words):
        return "".join(f'<div class="setting" id="{k.lower().replace(".", "")}"><h3><code>{k}</code></h3><p>{rich(words[k], link)}</p>'
                       f'<p class="meta">Default: <code>{E(d)}</code>{f". Allowed: {r}" if r else ""}</p></div>'
                       for k, (d, r) in settings.items())

    def m_settings(self, link):
        return self.setting_list(link, self.settings, SETTINGS)

    def m_looks(self, link):
        return self.setting_list(link, self.looks, LOOKS)

    def m_recipe(self, link, name, table="hand"):
        """A crafting grid, read from the released recipe."""
        r = json.loads(self.tree[f"{RECIPES}/{'mechanical_crafting/' if table == 'mechanical' else ''}contour_{name}.json"])
        key = {c: ITEMS["#" + v["tag"] if "tag" in v else v["item"]] for c, v in r["key"].items()}
        cells = "".join(f'<i class="{key[c].split()[0].lower()}">{E(key[c])}</i>' if c != " " else "<i></i>"
                        for row in r["pattern"] for c in row)
        what = self.lang.get(f"item.create_contour.contour_{name}") or self.lang.get(f"block.create_contour.contour_{name}") or "Contour Blank"
        count = r["result"]["count"]
        return (f'<figure class="recipe"><div class="grid" style="--n:{len(r["pattern"][0])}">{cells}</div>'
                f'<figcaption><b>{count} {E(what)}{"s" if count > 1 else ""}</b>'
                f'{"Mechanical Crafters" if table == "mechanical" else "Crafting table"}</figcaption></figure>')

    def m_chat(self, link, *lines):
        """A line with / is what was typed, the others are what the game answers."""
        return '<div class="chat">' + "".join(
            f'<div{" class=cmd" if x.startswith("/") else ""}>{E(x, quote=False)}</div>' for x in lines) + "</div>"
