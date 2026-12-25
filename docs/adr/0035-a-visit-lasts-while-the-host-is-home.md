# A Visit lasts as long as the host is home

A Party wants to rest, trade and open Loot Boxes together, while every Safe Room stays its owner's (ADR 0005). Whoever opens a Safe Room Door while a mate is at home behind it, having come in through that same Door, is asked whose room to enter. The leader's room is not special, and a Crawler alone is never asked.

One rule ends a Visit: it lasts while the host is online, in their own room by the Door the visitor came through, and in one Party with them. Walking out, disconnecting, falling, winning, another Floor, leaving or removal from the Party, a new Crawl and a restart are all this one rule, so `Visits` checks the condition instead of reacting to each cause. The visitor is put in front of their Door. The check runs on the Crawl tick, not on the disconnect itself: a stopping server has no more ticks, so the saved Crawl still knows who visited whom and each comes back by what is true then. Before a room is deleted, the check runs at once. A visitor who rejoins is checked before they are placed, so the first back after a restart finds nobody home and stands at the Door.

We rejected taking everybody into the first room without asking, which shuts people out of their own chests, and letting visitors stay in a room after its owner left, which needs rules for offline and deleted rooms.

To the rest of the game a visitor is a Crawler in a Safe Room: no harm, no shared reward (ADR 0031, ADR 0033), Loot Boxes open, the buffet and the traders serve their own stock and limits. What is the room's stays the owner's: a visitor's clicks reach only the food pot, the traders and the door, and they cannot break, attack or pour. Items dropped and picked up are gifts. A mate can wall a visitor in; leaving the Party gets them out.
