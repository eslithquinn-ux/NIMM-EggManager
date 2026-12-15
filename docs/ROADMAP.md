# Roadmap

- [ ] Compile and validate read-only reader against exact dependencies.
- [ ] Server authorization and configuration, deny by default.
- [ ] Client tooltips, shiny/Astral/Lucid highlights, timers and counters.
- [ ] Verify missing attributes and encrypted eggs remain hidden.
- [ ] Server-authoritative sorting and filtering.
- [ ] Virtual grouping without changing stacks.
- [ ] Sophisticated Storage, Backpacks and Tom's Simple Storage adapters.
- [ ] Multiplayer, performance, data-loss and duplication tests.

Never decrypt or mutate eggs in the inspector. No physical stacking until independently validated.

## Discovery privacy (required before UI release)
- Resolve registration against the viewing player's own Pokédex, never a global registry. Unknown or unavailable registration must display `???`.
- Require caught/registered status, not merely seen, pending verification of Cobblemon API semantics.
- Hide identity-revealing form, ability and other identifying details for unknown eggs. Preserve permitted shiny indicators and timers.
- Unknown eggs must share an unknown species sorting/filtering/grouping key; never expose raw species through search, group counts or network responses.
- Apply the same rule to the operator inspection command by default.
- Test two players with different registration states viewing the same egg.

## Cross-mod inventory compatibility
- Prefer vanilla ItemStack and menu contracts; do not require a specific sorting or stacking mod.
- External sorting must preserve entire stacks and all components. Do not expose undiscovered species as public sort keys.
- Never increase egg max stack size automatically. Component equality alone is not sufficient until Cobbreeding incubation and hatch behavior for multi-count stacks is verified.
- Never merge differing components, timers, encrypted payloads or inherited properties; preserve opaque data without decrypting.
- Virtual groups retain individual stack identities and are not physical stacks.
- Test external sort, transfer, split, merge, hatch and reconnect with conservation of item count and full component data. Add optional adapters only where standard contracts are insufficient.
- Prioritize Sophisticated Storage/Backpacks, Tom's Simple Storage and generic inventory sorters; unsupported mods must not be advertised as universally verified.
