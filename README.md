<div align="center">

# Nimm Egg Manager

Stacks Cobbreeding eggs and shows their rarity and timer at a glance.

`0.2.0-alpha` · `Minecraft 1.21.1` · `NeoForge 21.1.265` · `Client + server`

[**Installation**](#installation) · [**Stacking**](#stacking) · [**What you see**](#what-you-see) · [**Settings**](#settings) · [**Build and tests**](#build-and-tests)

</div>

## Installation

Install the same JAR on the client and the server. You need Java 21, Cobblemon 1.8.4 and Cobbreeding 2.4.1 with their own dependencies (Kotlin for Forge, Architectury, and Cloth Config on the client). Cobbreeding's egg encryption can stay on.

> [!WARNING]
> Do not remove the mod while stacked eggs exist. Without it, only the first egg of each stack is left. Split the stacks first.

## Stacking

Eggs share a slot if they have the same **species and form**, the same **rarity** and nearly the same **timer** (at most 60 seconds apart). Up to 16 eggs fit in one stack. Every egg keeps its own IVs, nature, ability and gender.

| Action | Result |
|---|---|
| Pick an egg up or take it from a pasture | Joins a matching stack in the inventory |
| Shift-click | Joins a matching stack on the other side, if the whole stack fits |
| Left-click an egg onto another | Puts down as many as fit |
| Right-click with a stack in hand | Puts one egg down |
| Right-click a stack with an empty hand | Takes half |
| Sort button (Sophisticated Backpacks, Storage and Inventory Interactions) | Stacks everything that matches |

- The longer timer counts, so stacking never speeds up hatching. As before, timers only run in a player's inventory.
- When the timer is up, the eggs of a stack hatch one after another, about one per second.
- Renamed eggs, "random" eggs and eggs the server can't read stay on their own.
- To chests, hoppers and Tom's Simple Storage a stack is one item. They move it whole but don't combine eggs themselves. Dropping a stack drops all of it.
- A stack can't be used in recipes, so sixteen eggs never end up in one cake. Single eggs still work.

## What you see

- **Border:** gray for regular, gold for shiny, lavender for Astral, red for Lucid.
- **Top left:** time until it hatches. An Incubator ability such as Flame Body makes it run faster.
- **Bottom right:** number of eggs, on top right in Tom's terminals. Single eggs with at least four perfect IVs show a badge such as `5V`.
- **Hover, species owned in your Pokédex:** species, nature, ability, gender and IVs (HP/Atk/Def/SpA/SpD/Spe) of every egg in the stack. The top one hatches first. Hatching or catching the species both count.
- **Hover, species not owned:** `???`, rarity, number of eggs and time.

The server reads encrypted eggs and sends the stats of an egg only to players who own the species. The species name is part of Cobbreeding's own item data, so a modified client can still find it.

## Settings

`serverconfig/nimmerland_egg_manager-server.toml` (sent to the clients):

| Setting | Default | Meaning |
|---|---|---|
| `maxEggsPerStack` | 16 | 1 to 64. 1 turns stacking off, existing stacks stay. Larger stacks mean more data per slot. |
| `timerToleranceSeconds` | 60 | How far timers may be apart |

`config/nimmerland_egg_manager-client.toml`: switch borders, timers, tooltips, IVs and badges on or off, and change the colors.

## Performance

- A stack counts down as one item, however many eggs it holds.
- An egg is decrypted once and then remembered (up to 4096 eggs). Clients ask for eggs in small batches, with a limit per player.
- A full stack of 16 is about 3 KB of data.

## Build and tests

Run `python3 scripts/fetch_dependencies.py` and `gradle clean build` on Java 21. The JAR is in `build/libs/`.

Checked on 2026-12-25 with Cobblemon, Cobbreeding, the Sophisticated mods and Tom's Simple Storage, on a dedicated server and in a single-player client: random clicking, sorting, saving and hatching lost, duplicated or changed no egg. Not checked yet: the full modpack and several players at once. See the [test checklist](docs/ALPHA-TEST.md).
