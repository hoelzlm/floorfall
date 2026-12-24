# The Night Train follows a timetable

Real trains pass through the tunnels of Floor 4 and hurt whoever stands on the **Track**. Three things make that possible without state, without cost where nobody is, and without unfair deaths.

## When it comes is computed, not remembered

`TrainLines` joins neighbouring cells whose templates have the same `track` into lines when the **Floor** is planned. `Timetable` derives from the first cell of a line and the game time when its next train leaves, every 60 to 80 seconds, in turn from either end. Nothing is stored, so there is nothing to save (ADR 0021), all players see the same train, and two lines rarely run together. The entity `NightTrain` exists for one passage only and is never saved. It is made only if a **Crawler** is within 24 blocks of the line, so an empty tunnel costs one remainder a tick.

The alternative, a train that travels round the whole **Floor**, would need loaded chunks nobody is in, and could not be announced everywhere it matters.

## It is fair

- Five seconds of notice: the rails glow red along the whole line, a horn sounds, the headlight comes closer.
- There is a place beside the **Track** within seven steps of every spot on it. `FloorFourTest` walks a hundred **Floors** to check it.
- A line ends at a **Lair** and does not run while a **Boss** gate on it is closed, since a gate could cut off the way aside.
- One passage hits each body once, for 45 percent of a **Crawler**'s full health and 60 percent of a monster's. It passes armour, because a share that armour could shrink to nothing would teach nobody to look at the rails. It throws aside, off the **Track**.
- **Bosses**, pets, traders and guides are spared.

Monsters are hit too, on purpose: a **Crawler** may lure them onto the **Track**. Such a kill counts for nobody unless a **Crawler** had hurt the monster shortly before.

## The same train serves two others

`Service` holds notice, length and speed. The Stationmaster's express brings its own lane mark and damage from the **Boss** fight, and the weapon Right of Way calls one that harms monsters only.
