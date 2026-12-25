# The end of the world happens on the screen

The ground opens under everybody before the Apocalypse, and a Floor comes apart in its last minute. Yet the overworld must be the same afterwards, chests and crash included, nobody may be hurt before the timer says so, and the way to a Stairwell must stay free. So the server changes no block and moves nobody. It tells each Crawler which show runs and how many ticks are left, and the client breaks its own copy of the world.

- **The engine decides who sees what.** `Endings` picks one show per Crawler (the Upheaval, the Crumbling, the fall, a distant rumble or none) from the countdown or the Floor Timer. It sends a show when it changes, when the time drifts and again every five seconds. Joining late, coming back and changing the Floor need no case of their own, and several Parties on several Floors neither.
- **The client swaps blocks for the Hollow**, a block that is not seen but keeps exactly the collision of what stood there, slabs and fences included. The server knows nothing of it, so the client may not let a Crawler fall where the server has ground. The real blocks fly off as pieces built from their own models. The show ends by putting the blocks back, and leaving the level forgets them.
- **The fall is a camera.** In the last 35 ticks before the Apocalypse the view leaves the body and drops into the dark, which holds until Floor 1 is there. The fall at the end of a Floor comes after the elimination, never before it.
- **The light never strobes.** Lamps and sky swell slowly, at most two flashes in any second, whatever the accessibility settings say; `SteadyLightTest` holds the whole curve to it.
- **What stays standing is planned.** `RuinPlan` comes from the Floor's layout: Stairwells and their neighbours, every room on a shortest way to a Stairwell, the walkways, and the line of sight to a Stairwell nearby.

We rejected real falling blocks on the server, which cost ticks, drop items, touch chests and need a repair after a crash. We rejected particles and shaking alone, which leave the ground whole. The price is that a pit can be walked over, so pits open away from the walkways, and that a monster far off in a dropped room is seen standing on nothing. Whoever lives is always drawn, and a room with a monster or a Crawler within 16 blocks comes back and stays, so nobody is attacked by something they cannot see.

`/crawl apocalypse` now leaves six seconds for a short Upheaval. `/crawl apocalypse now` starts at once, for tests and the smoke run.
