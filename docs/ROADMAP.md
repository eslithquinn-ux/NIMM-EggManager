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
