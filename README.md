# Nimm-Egg-Manager
A lightweight Cobblemon add-on for advanced Pokémon egg inspection, highlighting, sorting, grouping and storage integration. Developed for Nimmerland SMP.

## Development status
Uncompiled alpha foundation. Not ready for deployment. No client UI or inventory modifications are enabled yet.

## Local build
Java 21, Gradle 8.10.2, NeoForge 21.1.265, Minecraft 1.21.1. Place the supplied Cobblemon 1.8.4 and Cobbreeding 2.4.1 JARs in a local `libs/` directory. Run `gradle build`. Additional compile dependencies may be needed after the first build. Never commit dependency JARs or private configuration.

## Safety
No decryption, mutation, rerolling or physical stacking. Server authorization must be implemented before exposing egg attributes. Missing values remain unknown.

See [development roadmap](docs/ROADMAP.md).
