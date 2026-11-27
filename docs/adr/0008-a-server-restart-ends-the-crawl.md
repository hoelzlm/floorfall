# A server restart ends the Crawl, and only one Crawl exists at a time

The Crawl engine's state, the **Floor Timer** (counted in server ticks), the **Floor** dimensions and the Safe Room levels of ADR 0006 live in memory and are not saved, so a restart cannot resume a **Crawl**. We chose a clean slate over persisting all of it: a restart ends the **Crawl**, the server deletes leftover Safe Room folders at start so old chests cannot reappear, and the next **Apocalypse** begins a new **Crawl**. Persisting engine state, generated **Floors** and reflection-built levels together is a large feature with little v1 value.

Only one **Crawl** exists at a time. Starting a new one discards every **Floor** dimension and Safe Room of the previous one and rebuilds them on demand, so no built blocks, mobs or Boss and gate state carry over.
