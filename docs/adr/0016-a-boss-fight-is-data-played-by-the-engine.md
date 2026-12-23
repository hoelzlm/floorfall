# A Boss fight is data played by the engine

What a **Boss** does is written in its data file: **Phases**, their attacks, **Helpers** and one **Signature Attack**. `BossFight` in the engine decides from it, every tick, what the **Boss** does next: enter, act, change **Phase**, **Stagger** or start over. It also decides how much of a hit counts. `BossDriver` in `dev.crawlmode.creature` carries it out. We chose this over a goal class per **Boss**, because the rules players rely on must hold for all nine and can then be tested without the game.

- A hit never takes a **Boss** below the health at which its next **Phase** starts, and during the entrance and a change it takes none. Strong **Arms** make a fight shorter, but nobody misses half of it.
- A **Boss** and its **Lair** belong together: it cannot leave, and it cannot be hurt from outside. So it may be larger than a door, cannot get stuck in one, and cannot be shot from a corridor where it has no answer. The price is that nobody can lure it away.
- After five seconds without a **Crawler** in the **Lair** the **Boss** heals fully and its fight starts again. The time is short so that stepping out to heal is no tactic, and long enough to survive being thrown through a doorway.
- Every **Signature Attack** marks the ground or poses for at least a second, checked when the data is loaded, and no two **Bosses** share a kind. Red marks are where harm lands, green ones where it does not.
- Each kind of **Signature Attack** is a class of its own (`Signature` and its subclasses). A new **Boss** with a new trick needs a kind, a class, a pose and its data lines; one that reuses ordinary attacks needs data only.
- A **Boss** kill is only a **Boss** kill. It used to count as an **Elite** kill as well, which paid Achievements and experience twice; the `boss.*` awards in `progression.txt` were raised by the difference.
- If no **Crawler** struck the last blow, the nearest one within 16 blocks gets the reward. With nobody near there is no **Loot Box**, but the gates open and the **Stairwell** is revealed, because a **Floor** must never stay locked.

**Faction** monsters follow the same idea outside a **Lair**: they have a home, give up a chase at the edge of a village cell and walk back. The rule is applied to their movement, not only to their choice of target, so a leap or a push does not carry them in either.
