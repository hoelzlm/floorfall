# A Crawl survives a restart

Supersedes ADR 0008. Nine **Floors** of 45 minutes are more than one sitting, so ending the **Crawl** with the server made the lower half of the dungeon unreachable for most. A restart now stops the **Crawl** and the next start goes on with it: who plays, who is out, who won, the **Floor** and the time left, everything the engine knows about each **Crawler**, their Safe Room with its chests, and which **Bosses** and monsters are dead.

## What is saved, and what is built again

Built **Floors** are not saved. Their folders are deleted at every start and the same seed builds them again where somebody walks, so a **Crawler** comes back at the arrival of their **Floor**. Only the traces of play are kept (`FloorTraces`): dead **Bosses** stay dead and their gates open, and a planned monster that died does not come back (`Fallen`), because experience and coins could be earned again by restarting otherwise. Survivors stand at their posts again with full health. Blocks a **Crawler** placed, items lying on a **Floor** and what stands in a furnace there are lost, which is no advantage to anybody.

Safe Rooms are the opposite: their contents are nobody else's to rebuild. Their levels stay on disk while the engine knows the room, and are opened again at server start, before the first player loads (ADR 0006 describes how). Folders of rooms the engine does not know are deleted.

## Every module saves itself

`Saved<Snapshot>` has two methods: `snapshot()` gives a record of plain values, `restore()` takes it. `CrawlEngine.Snapshot` collects those of all modules, `CrawlSave` adds the traces of the **Floors**. The engine knows neither files nor Minecraft; `SaveAdapter` stores the text.

`CompleteSaveTest` keeps this complete. It looks at every engine class for fields that can change, and fails for each that is neither a component of the same name in a snapshot nor listed in the test with a reason. **For a new module:** implement `Saved`, with component names equal to the field names, and add it to `CrawlEngine.Snapshot`, `snapshot()` and `restore()`. **For a new field:** add it to the snapshot of its module. The failure message says the same. A second test fails when the rich **Crawl** of the round trip leaves a part of the save empty, since a lost value would go unnoticed there; extend `RichCrawl`. State in an adapter is outside the reach of these tests: it must be a projection of the engine or be rebuilt.

Time is a count of **Crawl** ticks that goes on from the saved value (`CrawlClock`), so a snapshot may hold plain points in time (the end of a cooldown, the start of a **Floor**) and a timetable needs nothing extra. Time does not pass while the server is down.

The text is JSON written by Gson. Gson is a plain library that ships with Minecraft, in the same version, and is the only one the engine uses.

## When it is saved, and which side wins

What a **Crawler** carries is in Minecraft's player file, the rest in ours. If the two were from different moments, a crash would give a prize twice or lose it. So there is one save point that writes all of it in one tick: first the **Crawl**, then every player, then the Safe Rooms. It happens

- at the end of a tick in which something was given or decided that cannot be taken back (a **Loot Box**, a purchase, an **Elimination**, entering or leaving a Safe Room; the list is `SavePoints`),
- every minute, when a **Crawler** leaves, and when the server stops,
- whenever Minecraft writes a player file by itself (its autosave, the pause menu). The **Crawl** is then written with the first of those files, and the Safe Rooms once after the last one, when the overworld is saved, so that many players do not serialise and write everything many times over.

Players are written one per tick, so whoever rests in a Safe Room is written once more in the tick the rooms are written: what moves between a chest, a pocket and another Crawler's pocket is in one of them on disk, never in two or none. The same goes for what a **Crawler** drops and another picks up: while the players are being written, both are written once more in that last tick; at any other time the pick-up is itself a save point. If something is given that needs a save point while one is being written, it starts over with the **Crawl** and everybody, once, so that no pocket holds a prize the **Crawl** on disk has not given. The chests of a Safe Room with somebody inside are written at a save point only (`noSave` keeps Minecraft from doing it alone), so an item is never in the chest and in the pocket. A crash therefore throws everybody back to the last save point, a minute at most, with everything that belongs together.

