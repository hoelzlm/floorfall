# Exactly one Trinket, in a slot of its own

A Trinket works without being held, so the question was where it is worn and how many. The off hand was the cheap answer, but it would have made every Trinket compete with a shield and a second weapon, and offered two hands to be filled. A row of slots would have let Trinkets add up, and twelve that add up in every combination cannot be balanced nor tested.

- A Crawler has one Trinket slot besides the vanilla ones. Using a Trinket puts it on and hands back the one worn before: it is moved, never copied. A Trinket in a hand or in the bag does nothing.
- The slot is an attachment of the player (`TrinketSlot`), saved with them and sent only to them. It is not engine state: it holds an item, like the inventory, and has to survive exactly what the inventory survives.
- It follows the inventory at death. Without `keepInventory` the Trinket falls to the ground with the rest and the slot is empty; with it, it stays on. A permanently Eliminated Crawler keeps it, as they keep everything, but the Trinket of a spectator does nothing.
- A Trinket that has just been put on has to settle for five seconds, and its own cooldown goes on while it is off. Otherwise swapping during a fight would be the same as wearing all twelve. Both are the item's ordinary cooldown, so two of the same kind share it, the slot shows it the way the hotbar does, and `LastingCooldowns` brings it back after a rejoin.
- A Trinket that takes harm away takes a share below 100 percent (`arms.txt` refuses anything else), one that grows has a limit, and one that gives something back has a cooldown. A new Trinket has to be one of these three or change something that is no number at all.
- What a Trinket does keeps to the rules of the other weapons: only monsters, only in the open, and no control over Bosses.

The slot is shown left of the hotbar, above the off hand if that holds something, and beside the Character Sheet, where a click takes the Trinket off.
