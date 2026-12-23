# Explosives do their own damage and Rescues live in the engine

**Explosives** do not use the vanilla explosion. `Explosive.damageTo` in the engine decides from who is hit (monster, thrower, another **Crawler**, bystander), the distance and how much of the victim is exposed; the adapter only finds the victims and shows the blast.

- A vanilla explosion would break blocks of a **Floor**, and switching that off leaves its damage formula, which cannot be told that other Crawlers are spared and the thrower takes a share.
- Deaths by a blast carry the damage type `crawlmode:blast`, which **Achievements** read as an explosion. The thrower is the source of the damage, so kills count for the thrower.
- The cooldown of a **Rescue** is kept by the engine per Crawler and not as an item cooldown, because an item cooldown is forgotten when the Crawler leaves and joins again.
- The potions share one vanilla item cooldown group. Leaving and joining clears it; for 45 seconds that is not worth own state.
