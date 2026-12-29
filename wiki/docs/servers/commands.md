---
title: Change settings in the game
description: One command, /contour config, for chat, the console and command blocks.
keywords: [command, commands, /contour, operator, op]
---
Changes are saved at once and apply at once, also for players who are online. You need to be an operator, or have the [permission](permissions.md).

| Command | What it does |
|---|---|
| `/contour config` | Lists every setting. The ones you changed show their default. |
| `/contour config get placer.enabled` | Shows one setting. |
| `/contour config set placer.placeDelayTicks 10` | Changes one setting. |
| `/contour config reset placer.placeDelayTicks` | Back to the default. |
| `/contour config add shapes.disabled contour_ghost` | Adds an entry to a list. |
| `/contour config remove shapes.disabled contour_ghost` | Takes it off the list. |

{{ chat("/contour config set placer.placeDelayTicks 10", "placer.placeDelayTicks changed from 4 to 10. Saved, applies now.") }}

The names of all settings stand on [server settings](settings.md#all-settings). The game completes them with the Tab key.

## When it answers with an error

| Answer | What to do |
|---|---|
| "There is no setting called ..." | Check the name. `/contour config` lists them all. |
| "5000 is outside the allowed range 1 ~ 1200" | Take a number inside the range. |
| "no has to be true or false" | Type `true` or `false`. |
| "Nothing on this server is called ..." | The block does not exist here. Check the id and the mod. |
| "... is not a list. Use /contour config set." | `add` and `remove` are only for `shapes.disabled` and `paint.disabled`. |

!!! note "Several commands in a row"
    In version 1.1.1 a setting can fall back to its old value if you change another one within half a second. Command blocks are that fast. Leave a second between two changes.
