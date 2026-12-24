# An Improvement changes the measures of a Passive

A **Calling** grows on Floor 6: the **Crawler** keeps one of two **Improvements**. With 30 Callings that makes 60 of them, and each has to be another way to play, not a bigger number.

An Improvement is therefore not code of its own. It is the **Passive** of the Calling with other measures (`callings.txt`, ADR 0004), and the engine hands out the changed Passive from then on. Nobody who acts on a Passive has to know that Improvements exist. Where a direction needs behaviour the plain Passive does not have (a string that can be yanked, ice that spreads), the Passive has an optional measure that is zero until an Improvement sets it. The price is that a Passive's record names what only its Improvements use. In return a direction is balanced, tested and read in one line.

- Each pair is a trade: what one gains in one place it gives up in another, so that neither is the better one for everybody. Loading refuses an Improvement that changes nothing, but it cannot judge that.
- The choice follows the rules of the first one: a **Truce** (ADR 0015), a minute, then the **Host** picks. Whoever joins on Floor 6 or below chooses the Calling first and the Improvement right after it. A choice ends with the elimination, a win and a fresh **Crawl**, and is saved with the rest (ADR 0021).
- An Improvement always takes effect at once and for good. There is no way back, because a choice that can be undone before each fight is a setting.

## Rules for every Passive

They act without a key and in every fight, so small mistakes repeat a thousand times. `Crew` and `Holds` keep the rules in one place:

- Only monsters are hurt, held or moved, found through `Targets`. **Crawlers**, pets and NPCs are never touched. **Bosses** are held for a quarter of the time and are not dragged, hired or fooled.
- A held monster is free for four seconds afterwards, whoever holds it, so that several Passives together cannot freeze a room for ever.
- **Offshoots**, **Helpers** and other unpaid monsters feed nothing.
- Nothing gives endless health or **Mana**: healing is a share of harm done or received, and what a kill gives is bounded by a cooldown or a number.
- What a Passive remembers during a fight (bottles, strings, a list of enemies) is the adapter's and transient, like the charges of **Trinkets**. It is forgotten when the Crawler leaves or loses the Calling. The one thing that would be an advantage to lose is the debt of a blood donor, so it stands in the player's data.

## Blood instead of Mana

A **Spell** paid with health is decided by the engine, since it knows the missing **Mana**, but only Minecraft knows the health. So the cast says how much the Crawler can spare, and the price is taken when the Spell has worked, as with Mana. Healing Spells refuse to be paid that way: they would turn health into more health.

## Offers

Only a deed done at least its typical count earns an offer, and the count over the typical count ranks it. `CallingOffersTest` plays some thousand made-up records and fails when a Calling is offered nearly always or nearly never. A new Calling needs a deed that players do for other reasons too; its count is what that test is for.
