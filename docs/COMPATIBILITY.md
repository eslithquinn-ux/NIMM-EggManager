# External inventory compatibility

Egg Manager is read-only. It does not intercept external transactions or alter maximum stack sizes.
The EggStackSafety helpers are advisory and do not enforce third-party behavior.

## Acceptance matrix (not yet executed)

- Vanilla, Sophisticated Storage, Sophisticated Backpacks, Tom's terminal: move eggs, reopen menu, compare quantities and all item components.
- External sorters: rearrange eggs with different species, IVs, shiny/aspects and incubation timers; verify exact component multiset conservation.
- External stackers: do not enable physical egg merging until multi-count incubation and hatching are verified. Test identical and different components separately in a disposable world.
- Test partial transfers, full destinations, disconnects, and server restarts.
- Unknown species must remain masked after sorting, filtering, grouping and transfer.
- Encryption enabled: no inspection or cached metadata.
- No client-only assertion is proof of server-side conservation.

A successful compilation is not a runtime compatibility result.
