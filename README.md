<div align="center">

# Nimm Egg Manager

Search, sort and group Cobbreeding eggs without moving the underlying stacks.

`0.1.0-alpha` · `Minecraft 1.21.1` · `NeoForge 21.1.265` · `Client + server`

[**Installation**](#installation) · [**Inspection**](#inspection) · [**Controls**](#controls) · [**Build and verification**](#build-and-verification)

</div>

> [!NOTE]
> **Inspection is off by default.** With inspection enabled, players need **OWNED** Pokédex progress to see species details. Other entries appear as `???`.

## Installation

Install the same test JAR on the client and server. Use Java 21, Cobblemon 1.8.4, Cobbreeding 2.4.1 and their required dependencies. Cobbreeding requires Kotlin for Forge and Architectury, plus Cloth Config on the client.

## Inspection

Inspection defaults to off. For a disposable test world, set `allowInspection = true` in the server's `nimmerland_egg_manager-server.toml` and restart. Inspection also requires Cobbreeding encryption to be off on the server and an explicit plaintext properties component. The mod never changes either setting or reads the encrypted backup. Keep encryption enabled wherever confidentiality is required.

The server sends only a policy flag. The viewer needs **OWNED** Pokédex progress. Unregistered, seen-only and unavailable species share one `???` identity with no classification, timer, IVs or other attributes. Hidden tooltips are replaced even if extra tooltip details are disabled. The operator command `/eggmanager inspect` checks the caller's Pokédex. This display policy cannot protect data already sent to a client, native egg model variants or independent third-party views.

## Controls

In a container with an empty cursor and no focused text field, press **Alt+O**. Use **Tab** to sort, **G** to switch between virtual groups and individual stacks, **F** to search, **R** for rarity, **I** for perfect IVs, **T** for time, arrows or the wheel to page and **Esc** to exit search or close. No stacks are moved or merged.

Edit `config/nimmerland_egg_manager-client.toml` for borders, RGB colors, timers, counters, tooltips, IVs, badges and the organizer shortcut. Timers show base-rate estimates. Badges require all six explicit IVs. Menu counters include active player slots. Tom's organizer uses the synchronized network list separately, while its overlays follow visible terminal slots.

## Build and verification

Run `python3 scripts/fetch_dependencies.py` and `gradle clean build` on Java 21. The JAR is in `build/libs/`. To include optional adapter tests, add `-PstorageJars=/path/to/storage-jars` with the four JARs listed in [compatibility notes](docs/COMPATIBILITY.md).

Use the [alpha checklist](docs/ALPHA-TEST.md) before deployment. Automated checks do not establish multiplayer or runtime compatibility.
