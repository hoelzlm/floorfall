# Water stays where a template puts it, and the tide is a function of the time

Floor 5 is under water. Flowing water would spread through open gates, wash Loot Boxes away and slow every fight, and deep water would ask a Crawler for a diving item.

- **Water is only ever still.** A basin is a cell of source blocks with something solid beside and below each of them, on every side that can be open. A unit test checks the templates, a game test stirs every drop of a real Floor and looks for spills. The ground under a gate is always dry, because a gate that closes on water would leave a leak or a gap.
- **Nobody has to dive.** Water is one block deep, up to the waist. Only a lift, a shaft of tide water, is deeper: it carries a Crawler up, and holding the jump key is all it asks.
- **The tide is computed, not stored.** Its height follows from the game time alone (`Tide`), so nothing has to be saved, every hall of a Floor moves together and a hall built later is right at once. Blocks are written without neighbour updates, so rising water never starts to flow.
- **A tide only ever closes a way for a while.** It gives a bell, a message and three seconds before it moves, and turns every half minute. A tide may shorten a way or open an extra one; whatever the Floor needs is reachable at both heights: low, the hollow is one step deep, and high, a Crawler wades or floats across it.
- **Creatures of the Floor wade.** Vanilla pathfinding avoids water and vanilla monsters swim up in it, which makes any basin a safe place. `wades=true` takes both away. No creature of the mod drowns, on any Floor.
- **Boss Lairs may hold basins**, and spots for eggs, circles and lamps are found over a basin one block deep too.
