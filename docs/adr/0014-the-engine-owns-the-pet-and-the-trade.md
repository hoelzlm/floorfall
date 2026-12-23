# The engine owns the pet and the trade; the entities only show them

A **Crawler**'s **Pet** has to survive what an entity does not: its **Crawler** walks into a **Safe Room** dimension that did not exist a second ago, a **Floor** is thrown away behind them, they leave the game and come back. So the engine holds the pet (that it hatched, its form for the **Crawler**'s **Level**, until when it rests), and the entity in the world is only a projection of it. We chose this over an ordinary tamed animal that is saved with its chunk and teleported along, because that one is lost with a deleted **Safe Room** or **Floor**, stays behind in an unloaded chunk, or exists twice after a crash.

- The entity is never saved. Its UUID is derived from its **Crawler**'s, so the adapter needs no list of pets: it looks that id up in every level, discards what is in the wrong place and puts a new one beside the **Crawler**, once a second and at once after a change of dimension. Its share of health is carried over.
- A deadly blow is cancelled and reported; the engine lets the pet rest and wakes it again. Nothing else can remove it except the end of its **Crawler**'s part in the **Crawl**.
- It has an owner, and so it is never a monster for weapons, enchantments, experience or **Crawl Coins** (`Monsters.isMonster`).

Guide and traders are entities that belong to the place they stand in: they are placed with the **Safe Room** or the village cell, saved with it and deleted with it. They hold no state. What a **Crawler** has heard from the guide and what they bought on this **Floor** is in the engine, for each **Crawler** separately, so two **Crawlers** never take each other's stock.

The trade screen is our own and not the vanilla merchant screen. That one lets client and server settle a purchase between slots, with its own stock and price rules. Here the screen only sends which offer was chosen; the engine compares it with stock, price and the coins the adapter counted, and answers with what to take and what to hand over.

The cost is that coins are ordinary items the engine cannot see: the adapter counts them for every purchase, and a **Crawler** may give them to another.