Should the machine stop within the few milliseconds of a save point, the **Crawl** is the newer side, because it is written first, and it wins: stock that was sold stays sold, a **Boss** reward that was given stays given. The one exception is a **Loot Box** whose opening was just recorded while the player file still holds the box. One order must be the first, and we accept that window.

The file is written whole under another name and then moved into place, so there is no half save.

## Nothing is gained by a restart

- Prizes are rolled before they are shown (ADR 0019) and the rest of an **Unboxing** is saved with it.
- The time left is saved with the length its **Floor** began with. A setting changed in between counts from the next **Floor**.
- Shop stock, pantries, buffet, cooldowns, Mana and the choice of a **Calling** go on where they were.
- What belongs to the player and not to the engine is in the player file: inventory, effects of potions, the worn **Trinket** (ADR 0020), and the cooldowns of weapons, armour and **Trinkets** (`LastingCooldowns`). Those cooldowns count Minecraft's game time, which a crash can only set back, so they last longer then. What a **Trinket** or an **Armour Set** has gathered in the current fight (a row of kills, a charge, the way walked) is forgotten, as it is when a **Crawler** leaves.
- A **Sponsor Crate** that stood unopened falls again. The engine knows it as undelivered, so it exists once.
- An eliminated **Crawler** comes back as a spectator. In single-player they are offered the fresh **Crawl** again, and so is a winner.
- Whoever stays away while their **Floor** collapses is eliminated on coming back, before or after a restart.

Copying a world by hand is a way to cheat that we do not fight: whoever can do that can also use commands.

## A save that cannot be used

The first lines of the save name the shape of the records, the edition (mod version, world seed, places of the Safe Room Doors) and a checksum. If one of them does not match, or restoring throws, the **Crawl** ends: the file is kept beside the new one as `crawl.save-unusable`, the log says why, the server starts with a new countdown, and the Host tells each **Crawler** once (`crawl-lost`). There are no migrations. An update of the mod therefore ends a running **Crawl**, and that is on purpose: other templates mean other **Floors**, and a half fitting state is worse than a new season. The shape is computed from the records, so nobody has to remember a version number.

A world without a save, from an older version of the mod, starts as it always did. A **Crawler** found on a **Floor** the engine does not know them on is sent to the overworld spawn and hears the same line.

## Only one Crawl exists at a time

This part of ADR 0008 still holds. A new **Crawl** discards every **Floor** dimension and Safe Room of the previous one and rebuilds them on demand; the next save point overwrites the old save. What a player carries is not part of that: a **Crawler** keeps what they own at the **Apocalypse**, and that includes coins, weapons and **Loot Boxes** from an earlier **Crawl**. Emptying inventories would take ordinary belongings too, and nothing marks where an item came from.

A **Crawl** is over when its last **Floor** collapses or nobody is left in it. From then on no timer runs, nobody is pulled anywhere, and whoever joins stays in the overworld with a line of the Host. A restart does not change that and starts no new countdown. Single-player offers a fresh **Crawl**, and `/crawl apocalypse` begins one from a clean world, on a server too. While a Crawl runs that command is refused, and `/crawl end`, asked twice within ten seconds, calls the Crawl off: an offline survivor, or a start by mistake, must not hold a whole server for a **Floor** or two. It clears everything like the fresh **Crawl** and begins a new countdown. That start works in two steps, because players may leave the old **Floors** only while no **Crawl** runs: the engine clears everything and ends its answer with `BeginAnew`, which the adapter answers with the actual **Apocalypse**.

A collapse is final, also for those who were offline. Otherwise logging out before each collapse would be a free way down past every **Stairwell**. The **Floor Timer** stands still while nobody is online, so nobody loses a single-player **Crawl** by quitting. An offline **Crawler** whose **Floor** still stands keeps the **Crawl** going.

Spectators of a **Crawl** that is gone may come back later, found on a **Floor** they do not belong to. The adapter reports that before it reports the join, so they are playing again before the running **Crawl** takes them in.
