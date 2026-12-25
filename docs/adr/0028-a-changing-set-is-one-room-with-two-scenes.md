# A changing set is one room with two scenes

Floor 8 is a studio lot, and its stages change their scenery while **Crawlers** are on them. A room that rebuilds itself can trap, crush or cut off, so what may change is fixed in the template and not decided while the game runs.

## Declared, so that it can be walked before it is played

A room template may give a second scene (`scene`, ADR 0004). Only the places that differ ever move, and the ground and the outer walls never do, so **Gates**, **Safe Room Doors** and **Stairwells** keep their places. Both scenes are whole rooms, so the tests walk every Floor in both, and walk out of each changed room from every spot a Crawler could have stood on.

## It waits for people and gives way to them

A set change is announced five seconds ahead: chalk on the floor where scenery will stand, a count over the hotbar and a bell. No block is ever set into a living thing; the place waits until it is left. What a Crawler built in the way breaks and drops. The scenery itself stays protected, what a Crawler builds stays theirs.

## Called by the clock, never in a Lair

`CallSheet` derives from the cell and the game time when a stage is called, so nothing is stored for the timetable (compare ADR 0023). A stage only changes while somebody is near, and **Lairs** never do: a **Boss** fight has its own marks to read.

Which scene a room shows is not saved: after a restart the Floor stands as it was generated (ADR 0021).
