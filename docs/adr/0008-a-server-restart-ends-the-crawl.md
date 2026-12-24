# A server restart ends the Crawl, and only one Crawl exists at a time

Superseded by ADR 0021. Kept for the reasons of its time.

The Crawl engine's state, the **Floor Timer** (counted in server ticks), the **Floor** dimensions and the Safe Room levels of ADR 0006 live in memory and are not saved, so a restart cannot resume a **Crawl**. We chose a clean slate over persisting all of it: a restart ends the **Crawl**, the server deletes leftover Safe Room and **Floor** folders at start so old chests, built blocks and mobs cannot reappear (the **Floor** folders before the levels load, since those dimensions are open from then on), a player who logged out on a **Floor** or in a Safe Room is sent to the overworld spawn on login (Minecraft would put somebody whose dimension is gone at the same coordinates of the overworld, inside the ground), and the next **Apocalypse** begins a new **Crawl**. Persisting engine state, generated **Floors** and reflection-built levels together is a large feature with little v1 value.

Only one **Crawl** exists at a time. Starting a new one discards every **Floor** dimension and Safe Room of the previous one and rebuilds them on demand, so no built blocks, mobs or Boss and gate state carry over. What a player carries is not part of that: a **Crawler** keeps what they own at the **Apocalypse**, and that includes coins, weapons and **Loot Boxes** from an earlier **Crawl**. Emptying inventories would take ordinary belongings too, and nothing marks where an item came from.

## The end of a Crawl

A **Crawl** is over when its last **Floor** collapses or nobody is left in it. From then on no timer runs, nobody is pulled anywhere, and whoever joins stays in the overworld with a line of the Host. It never starts again by itself: single-player offers a fresh **Crawl**, and `/crawl apocalypse` begins one from a clean world, on a server too. That command works in two steps, because players may leave the old **Floors** only while no **Crawl** runs: the engine clears everything and ends its answer with `BeginAnew`, which the adapter answers with the actual **Apocalypse**.

A collapse is final, also for those who were offline. A **Crawler** whose **Floor** collapsed while others played on is eliminated on rejoining, in both **Elimination** modes. Otherwise logging out before each collapse would be a free way down past every **Stairwell**. The **Floor Timer** stands still while nobody is online, so nobody loses a single-player **Crawl** by quitting. An offline **Crawler** whose **Floor** still stands keeps the **Crawl** going.

Spectators of a **Crawl** that is gone may come back later, found on a **Floor** they do not belong to. The adapter reports that before it reports the join, so they are playing again before the running **Crawl** takes them in.
