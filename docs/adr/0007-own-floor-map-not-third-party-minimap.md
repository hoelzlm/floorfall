# Own Floor Map, not a third-party minimap mod

The **Floor Map** is written inside this mod as part of the game's interface, not provided by Xaero's Minimap, JourneyMap or VoxelMap. We chose this because its rules (nothing shown until explored, **Safe Room Doors** and a **Boss** defeat revealing areas, **Stairwells** shown only through **Stairwell Aids**) have no hook in any of them, and the big ones are closed source with unconfirmed redistribution terms, so a modpack could only switch their features off and not force them on. The cost is maintaining our own renderer across Minecraft 26.x changes. A modpack remains fine as a way to install the mod with others.

## The server surveys the Floor, the client only draws

The map used to colour each column by its block's vanilla map colour. Marble walls and floor share one, so Floor 1 was a blank disc, and columns whose chunk was not loaded stayed grey, also after a visit to the **Safe Room**.

- `MapSurvey` turns every planned cell into 16 by 16 **Terrain** values once, at server start, from the template alone. It walks in from the cell's edges, climbing only stairs and slabs, so a raised hall is floor while a machine of the same height is an obstacle. The adapter only sorts block states into `Material`.
- A cell's **Terrain** is sent once, when the **Crawler** first reveals part of it, and again whenever the map is shown again. So an area a **Boss** defeat reveals is drawn even where nothing is built yet.
- What a **Crawler** builds and whether a **Boss** gate is closed do not appear on the map: a gate is a doorway.
- A **Stairwell**'s stone hut is drawn as plain floor. Otherwise its outline inside a **Painted Area** would give the exact spot away.
- **Boss** marks come from the server's knowledge of each living **Boss** (its planned place until its cell is built, then where it was last loaded), not from a scan around the **Crawler**, so they have no radius.
- The client keeps the map in 256 by 256 textures and repaints only changed cells. A frame draws a few quads at any zoom.
