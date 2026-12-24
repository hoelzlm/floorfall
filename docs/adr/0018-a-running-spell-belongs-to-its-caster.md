# A running Spell belongs to its caster and ends when they leave the level

The Spells of the nine Floors hold monsters, disguise them, turn them, pad Crawlers or wait on the ground. Each of these states must end with its time, with Elimination, a descent, a visit to a Safe Room, a win and a logout. A level without players stops ticking, so a state that only counts down would freeze there and go on when somebody returns.

- Every lasting Spell runs in one `SpellZone`, seen or unseen, that knows its caster. What it leaves in the world (a sign over a monster, a cardboard colleague, padding, a chicken's looks) hangs on that zone and goes with it through `ending` and `alongside`. `Magic` discards all zones, hounds, moths and stray thoughts of a Crawler the moment they leave a level or the game.
- What a Spell does to a body is a `Hold` in `Hexes`: which zone laid it, until when, how strong. A Hold counts only while its zone lives, so nobody has to take it off, and it is never saved. `HexRules` is the one place where the game's events ask for Holds.
- Holds act on what the game does anyway (targets, harm, ticks, effects) and never change a monster's goals or attributes. When the Hold ends the monster is what it was.
- No Boss is turned into a chicken, taken over, moved off its place, tied to a group, fooled by cardboard or made to forget a Crawler. Where a Spell slows, pauses, pushes or marks, a Boss feels the share from `spells.txt` or half.
- A hired monster is still a monster: it can be killed, it hurts no Crawler, pet or NPC, and what it kills counts for its employer, as a kill by any other Spell does. Unpaid helpers stay unpaid whoever kills them.
