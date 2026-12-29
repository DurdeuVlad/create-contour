# The Create: Contour wiki

Made for <https://durdeuvlad.github.io/create-contour/>. A push to `main` that touches the wiki, or a new
release, builds and publishes it (`.github/workflows/wiki.yml`). A pull request only builds it.

## Build it on your computer

```
pip install -r wiki/requirements.txt
cd wiki
mkdocs serve
```

Then open <http://127.0.0.1:8000/create-contour/>. You need the git tags: `git fetch --tags`.

The build stops on a dead link, a missing picture, a heading that does not exist, a shape or setting without a
text, or an em dash.

## Where things are

| Path | What it is |
|---|---|
| `docs/` | the pages written by hand |
| `shapes_text.py` | what the wiki says about each of the 117 shapes; the shape pages are made from it |
| `content/shapes.json` | the exact form of each shape, and how many positions the wrench has |
| `content/pictures/` | pictures made in Blender (`.webp`, 1280 by 720) |
| `contour_data.py` | reads settings and recipes, makes the shape pages, the crafting grids and the game chat |
| `brand/`, `templates/` | the looks: plaster wall, arched niches, copper; `shapes.js` draws and paints the shapes |
| `brand/paints.py` | draws the nine paints. All are our own; no texture of Create or Minecraft is used |
| `tools/` | how `shapes.json` is made |
| `shell/` | search, menu, page layout, checks. The same in the wikis of all Dwurdy mods |

## A shape is new or changed

1. Copy `tools/TmpDump.java.txt` to `src/main/java/net/createcontour/client/TmpDump.java` and call `TmpDump.run()`
   at the start of `ContourToolShots`. Do not commit that.
2. Run `./gradlew runToolShots`. It writes `contour_dump.json` (the path is in the file).
3. Run `python wiki/tools/shapes.py contour_dump.json`, and write a text in `shapes_text.py`.

## It describes the released version

Settings and recipes come from the newest `vX.Y.Z` tag. The other pages are written by hand: read the changelog
and correct them at every release. To preview the next version: `WIKI_REF=HEAD mkdocs serve`. The version for
Minecraft 1.20.1 is written by hand in `docs/servers/install.md`.

To be checked at the next release:

- `FAULTS` in `shapes_text.py`: extra triangles on the pyramid, and the wrench skips a direction of the
  crenellation and the cornice (also in `docs/start/wrench.md`).
- "Several commands in a row" in `docs/servers/commands.md`: fixed on `main` after 1.1.1.
- The versions of the shader packs in `docs/servers/looks.md`.

## At every release: the version history

`/history/` shows players what each version has, what came later and what is broken in it. It is made from
`versions.txt`; how to write an entry stands at the top of that file.

1. Write the entry of the new version from its release notes, one per version number, and leave the date empty. It stays
   hidden until the tag exists. A tag without an entry only gets a link to its release notes, and the build says so.
2. If a version is only for one Minecraft version, or a line only true there, start the line with `[1.20.1]`.
3. Go through the `?` lines at the top: a problem that is fixed now becomes a `!` line of the new version, one that was
   found becomes a new `?` line.
