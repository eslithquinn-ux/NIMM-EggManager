# Nimm-Egg-Manager
A lightweight Cobblemon add-on for advanced Pokémon egg inspection, highlighting, sorting, grouping and storage integration. Developed for Nimmerland SMP.

## Development status
Uncompiled alpha foundation. Not ready for deployment. No client UI or inventory modifications are enabled yet.

## Local build
Java 21, Gradle 8.10.2, NeoForge 21.1.265, Minecraft 1.21.1. Place the supplied Cobblemon 1.8.4 and Cobbreeding 2.4.1 JARs in a local `libs/` directory. Run `gradle build`. Additional compile dependencies may be needed after the first build. Never commit dependency JARs or private configuration.

## Safety
No decryption, mutation, rerolling or physical stacking. Server authorization must be implemented before exposing egg attributes. Missing values remain unknown.

See [development roadmap](docs/ROADMAP.md).

## Operator diagnostic (pending compilation)
Enable `allowInspection` in the generated server config `nimmerland_egg_manager-server.toml` (default false). Restart the server after editing. Hold an egg and run `/eggmanager inspect` as an operator (permission level 2). The command reads the held stack only and rejects encrypted eggs or an encryption-enabled Cobbreeding server. It does not modify incubation or Pokémon data.

## CI
The Build alpha workflow fetches exact public dependencies by SHA-512 from Modrinth and verifies the downloads before compiling. If the uploaded binaries are not indexed publicly, CI will fail rather than silently substitute another version. Successful builds publish a JAR artifact. No runtime tests have been completed.

## Experimental client tooltips
With the synchronized server inspection policy enabled, the client tooltip event adds available plaintext species, form, nature, ability, gender, classification and base-rate incubation duration. Install the mod on both client and server. This feature is pending compilation and multiplayer verification; it must not be used as an access-control boundary for plaintext already present on a client. No slot overlays, counters or sorting are implemented yet.

## Experimental slot overlays
Container foreground rendering adds gold (shiny), lavender (Astral), and crimson (Lucid) borders, plus compact base-rate incubation labels. No species names are rendered in slots. The synchronized inspection policy and encryption checks still apply. The overlay is read-only and currently targets standard AbstractContainerScreen slots; custom storage terminals and rendering coordinates require runtime validation. Personal Pokédex integration compiled successfully in build 11. The new overlay is pending compilation and runtime tests.

## Personal display configuration
Edit `config/nimmerland_egg_manager-client.toml` to toggle `showBorders`, `showTimers`, `showCounters`, and `showTooltips`. Colors `shinyColor`, `astralColor`, and `lucidColor` are decimal RGB integers from 0 to 16777215. All features remain subject to server inspection policy. Counters sum inspectable stacks in active menu slots, including player slots; S, A, L and ? denote ordinary shiny, non-shiny Astral, Lucid and unknown classification respectively. They are not storage-network totals or Pokédex discovery counts. Build 13 verified the previous overlay compilation; this configuration and counter update requires compilation and runtime validation. No in-game settings menu yet.

## Organizer foundations
`EggOrganization` projects snapshots into viewer-safe entries, sorts by visible species, classification, timer or slot, and groups by visible species and classification without merging stacks. Unknown species use `???`. `EggStackSafety` provides advisory helpers for future inventory adapters; physical egg merging is denied even for identical components until incubation and hatching are verified. These helpers are not yet connected to a GUI or external mods and do not intercept third-party sorting or stacking. Build 19 compiled the preceding client settings and counters. Organizer changes are pending compilation and runtime validation.
