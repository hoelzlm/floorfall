# Parties are a module of plain values

Parties live in `engine/party` and are saved as their own Snapshot. Orders reach them as `Event.PartyOrdered` with a `PartyOrder`; refusals and news are Host lines, so a command can only ever speak to its sender and, through an invitation or Party chat, to few others. An inviter, and a Party, can ask the same Crawler once in two minutes, whether or not the answer was no and however often the Party is founded anew. A countdown to the Apocalypse that was stopped is not announced again for fifteen seconds.

The rest of the engine and the adapters ask the engine: `partyOf`, `areMates`, `parties` (in order of founding, which is stable across restarts and is the order for anything handed out per Party, such as arrivals), `matesOnFloor` (the mates online and alive on the Crawler's Floor, the Crawler included; an adapter narrows them by distance), and `partyView`. Whenever that view changes, whether through members, leader, readiness, presence, falls, Floors or invitations, `Effect.ShowParty` carries it to the member's client.

The engine learns a Crawler's name from `Event.CrawlerNamed`, so Parties can list and address members who are offline. A Guest is named by `Event.CrawlerIsGuest`: only the adapter knows who owns a world.

The Party screen needs more than a member view (every Party and who has none), so it asks for `partyBoard` while it is open instead of having it sent to everyone. What a client sends is spaced out by a `Throttle`; rights and names are checked by the same `Parties` rules the commands use.
