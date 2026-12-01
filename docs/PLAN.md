# Proficiency: plan (2026-11-30)

OSRS-inspired skills for vanilla 26.3 Fabric. Four skills, each with its own XP. Small capped bonuses.
No new items, blocks or mobs. No gear locks, no death penalty. Server-side logic. The client mod only
adds an optional keybind; vanilla clients can join a server running it.

## Requirements (from Brian)
- Skills: Mining, Woodcutting, Farming, Combat. Each has its own XP and level (OSRS-style).
- Mining: faster breaking that is NOT a mob effect (it stacks with Haste/beacons), plus a chance for extra ore drops.
- Woodcutting: faster axe breaking, plus a chance for extra logs.
- Farming: extra crop yield, nothing else.
- Combat: more damage, plus a chance to evade damage.
- Must work with FallingTree / vein-miner style mods.
- No death penalty. Minimal UI: action-bar popups. The main UI is a `/skills` chest GUI like Shopkeeper's (sgui).
- Pacing: early levels come fast, the later half is slow.

## Numbers (defaults; all in config/proficiency.json)
- **Curve:** `osrs(L) = floor( sum_{l=1}^{L-1} floor(l + 300 * 2^(l/7)) / 4 )` (OSRS table: L2=83, L10=1154, L50=101333).
  `xpFor(L) = round(osrs(L) * xpScale)`, `xpScale = 0.1`, `maxLevel = 50`. So L2 = 8 XP, L25 = 784, L50 = 10133.
  Level 25 is reached at about 8% of the XP needed for 50, which gives the "fast early, slow late" pacing.
- **Bonus fraction** `f(level) = (level - 1) / (maxLevel - 1)`, from 0 to 1. Each bonus = f * cap.
  | Skill | Bonus | Cap at max |
  |---|---|---|
  | Mining | break speed while main hand is in `#minecraft:pickaxes` | +50% |
  | Mining | chance of 1 extra copy of the drops, for `#c:ores` and ancient debris, no Silk Touch | 30% |
  | Woodcutting | break speed while main hand is in `#minecraft:axes` | +50% |
  | Woodcutting | chance of 1 extra copy of the drops, for `#minecraft:logs` | 30% |
  | Farming | chance of 1 extra copy of the drops, for mature crops (see below) | 50% |
  | Combat | attack damage | +25% |
  | Combat | evade chance against damage from a living attacker (melee or its projectile) | 15% |
- **Speed and damage** use attribute modifiers (`Attributes.BLOCK_BREAK_SPEED`, `Attributes.ATTACK_DAMAGE`,
  operation ADD_MULTIPLIED_TOTAL, ids `proficiency:mining_speed`, `proficiency:woodcutting_speed`,
  `proficiency:combat_damage`). They are transient, re-applied every server tick from the held item and level
  (addOrUpdateTransientModifier / removeModifier), but **only when the wanted amount differs from the current
  modifier** (otherwise every tick re-sends the attribute packet). Attributes sync to the client by themselves, so no client
  mod is needed. This also stacks multiplicatively with FallingTree's `getDestroyProgress` divisor.
- **XP per action:**
  - Mining: **every** `#minecraft:mineable/pickaxe` block broken with a pickaxe (Brian, 2026-11-30: "mining anything
    gives xp, although less"). Non-ores give **decimal XP** `clamp(hardness / 15, 0.05, 1)` rounded to 0.01 (stone 0.1, deepslate 0.2,
    netherrack 0.05, obsidian 1.0), stored as a per-skill fraction in SkillData, and never roll the bonus. Generators are blocked: blocks made by lava meeting water
    (`LiquidBlock.shouldSpreadLiquid`, `LavaFluid.spreadTo`) are marked like player-placed ones. Ores: coal 5, copper 6, iron 8, redstone 8, lapis 10,
    nether quartz 8, nether gold 8, gold 12, emerald 20, diamond 25, ancient debris 40. Deepslate variants x1.2,
    rounded. Silk Touch on an ore gives no XP and no bonus (read from the `tool` argument). Needs the tool to be correct for drops.
  - Woodcutting (`#minecraft:logs`): 3 per log, only when `tool` is in `#minecraft:axes` (no XP or bonus when punching trees). Stems/hyphae count since they are in `#minecraft:logs`.
  - Farming: mature `CropBlock` (wheat/carrot/potato 4, beetroot 5, torchflower 6), nether wart age 3: 5,
    cocoa age 2: 5, melon 3, pumpkin 3, mature pitcher crop 6. Immature crops give nothing.
  - Combat: XP = min(damageTaken, target health before the hit) (health recorded in ALLOW_DAMAGE), rounded, at least 1.
    No XP for thorns or explosion damage types. Only when the attacker
    (`source.getEntity()`) is a ServerPlayer and the target is a `Mob` that is not tamed by that player.
    Armor stands and players give nothing.
