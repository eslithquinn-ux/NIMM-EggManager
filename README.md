<div align="center">

# Nimm Egg Manager

Stacks Cobbreeding eggs and shows their rarity and timer at a glance.

`0.3.1-alpha` · `Minecraft 1.21.1` · `NeoForge 21.1.265` · `Client + server`

[**Download**](https://github.com/eslithquinn-ux/NIMM-EggManager/releases) · [**Installation**](#installation) · [**Stacking**](#stacking) · [**What you see**](#what-you-see) · [**Settings**](#settings) · [**Build and tests**](#build-and-tests)

<img src="docs/images/egg-stack.png" alt="A stack of 16 Lucid Riolu eggs in a chest. Hovering lists every egg with its own timer, nature and IVs." width="560">

</div>

## Installation

Download the JAR from the [releases](https://github.com/eslithquinn-ux/NIMM-EggManager/releases). Install the same JAR on the client and the server. You need Java 21, Cobblemon 1.8.4 and Cobbreeding 2.4.1 with their own dependencies (Kotlin for Forge, Architectury, and Cloth Config on the client). Cobbreeding's egg encryption can stay on.

> [!WARNING]
> Do not remove the mod while stacked eggs exist. Without it, only the first egg of each stack is left. Split the stacks first. Client and server need the same version.

**Updating:** replace the old JAR on the server and in the client pack at the same time. Stacks made with 0.2.0 keep all their eggs. The Alt+O window of 0.1.0 is gone.

## Stacking

Eggs share a slot if they have the same **species and form** and the same **rarity**. Up to 16 eggs fit in one stack. Every egg keeps its own **timer**, IVs, nature, ability and gender. The stack shows the lowest timer. When that egg has hatched, the next one comes up.

| Action | Result |
|---|---|
| Pick an egg up or take it from a pasture | Joins a matching stack in the inventory |
| Shift-click | Joins a matching stack on the other side, if the whole stack fits |
| Left-click an egg onto another | Puts down as many as fit |
| Right-click with a stack in hand | Puts one egg down, the one with the longest timer |
| Right-click a stack with an empty hand | Takes half |
| Sort button (Sophisticated Backpacks, Storage and Inventory Interactions, also in the player inventory) | Stacks everything that matches |
| Move-all buttons of the same mods | Join matching stacks on the other side. "Only matching items" moves eggs that have a matching stack there. |
| Deposit or pickup upgrade of a backpack | Joins matching stacks |
| Tom's Simple Storage: put eggs into a terminal (click, shift-click or space-click) | Joins a matching stack in the network |
| Tom's Simple Storage: sort type or sort direction button | Stacks all matching eggs in the network |

- All eggs of a stack count down together, exactly as if each had its own slot. As before, timers only run in a player's inventory. Eggs with the same timer hatch about one second apart.
- Renamed eggs, "random" eggs and eggs the server can't read stay on their own.
- Sophisticated Inventory Interactions adds its buttons to chests, barrels, shulker boxes and nearly every other storage window with at least 9 slots, so sorting works there too.
- Create's Item Vault has no window of its own. Connect a Tom's terminal to it and sort there. This also works on moving contraptions (with Create Contraption Terminals).
- To hoppers, pipes and other machines a stack is one item. They move it whole but don't combine eggs themselves. Dropping a stack drops all of it.
- A stack can't be used in recipes, so sixteen eggs never end up in one cake. Single eggs still work.

## What you see

- **Border:** gray for regular, gold for shiny, lavender for Astral, red for Lucid.
- **Top left:** time until the next egg hatches. An Incubator ability such as Flame Body makes it run faster.
- **Bottom right:** number of eggs, on top right in Tom's terminals. Single eggs with at least four perfect IVs show a badge such as `5V`.
- **Hover, species owned in your Pokédex:** species, then timer, nature, ability, gender and IVs (HP/Atk/Def/SpA/SpD/Spe) of every egg in the stack. The top one hatches first. Hatching or catching the species both count.
- **Hover, species not owned:** `???`, rarity, number of eggs and time.

The server reads encrypted eggs and sends the stats of an egg only to players who own the species. The species name is part of Cobbreeding's own item data, so a modified client can still find it.

## Settings

`serverconfig/nimmerland_egg_manager-server.toml` (sent to the clients):

| Setting | Default | Meaning |
|---|---|---|
| `maxEggsPerStack` | 16 | 1 to 64. 1 turns stacking off, existing stacks stay. Larger stacks mean more data per slot. |

`config/nimmerland_egg_manager-client.toml`: switch borders, timers, tooltips, IVs and badges on or off, and change the colors.

## Performance

- A stack counts down as one item, however many eggs it holds. The timers of the other eggs are stored relative to the first.
- Sorting a Tom's network spends at most about 10 ms per click on reading eggs it has not seen yet. With hundreds of new eggs, click again to continue.
- An egg is decrypted once and then remembered (up to 4096 eggs). Clients ask for eggs in small batches, with a limit per player.
- A full stack of 16 is about 3 KB of data.

## Build and tests

Run `python3 scripts/fetch_dependencies.py` and `gradle clean build` on Java 21. The JAR is in `build/libs/`.

Checked on 2026-12-25 with Cobblemon, Cobbreeding, the Sophisticated mods, Tom's Simple Storage and Create (Item Vault, standing and on a contraption), on a dedicated server and in a single-player client: random clicking, every button in the table, saving and hatching lost, duplicated or changed no egg, and stacked eggs hatched on the same tick as single ones. Not checked yet: the full modpack and several players at once. See the [test checklist](docs/ALPHA-TEST.md).
