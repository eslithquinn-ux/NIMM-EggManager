<p align="center">
  <img src="src/main/resources/nimmerland_egg_manager_icon.png" alt="Nimm Egg Manager icon" width="128">
</p>

# Nimm Egg Manager

Stacks your Cobbreeding eggs and shows their rarity and timer at a glance.

<img src="docs/images/egg-stack.png" alt="A stack of 16 Lucid Riolu eggs in a chest. Hovering lists every egg with its own timer, nature and IVs." width="560">

`0.3.1-alpha` · `Minecraft 1.21.1` · `NeoForge 21.1.265` · `Client + server`

## Stacking

Eggs of the same **species, form and rarity** share a slot, up to 16 in one stack. Every egg keeps its own timer, IVs, nature, ability and gender.

- Eggs you pick up join a matching stack by themselves.
- **Left-click** an egg onto another to stack them.
- **Right-click** with a stack in hand to put one egg down.
- **Right-click** a stack with an empty hand to take half.
- **Sort buttons** of Sophisticated Backpacks, Storage and Inventory Interactions stack everything that matches. So do the sort buttons in Tom's Simple Storage.

Eggs only count down in a player's inventory, all at the same time. Renamed and "random" eggs don't stack.

## What you see

- **Border:** gray is regular, gold is shiny, lavender is Astral and red is Lucid.
- **Top left:** time until the next egg hatches.
- **Bottom right:** number of eggs. A single egg with four or more perfect IVs shows a badge such as `5V`.
- **Hover:** timer, nature, ability, gender and IVs of every egg, if you have caught or hatched that species before. Otherwise you only see `???`, rarity, number and time.

## Install

You need Cobblemon 1.8.4 and Cobbreeding 2.4.1, with the mods those two need (Kotlin for Forge, Architectury, and Cloth Config for players).

1. Download the newest `.jar` from [Releases](https://github.com/eslithquinn-ux/NIMM-EggManager/releases).
2. Put it in the `mods` folder of the server **and** of every player. Both need the same version, so update them together.

> [!WARNING]
> Split all egg stacks before you remove the mod. Without it, only the first egg of each stack is left.

## Settings

- **Server:** `maxEggsPerStack` in `serverconfig/nimmerland_egg_manager-server.toml` (1 to 64, default 16). 1 turns stacking off.
- **Player:** switch borders, timers, tooltips and badges on or off and change the colours in `config/nimmerland_egg_manager-client.toml`.

[Technical notes](TECHNICAL.md) · [Licence](LICENSE)
