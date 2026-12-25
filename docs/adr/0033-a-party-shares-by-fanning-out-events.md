# A Party shares by fanning out events

The adapter says who stands within 48 blocks of a kill (`near` on `MobKilled`, `MonsterLooted`, `LootBoxGranted`, `Triggered` and `BossKilled`); the engine keeps of them the killer and the living mates who play on that Floor outside a Safe Room, and applies the event to each. Without mates near, everything is as it was for a Crawler alone, coins included.

With two or more, coins do not drop: the drop is multiplied by the number sharing (at most 3) and put into their inventories, so nobody races for them. The remainder goes one coin each to mates chosen by a random start.

Membership at the moment of the kill counts. Somebody invited just before a Boss dies gets the reward: they had to stand by an inviting member, take nothing from anybody but a part of the coins, and each Boss dies once, also across restarts. A rule by time in the Party would need more saved state and would punish a friend who is only late.

Maps are copied, not merged into one: each Crawler keeps their own, so leaving a Party keeps what was learnt. What one reveals is passed on at once to mates who are mapping that Floor; whoever joins, comes back or leaves a Safe Room catches up from every mate's map, offline ones included. Which maps a Crawler has caught up with is not saved, because catching up again adds nothing.

A Boss that nobody can be credited with goes to the Crawler behind the final harm (pet owner, employer of a hired monster), else to whoever last hurt it, else to the nearest, so that a stranger standing close does not take a Party's Boss.
