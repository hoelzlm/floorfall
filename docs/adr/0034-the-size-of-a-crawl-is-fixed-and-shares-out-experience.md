# The size of a Crawl is fixed and shares out experience

The number of **Crawlers** present at the **Apocalypse** is saved (`engine/scale/CrawlSize`). A room holds 3 + (size - 1) / 3 monsters, at most 6, and at most 8 with those moved out of quiet rooms: more would be a wall. Since monsters are finite and ten who go alone have to divide them, rooms alone cannot keep the pace. So a kill is worth, to each who shares it, the **Crawlers** still in the Crawl / (those sharing x how much fuller the **Floor** is than for one alone). The last number is what `SpawnPlanner.abundance` counts from the layout and the quiet rooms; the adapter reports it (`Event.FloorStocked`), it is not saved. However ten arrange themselves, a **Floor** hands out ten times the experience it hands one. Each mate still gets the full experience of a kill; only what a kill is worth depends on the crowd. At size one every factor is 1.

The price: ten loners get six to twelve kills each on a **Floor** (a lone **Crawler** 70 to 100), and whoever clears a **Floor** by themselves in a large Crawl gains many Levels.

A **Boss** divides each blow by 1 + 0.3 (n - 1), n being the **Crawlers** who hurt it (their pets and hired monsters count for them) in the last 15 seconds. Health and the bar never change, so nobody joining or leaving makes it jump; leaving before the last blow leaves the others' blows no heavier for those 15 seconds, and standing in the **Lair** without striking does not slow anybody.

The **Ranking** (`engine/ranking`) is 1000 per **Floor**, 100 per Level, 150 per **Boss** and 100 per tenfold of peak Viewers. None of these can be traded between **Crawlers**. News of **rivals** reaches a hearer at most once in 30 seconds.

A save point writes the Crawl and then the players. Ten players written in one tick took 60 to 190 ms, so they are now written one a tick, the first with the Crawl (alone: as before). A crash inside those few ticks leaves some players one save older than the Crawl; a shutdown and the server's own save still write everybody at once. `PlayerList.save` is opened by an access transformer.
