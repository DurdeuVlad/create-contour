# CurseForge Publishing Package - Create: Contour

Everything the owner needs to publish. The agent prepared these artifacts;
only the owner can create the project and upload files (CurseForge account).

## Project page fields

- **Name**: Create: Contour
- **Summary**: Create-native paintable shape blocks - 117 forms that copy any
  block's material - plus the Contour Placer, a place gun for every shape.
- **License**: MIT (LICENSE file included in jar and repo)
- **Categories**: Create addons; Building; Cosmetic (suggest Create + Building)
- **Avatar**: `docs/publishing/curseforge-avatar.png` (128x128 preview of
  `src/main/resources/logo.png`; upload the 400x400 source if asked)
- **Issues**: https://github.com/DurdeuVlad/create-contour/issues
- **Source**: https://github.com/DurdeuVlad/create-contour

## Project description

The live text is kept in [../promo/curseforge-description.md](../promo/curseforge-description.md).

## File upload metadata (per release)

- **Release type**: set by the tag: alpha and beta tags upload as Beta,
  everything else as Release
- **Game versions**: 1.21.1
- **Mod loader**: NeoForge
- **Required dependencies**: Create (create) 6.0.x — Flywheel and Ponder ship
  inside Create, do not mark separately
- **File to upload**: `create_contour-X.Y.Z.jar` from `build/libs/`
- Attach the `.sha256` and `.sha512` files in the file description or a
  checksums text block (CF does not take separate checksum uploads; paste
  them into the changelog instead)

## Changelog template (for the file page)

    ## X.Y.Z
    - bullets of changes
    ## Verification
    - runGameTestServer: N/N
    - runClientQA: N checks / 0 failed

## Owner checklist (cannot be automated)

1. Create the CurseForge project (name/avatar/categories/license=MIT).
2. Set the GitHub source + issues links.
3. Paste the project description above.
4. Upload the jar, set release type Alpha, game version 1.21.1,
   loader NeoForge, mark Create as required dependency.
5. Paste the changelog; include the checksum lines from
   `build/libs/*.sha256` and `*.sha512`.
6. Optional later: add `curseforge` gradle upload task with an API key
   (owner-held secret - not stored in the repo).

## Repo-side state (done)

- [x] LICENSE: MIT, in repo root and jar
- [x] mods.toml: displayName, description, authors, logoFile, displayURL,
      issueTrackerURL, dependencies (neoforge/minecraft/create)
- [x] logo: src/main/resources/logo.png (original art, 400x400)
- [x] avatar: docs/publishing/curseforge-avatar.png
- [x] README refreshed for public readership
