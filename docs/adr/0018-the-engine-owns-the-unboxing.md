# The engine owns the Unboxing; the box in the world is only a show

Opening a **Loot Box** takes several seconds, and a Crawler can leave the Safe Room, die, log out or stop the server in the middle. The prizes are therefore rolled when the opening begins and kept by the engine (`Unboxings`, plain values). It gives them out one by one with `RevealPrize`; whatever ends the **Unboxing** early turns the rest into one `HandOutPrizes`. A prize is removed from the engine's list in the same step that hands it out, so it can be neither lost nor doubled.

`LootBoxShow` is an entity that is never saved, holds no prize and may vanish at any time. It shows a copy of what the engine just gave.

Consequences:

- The rest is handed out after `ExitSafeRoom`, so what does not fit into the inventory falls at the Crawler's feet on the Floor and not in the room left behind.
- Minecraft saves the players before it disconnects them when the server stops, so `CrawlAdapter` lets everyone leave the engine on `ServerStoppingEvent`, which comes first.
- One Unboxing per Crawler at a time. A click during it hurries it and never spends another box.