- **Evade:** `ALLOW_DAMAGE` on a ServerPlayer: if `source.getEntity()` is a LivingEntity other than themselves,
  the damage is not `#minecraft:bypasses_invulnerability`, and a roll is below the chance, then cancel the damage,
  show "Evaded!" on the action bar and play a sound. Skip the roll when `invulnerableTime > 10` (i-frames),
  when the player is blocking with a shield, and for `#minecraft:is_explosion` (no dodging creepers).
- The Combat damage bonus also applies in PvP (XP does not). Documented, intended.
- **Per-skill XP multipliers** in config (`miningXp`, `woodcuttingXp`, `farmingXp`, `combatXp`, default 1.0) for tuning pacing.

## Hook for blocks (the capitator-compat decision)
Researched 2026-11-30 (FallingTree `minecraft/26.3`, Vein Mining, Tree Harvester): the one call they all
reach is the static `Block.dropResources(BlockState, Level, BlockPos, BlockEntity, Entity, ItemStack)`.
`PlayerBlockBreakEvents.AFTER` misses FallingTree. The mixin goes on that method:
`@ModifyExpressionValue` on its `getDrops(...)` call. When the entity is a ServerPlayer: give XP for `state`,
and on a successful bonus roll add one more copy of every drop to the list.
Use only the `state` argument, not the world: FallingTree may pass the hit position, and Vein Mining
removes the block first. Creative mode never calls dropResources, so creative gets no XP.
Known gaps: FallingTree's trunk-loot percentage skips dropResources for some logs, so those give no XP.
Serilum's Tree Harvester (Collective `dropBlock`) has not been checked.

## Anti-exploit: player-placed blocks
Placing and breaking ancient debris / logs / ores / melons / pumpkins would otherwise farm XP and dupe items
(debris drops itself, so a 30% bonus is a netherite dupe). A persistent chunk attachment `proficiency:placed`
(a set of packed BlockPos longs) records positions where a player placed a block that `BlockXp` would reward
(ores, ancient debris, logs, melon, pumpkin; NOT crops, which are always planted). Recorded from a
`BlockItem.place` RETURN mixin on success. The drop hook removes the pos from the set and gives no XP and no bonus
if it was there. Known gap: a piston moving a placed block "launders" it (accepted, solo play).

- Fabric data attachment `proficiency:skills` on players: persistent codec + `copyOnDeath()`.
  Value `SkillData(Map<Skill,Long> xp, boolean popups)` is immutable; replace it with `setAttached` on change.
- XP is clamped at `xpFor(maxLevel)`.

## UI
- Action bar on gain (if popups are on): `+8 Mining XP  |  Lv 12 (43%)`. Gains in the same tick from the same
  skill get summed (FallingTree breaks 20 logs in one tick, so show one message).
- Level up: a chat line `Mining is now level 13!` plus the new bonus values, and the vanilla level-up sound for that player.
  At max level: a special message.
- `/skills`: sgui 3-row chest. Slot 4 = total level (book). 10/12/14/16 = Mining (iron pickaxe), Woodcutting
  (iron axe), Farming (wheat), Combat (iron sword). Lore: level, XP, XP to the next level, a text progress bar,
  the current bonuses, and a "next level" preview. Slot 22 = popups toggle (lime/gray dye). Gray pane filler.
  Inventory locked.
