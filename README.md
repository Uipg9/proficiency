<p align="center"><img src="src/main/resources/assets/proficiency/icon.png" width="128" alt="Proficiency icon"></p>

# Proficiency

Skills for **Minecraft 26.3** (Fabric), inspired by Old School RuneScape. Mining, Woodcutting, Farming and Combat each
have their own XP and level up as you play. Every level gives a small boost. Nothing new is added to the game:
no items, no blocks, no gear locks, and no penalty when you die.

## Skills

| Skill | You earn XP by | Bonus (at max level 50) |
|---|---|---|
| Mining | mining ores (coal 5 ... diamond 25, ancient debris 40; deepslate +20%), plus a little from any other pickaxe block (stone 0.1 XP, deepslate 0.2, netherrack 0.05, obsidian 1) | up to **+50% break speed** with a pickaxe, up to **30%** chance of double ore drops |
| Woodcutting | chopping logs with an axe (3 XP each) | up to **+50% break speed** with an axe, up to **30%** chance of double logs |
| Farming | harvesting fully grown crops, melons, pumpkins, nether wart and cocoa | up to **50%** chance of double crop drops |
| Combat | dealing damage to mobs (1 XP per point of damage that lands; half a heart = 1) | up to **+25% attack damage**, up to **15%** chance to evade a hit |

Bonuses grow evenly from level 1 to 50. The XP curve is the OSRS curve scaled down: the first levels come within
minutes, and level 50 takes a long survival world (level 25 is only about 8% of the way to 50).

- The break-speed bonus is an attribute, not a potion effect, so it stacks with Haste and beacons.
- Works with tree-felling and vein-mining mods (FallingTree, Vein Mining): every block they break for you gives
  XP and can roll the bonus.
- Blocks you placed yourself give no XP and no bonus (no place-and-break farming), and neither does stone,
  cobblestone, obsidian or basalt made by lava and water (no generator farming).
- Silk Touch ore breaks give no Mining XP. Evade never works against explosions or while your shield is up.
- The Combat damage bonus also applies against players (XP does not).

## Commands and controls

| Command | What it does |
|---|---|
| `/skills` | Open the skills menu (levels, XP, progress bars, current and next-level bonuses) |
| `/skills popups on\|off` | Turn the `+8 Mining XP` action-bar messages on or off (also a button in the menu) |
| `/skills view <player>` | Look at another player's skills (read-only) |
| `/skills set <player> <skill> <level>` | Operators: set a level |
| `/skills reset <player>` | Operators: reset all skills |
| `/skills reload` | Operators: reload `config/proficiency.json` without restarting |

Press **K** to open the menu (rebind under Controls, category "Proficiency"). With
[Controlify](https://modrinth.com/mod/controlify) installed there is an "Open Skills" controller binding and a
radial-menu entry. The menu is a plain chest screen, so it works with a controller as is.

The mod works server-side only, too: vanilla clients can join and use `/skills`. The client part only adds the key.

## Config

`config/proficiency.json` (created on first launch): `maxLevel` (default 50), `xpScale` (0.1), `xpMultiplier`,
per-skill multipliers (`miningXp`, `woodcuttingXp`, `farmingXp`, `combatXp`), and each bonus cap.

## Building

Java 25, Windows PowerShell:

| Task | Command |
|---|---|
| Build + unit tests | `.\gradlew.bat build` |
| In-game test (opens a client, takes screenshots) | `.\gradlew.bat runClientGameTest` |
| Everything | `.\scripts\verify.ps1` |

License: CC0-1.0.
