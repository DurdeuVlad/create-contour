"""contour_dump.json (written by TmpDump) -> content/shapes.json. Usage: shapes.py contour_dump.json"""
import json
import sys
from pathlib import Path

target = Path(__file__).parent.parent / "content/shapes.json"
old = json.loads(target.read_text("utf-8"))
# Drawn from several states put together (a door has two halves, a fence has neighbours): keep them.
BY_HAND = {"fence", "wall", "pane", "board", "door", "iron_door", "sliding_door", "folding_door"}
out = {}
for s in json.load(open(sys.argv[1], encoding="utf-8"))["shapes"]:
    k = s["id"].removeprefix("contour_")
    if k == "blank":
        continue
    quads = [[round(x * 10) for x in q["v"]] for q in s["quads"] or s["itemquads"]]
    out[k] = {**old.get(k, {}), "name": s["name"], "quads": old[k]["quads"] if k in BY_HAND else quads,
              "turns": max(1, len(s.get("wrench") or []) - 1)}  # the last one is the first again
    if s["light"]:
        out[k]["light"] = s["light"]
print("Changed:", sorted(k for k in old.keys() | out.keys() if old.get(k) != out.get(k)) or "nothing")
target.write_text(json.dumps(out, separators=(",", ":")), "utf-8")