- `/skills popups on|off`. OP (level 2): `/skills set <player> <skill> <level>`, `/skills reset <player>`.
- Client (optional): "Open Skills" KeyMapping, default K, category "Proficiency". It sends `/skills`.

## Code layout (package dev.brian.proficiency)
- `core/` pure Java, no Minecraft imports, unit-tested: `Skill` (enum + display name), `XpCurve`,
  `SkillBonuses`, `SkillProgress` (add XP -> level-up result), `ProficiencyConfig` (+ Gson parse with defaults and clamping).
- `game/`: `ModAttachments`, `SkillData`, `SkillService` (addXp, popup batching, level-up messages),
  `BlockXp` (state -> skill/xp/bonus category), `BlockDropHook` (called from the mixin), `CombatHooks`,
  `AttributeSync`.
- `mixin/BlockMixin` -> `BlockDropHook`.
- `gui/SkillsGui` (sgui), `SkillsCommands`.
- `client/ProficiencyClient` keybind; `ProficiencyClientGameTest`.

## Tests
- Unit: curve table values and monotonicity, levelFor(xp) round-trip, bonus math at levels 1/25/50,
  SkillProgress multi-level jumps and clamping, config defaults/clamps/bad JSON.
- Client gametest (one sequential test): set levels with the OP command, then check attribute modifiers while
  holding pickaxe / axe / nothing. Force the bonus chance to 100% via config, break an ore (`gameMode.destroyBlock`
  on the server player) and count extra drops. Break a mature and an immature wheat. Check combat XP from damaging
  a zombie, the damage modifier, and evade with the chance at 100%. Check XP survives death. Open `/skills` and screenshot it.

## Out of scope (v1)
Other skills (fishing, smithing...), gear locks, prestige, HUD overlay, Controlify radial, Bountiful Ores
special-casing (its counts are already in the drop list, so the bonus copy stacks naturally).

## Performance of placed tracking
Each chunk holds one mutable fastutil `LongOpenHashSet` (O(1) add/remove, no copy per placement; the chunk is
marked unsaved after a change). Plain pickaxe blocks stop being tracked once a chunk has 4,096 entries (bounds save
size: a long is 8 bytes, so at most ~32 KB per chunk from stone). Valuable blocks (ores, logs, melon, pumpkin,
torchflower) are always tracked. A unit test adds 200k positions in well under 2 s.

## Known gaps (accepted for v1, from the 2026-11-30 review)
- Placed marks are only cleared by the 6-arg `dropResources` (survival breaks). Creative breaks, fire, explosions,
  pistons and `/setblock` leave the mark, so a natural block that later appears at that exact spot gives no XP.
  Fix if it matters: clear on `LevelChunk.setBlockState` when the block changes.
- FallingTree with `spawnItemsAtBreakPoint` on passes the hit position, so placed logs inside a felled tree are
  not recognised as placed (XP + bonus for them). Logs only; vanilla pos is used by Vein Mining.
- The client gametest entrypoint ships in the jar (template-wide; it only runs under the gametest property).
- Checked 2026-11-30 against the Vanilla Plus jars: **Veinminer 2.14.0 (Miraculixx, `veinminer-fabric-2.14.0.jar`)**
  breaks each extra block with `ServerPlayerGameMode.destroyBlock(pos)` (in `VeinMinerEvent`), the vanilla
  survival path, so every vein block goes through `dropResources` with the player: XP and bonus apply, real pos.
  FallingTree 26.3-25 is the version the research covered. Its trunk-loot percentage option can skip
  `dropResources` for some logs (no XP for those).

## Verification log
- 2026-11-30: 60 unit tests + 14-step client gametest green; CI green on push (27cb5d5).
- 2026-12-01: same gametest green with Controlify 3.5.3 + YACL 3.9.7 + Fabric Language Kotlin loaded (83 mods, no Proficiency errors).

