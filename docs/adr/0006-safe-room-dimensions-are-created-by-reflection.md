# Safe Room dimensions are created, and Floor dimensions replaced, by reflection at runtime

NeoForge has no public API to add a dimension while the server runs, and the Safe Room of ADR 0005 must appear on a **Crawler**'s first entry. The adapter therefore builds a `ServerLevel` itself and registers it in the private `levels` map of `MinecraftServer`, reading the private `executor` and `storageSource` fields reflectively. We accepted this over pre-registering a fixed pool of Safe Room dimensions in a datapack, which caps the number of **Crawlers**, and over a shared dimension with a plot per **Crawler**, which gives up the privacy and trivial deletion ADR 0005 chose.

Limits that follow from it. The fields are private, so a Minecraft or NeoForge update can break creation; failure is logged and the **Crawler** stays outside. A created level is not in the world's dimension registry, so it is not reloaded on server restart and a restart loses the engine's Safe Room state too (see issue #18). Creation is deferred to the end of the server tick, because adding to `levels` while the server iterates it fails. Deletion removes the level from the map, closes it and deletes its dimension folder, and logs rather than fails if any step throws.

## Floor dimensions are replaced the same way

A new **Crawl** (ADR 0008) must give every **Floor** back as an empty dimension: no built blocks, mobs, **Boss** or gate state. A **Floor** dimension is declared in a datapack (`data/crawlmode/dimension/floor_N.json`), so unlike a Safe Room it is in the dimension registry and is loaded at server start. We still replace its `ServerLevel` object ourselves, with the same private `levels`, `executor` and `storageSource` access and the same shared helper (`DynamicLevels`), rather than deleting region files under a level that is still open, or keeping built blocks and resetting them cell by cell, which leaves item and entity data behind.

What differs from a Safe Room:

- The key stays registered. The level is removed from `levels`, closed, its folder deleted and a new `ServerLevel` for the same key (same dimension type, generator and seed) is put back. Registry-backed lookups such as `server.getLevel(key)` keep working; only the level object changes.
- The logical state is dropped first and rebuilt last. In the same tick as the discard the adapter forgets the **Floor**'s layout, **Boss** state and open-seal flag, and moves every player to the overworld spawn; the old level then has no state and no players to act on. The deferred step (end of tick, for the reason above) replaces the dimension and only then generates the new layout, so no mob, **Boss** or gate state survives and the new layout never meets the old level.
- A **Floor** whose spawn cell was never built is not replaced, because there is nothing to discard; its logical state is still reset.

Risks that follow. Anything that cached the old `ServerLevel` (another mod, a held reference in a task) keeps pointing at a closed level. A failure of any step is logged and leaves that **Floor** missing until the next restart, since the old level is already gone. The private field names are the same fragile surface as for Safe Rooms and the build fails to load nothing at compile time, so a Minecraft update is caught only when a **Crawl** is played; `smokeTest` does not discard a **Floor**.
