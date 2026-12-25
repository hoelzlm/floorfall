# No Crawler harms another after the Apocalypse

From the Apocalypse on, nothing one Crawler does harms another: Party mates and rivals alike, winners and the eliminated included, and also in the season's end. Before the Apocalypse the overworld is an ordinary server and its own PvP rule holds. The switch is the Apocalypse, not the Crawl's running: a Crawler who is out or has won can still have fire burning, TNT primed or a pet standing somewhere, and somebody who joins late has no history at all. One question, `CrawlEngine.mayHarm`, answers it. What a Crawler does to themselves is unchanged.

## One gate

The answer is given where damage arrives: `EntityInvulnerabilityCheckEvent` makes the victim invulnerable to that one source. Vanilla then treats the blow as never landed, so there is no knockback, no damage cooldown, no on-hit effect of a weapon or enchantment, no wear and nothing for a Calling or a Spell to react to. The alternative, switching the server's PvP setting or putting everybody on one vanilla team, covers only direct blows and arrows, and takes a setting away from the operator.

Behind a source stands a culprit: the Crawler, the owner of a projectile or pet, the employer of a hired or turned monster, whoever lit the TNT, threw the lingering potion or called the lightning. A monster a Crawler merely angered, lured or knocked into another stays a monster, and its harm is its own: the Crawler has no say in what it does next, which a hire or a turn does give.

Block damage carries no culprit, so what a Crawler places is remembered in the chunk (attachment `placed_hazards`: block position to `by`, the Crawler's UUID, and `kindled`, true for fire) and survives a restart with it. Lava and water are traced upstream to a poured source; fire counts as a Crawler's within 4 blocks of one they lit, which covers spreading. Lingering clouds, primed TNT and falling blocks take their culprit as an entity tag when they appear, so it holds after the thrower leaves.

What does not arrive as damage has a small rule each: harmful potion effects are not applied (healing and helpful effects still are), explosions give no push, fishing lines do not catch, and a mace smash leaves bystanding Crawlers standing.

## Not covered

Lava, TNT or fire from a dispenser, a bed or respawn anchor somebody else sets off, the push of a spear that only shoves, and bodies bumping into each other.
