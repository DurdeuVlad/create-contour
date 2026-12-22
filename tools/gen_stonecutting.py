#!/usr/bin/env python3
"""Generates the stonecutting recipes and the item tag they read.

Every Contour piece (the blank and all shapes) can be cut into every other
one, one for one: the same rate the Contour Placer uses. The shape list
comes from the block tag contour_shapes, so run this after adding a shape.
"""
import json
import pathlib

DATA = pathlib.Path(__file__).parent.parent / "src/main/resources/data/create_contour"
BLANK = "create_contour:contour_blank"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


shapes = json.loads((DATA / "tags/blocks/contour_shapes.json").read_text())["values"]
write(DATA / "tags/items/contour_pieces.json",
      {"replace": False, "values": [BLANK] + shapes})
out = DATA / "recipes/stonecutting"
for old in out.glob("*.json"):
    old.unlink()
for piece in [BLANK] + shapes:
    write(out / (piece.split(":")[1] + ".json"), {
        "type": "minecraft:stonecutting",
        "ingredient": {"tag": "create_contour:contour_pieces"},
        "result": piece,
        "count": 1,
    })
