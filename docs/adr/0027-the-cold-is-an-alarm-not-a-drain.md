# The cold is an alarm, not a drain

Floor 7 is a frozen warehouse. Cold that wears a **Crawler** down all the time would punish reading the room, trading and waiting for others, and would have only one answer: hurry. So the cold comes as an event, the **Blast Freeze**, with an announcement, a place to go and something to win.

## One room at a time, computed from the time

`BlastFreeze` derives from the cell and the game time when a room freezes next, every 65 to 85 seconds. As with the **Night Train** (ADR 0023) nothing is stored, so there is nothing to save (ADR 0021), all players see the same one, and rooms rarely freeze together. A room nobody is near costs one remainder a tick.

A room takes part if its template names a **Heater**. **Lairs** never do: a **Boss** fight has its own marks to read, and two sets of them at once would be noise. The start area, traders' places and Stairwells have no **Heater** and so no cold.

## It is fair, and it is a choice

- Five seconds of notice: an alarm, a countdown over the hotbar, and a ring round every **Heater** in the colour of a refuge. Snow falls only overhead, so it never hides a mark on the floor.
- Every room has at least two **Heaters**, and a test walks every room to see that one can be reached in time.
- It takes a fifth of full health and slows for three seconds, but it never kills.
- It freezes monsters too, for five seconds, and frozen ones take half as much harm again. Staying out to lure them away from the warmth can be worth it. The first hit breaks the **Ice Block** and leaves two and a half seconds, so ice is an opening and not a way to kill for free.
- **Bosses** do not freeze.

## A frozen monster is a monster that is not ticked

Slowness or a switched-off mind would still let abilities, marks and goals run on. `IceRules` cancels the tick of a monster in an **Ice Block** instead, which works for every creature of every **Floor** without knowing it. The block itself is not saved: after a restart the monster stands there thawed.
