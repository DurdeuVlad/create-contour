# Promo images

CurseForge and Discord images for Create: Contour.

| File | Size | Use |
| --- | --- | --- |
| `out/banner.png` (also `docs/media/banner.png`) | 1668 x 417 | Top of the CurseForge description; Discord release embeds |
| `out/gallery-1-title.png` ... `gallery-5-placer.png` | 1920 x 1080 | CurseForge gallery, in this order (the gallery shows as a 16:9 slider above the description) |
| `out/strip-*.png` | 1668 x 96 | Section headings inside the description |
| `out/icon-512.png` | 512 x 512 | Old project icon (December 2026), replaced by `src/main/resources/logo.png` |

- `capture/` holds the scripted screenshot scenes (see `capture/CAPTURE.md`) and the raw 1920 x 1080 shots.
- `src/` is the generator: `icon.py` draws the icon, `build.py` composes the cards with `render.py` (HTML rendered to PNG by Playwright Chromium via `shot.js`). The scripts expect the `/tmp/promo` layout they were written in; adjust the paths at the top before re-running.
- `curseforge-description.md` is the description body to paste on CurseForge.
