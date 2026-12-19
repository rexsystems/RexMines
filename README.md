<p align="center">
  <img src=".github/icon.png" alt="RexMines logo" width="128">
</p>

# RexMines

Self-refilling mines for Paper, Purpur, and Folia. No WorldEdit needed: pick two corners with the wand, create the mine, add blocks with chances, and it refills itself on a timer, when enough of it is mined, or on command.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Own selection wand and `/rexmines pos1` / `pos2`, so WorldEdit is not needed
- Any number of blocks per mine, each with a chance in percent
- Chances are scaled to fill the mine, or read as real percents with the rest left as air (`normalize-composition`)
- Reset on a timer, when a set percent of the mine is mined, or with `/rexmines reset`
- Warnings before a timed reset, in chat or the actionbar, with sounds
- Warnings go to players near the mine, in the same world, the whole server, or nobody
- Players inside a mine are moved to its spawn before it refills, so nobody gets stuck in blocks
- Folia-safe refill: the mine is cut into chunk sections and each piece is filled on the thread that owns that chunk, with a block budget per tick
- Mined blocks are counted from breaking and explosions, and placed blocks count as put back
- Editor GUI: change chances with clicks, add blocks from your inventory, change the timer and percent, reset now
- PlaceholderAPI placeholders
- Every message and GUI text is in `config.yml`, with MiniMessage, `&` codes and hex colors
- Each mine is saved in its own file in `plugins/RexMines/mines/`

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- PlaceholderAPI, only if you want the placeholders

## Quick start

1. `/rexmines wand`, left click one corner and right click the opposite corner
2. `/rexmines create coal`
3. `/rexmines set coal stone 70` and `/rexmines set coal coal_ore 30`, or `/rexmines edit coal`
4. `/rexmines timer coal 10m` and, if you want, `/rexmines percent coal 80`
5. `/rexmines setspawn coal` where players should land when it resets
6. `/rexmines reset coal`

## Commands

| Command | What it does |
|---|---|
| `/rexmines wand` | Gives the selection wand |
| `/rexmines pos1` / `pos2` | Sets a corner at your feet |
| `/rexmines create <name>` | Makes a mine from your selection |
| `/rexmines redefine <mine>` | Moves a mine to your current selection |
| `/rexmines delete <mine>` | Deletes a mine and leaves its blocks |
| `/rexmines list` | Lists mines |
| `/rexmines info <mine>` | Shows a mine's area, timer and blocks |
| `/rexmines edit <mine>` | Opens the editor GUI |
| `/rexmines set <mine> <block> <percent>` | Adds or changes a block. 0 removes it |
| `/rexmines remove <mine> <block>` | Removes a block |
| `/rexmines timer <mine> <time\|off>` | Resets every `90`, `90s`, `10m`, `1h30m` |
| `/rexmines percent <mine> <percent\|off>` | Resets once this much is mined |
| `/rexmines setspawn <mine> [clear]` | Where players go on reset |
| `/rexmines displayname <mine> <text>` | Name shown in messages |
| `/rexmines tp <mine>` | Teleports you to the mine |
| `/rexmines reset <mine>` | Refills the mine now |
| `/rexmines resetall` | Refills every mine |
| `/rexmines reload` | Reloads `config.yml` and the mine files |

Aliases: `/rmines`, `/mines`

## Permissions

| Permission | Default | Gives |
|---|---|---|
| `rexmines.admin` | op | Every command, the wand and the editor |
| `rexmines.tp` | op | `/rexmines tp` |

## Placeholders

Replace `<mine>` with the mine's id.

| Placeholder | Value |
|---|---|
| `%rexmines_<mine>_mined%` | Percent mined |
| `%rexmines_<mine>_left%` | Percent left |
| `%rexmines_<mine>_time%` | Time to the next timed reset, like `4m 10s` |
| `%rexmines_<mine>_seconds%` | Seconds to the next timed reset |
| `%rexmines_<mine>_resets%` | Resets so far |
| `%rexmines_<mine>_name%` | Display name as plain text |
| `%rexmines_<mine>_resetting%` | `true` while it refills |

## Building

```
mvn clean package
```

The jar is in `target/`.

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
