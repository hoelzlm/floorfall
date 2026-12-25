# Every Party has an Arrival Slot

Every Floor has ten Arrival Slots, as many as there can be Crawlers. `ArrivalPlanner` derives them from the finished layout, the Lairs and the rooms with a Safe Room Door, so they are a pure function of seed and Floor data and are the same after a restart. They are chosen after everything else, not before the Stairwells as the spec had it: chosen first, they would have moved Stairwells, Bosses and Doors and replaced a quarter of the rooms by harmless ones for somebody who plays alone.

- Slot 0 is the middle of the start, as in 2.0.0. No Safe Room Door is planned in that room any more; this moves Doors only on the few Floors that had one there.
- Then one slot in each further Section without a gate, at least 112 blocks from every slot before it, in a village where the Section has one, since a monster never follows a Crawler into a village, otherwise in a room with few doorways.
- Then the room farthest from all slots so far, until there are ten. Corridors count only when the rooms have run out: Cold Storage has nine calm rooms, its tenth slot is in a corridor.
- A slot is never in a Stairwell room, a Lair, a room with a Safe Room Door, on a track, in a Blast Freeze hall, a tidal room, a changing set or a room with Footlights. A Crawler stands on dry ground with a free block all around, away from traders.

Two Sections without a gate besides the start used to be luck. `Sections` (engine/floorgen) now draws again until at least two links leave the start and, from four Sections on, at least one does not, so there is always something behind a gate. A seed that met this before gives the same Floor as before.

`Arrivals` in the engine hands the slots out: at the Apocalypse to the Parties present in order of founding, then to those who are alone, and later to whoever arrives without one. It stores Party to slot and Crawler to slot and is part of the saved Crawl, because the order of founding alone would shift when a Party disbands. A Party founded in the dungeon takes over the slot of its founder; whoever changes Party arrives with the new one from the next arrival on; a slot is free again when its Party is gone or out. An eleventh holder shares the slot with the fewest.

Only slots that somebody holds are kept quiet: no monster is placed in the room, nor within 32 blocks in sight of it, nor, unless it is a village, in the rooms joined to it. Out of sight alone was not enough: played on Floor 1, monsters strolled in within seven seconds. Monsters are finite, so those that would have stood in the quiet rooms stand in the other rooms of the Section, up to three more in each. Three Parties find at least nine in ten of the monsters a Crawler alone finds; ten who all go alone find about half on Floors 1 and 2, where no villages are. A Crawler alone finds exactly what 2.0.0 had. If a slot is first taken when its surroundings are already built, the monsters that would not have been placed are removed; they do not count as fallen.

`Effect.PullToFloor` names no slot. The adapter asks the engine when it moves the Crawler, since a Floor that is being rebuilt delays that by a tick.

Members of a Party arrive in one room on places of their own (`ArrivalPlanner.placesAround`, by their position in the Party), two blocks apart where the room allows.

Whoever rejoins while the Floor still stands stays where they left. The adapter reports with `Event.PlaceKept`, before the join, that the place is built, free, above ground and not in a Lair where others fight a living Boss; the engine believes it only for somebody it saw leaving that Floor since the server started, so after a restart it is the slot (ADR 0021). Whoever fought alone comes back into the Lair, so that leaving is no way out of it; if mates or rivals fight on, the slot keeps a Crawler from appearing in the middle of an attack.
