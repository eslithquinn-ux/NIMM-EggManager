# First playable alpha

Use a disposable copy of the server and client. Install matching mod jars on both sides. Enable allowInspection in the world server configuration only if desired. Keep Cobbreeding encryption enabled if inspection must remain unavailable.

## Acceptance checks
- Launch dedicated server and client; join and reconnect.
- Have two players with different Pokédex progress inspect the same egg. Check unseen, seen-only, owned and revoked states. Check the operator command, advanced tooltips, disabled tooltips, counters, badges, search, filters and both organizer views.
- Revoke inspection or enable encryption while an old plaintext egg is visible. Verify immediate masking after policy sync, then reconnect and switch worlds. Check encrypted-only eggs and dual-component plaintext eggs separately.
- Compare all six IVs with hatched results, including zero and partial data. Check timer changes, storage pauses and accelerated incubation separately.
- Verify shiny, Astral and Lucid borders, timers and IV badges.
- Open Alt+O; test F, G, R, I, T, Tab, arrows, mouse wheel and Escape. Check focused text boxes, carried stacks, filter slots, ghost slots and multiple GUI scales.
- Check vanilla chests, Sophisticated Storage, Backpacks and Tom terminals, including scrolling and wireless access.
- Compare actual egg counts and components before and after external sorting.
- Do not enable physical egg merging until multi-count hatching is proven safe.
- Test inspection denial and encryption, including reopening menus.
- Check logs and frame times with large inventories.

Compilation and unit tests do not establish runtime compatibility. Optional adapters may fail closed. Report logs, mod versions and reproduction steps before production deployment.
