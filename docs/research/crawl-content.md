# Dungeon Crawler Carl: wiki content for mod design

Facts are paraphrased from fan wikis and summaries. **Book names below are reference only and must not ship.** The name after "Minecraft idea:" is an original proposal; its numbers are my suggestions, not book facts. No book jokes or achievement titles are quoted; do not lift them from the source pages either.

Tags: **[UNSURE]** = unconfirmed, one weak source, or sources disagree. **[LATE]** = from floor 4 or deeper.
Source short names: **W** = https://dungeon-crawler-carl.wiki , **C** = https://crawlerscookbook.com , **S** = https://chapter-summaries.com .

Reliability: W's Book 1 pages are detailed and mostly consistent. W's Book 2+ pages have errors (see "Source conflicts" at the end). S was read through an extracting tool, not verbatim, and fills most floor 3 gaps.

Already in the mod (checked read-only, so ideas extend rather than duplicate): factions Marble Goblins, Sour Llama Gang, Rust Wasps, Mash Grubs, Dune Dingo Riders, Brass Constructs, Ghost Bandits, Cult of the Ashen Lamp, Ruin Beasts; ranks Grunt/Elite/Shaman/Boss; faction abilities heal_allies, rally, fireball; loot tiers Copper/Silver/Gold/Radiant; corner Floor Map with red/white/blue dots. The glossary calls the voice "the Host" and rejects some obvious words (e.g. "Minimap" for the whole map, "quest" for an Achievement, "Minion" for a Grunt), so check `GLOSSARY.md` before naming.

---

## 1. Mobs

Sources: W/book-1/bestiary/ (and its boss pages), W/book-8/bestiary/ (floors 4-11), S/books/dungeon-crawler-carl/chapters/, S/books/carls-doomsday-scenario/chapters/ , C/recaps/book-2/

### 1a. Floor 1 mobs

1. **Goblin** - L2. Small, green, clever, clubs; fights in groups.
   Minecraft idea: *Hall Goblin* (exists): add a "call the pack" cry when hit alone.
2. **Goblin Engineer** - L3. Kitchen-pot helmet; drives and repairs war machines; has a preferred target type.
   Minecraft idea: *Pothead Tinker*: weak in melee, repairs a nearby machine 2 HP/s; kill first.
3. **Goblin war machine ("dozer")** - no level. Steam-powered bladed vehicle filling a corridor; can explode.
   Minecraft idea: *Corridor Mangler*: slow corridor-wide ravager-type; immune from the front, boiler on the back takes triple damage and explodes on death.
4. **Goblin bomb bard** - rides steam motorbikes, throws dynamite. Known only from the bike's item description **[UNSURE]**.
   Minecraft idea: *Fuse Rider*: fast pass, drops a lit bomb behind it; drops a rideable bike part.
5. **Hobgoblin** - larger goblin; its pus is a C4-like explosive.
   Minecraft idea: *Blastback Hob*: drops *Volatile Resin*; explodes if it dies burning.
6. **Rat** - L2, large, in groups.
   Minecraft idea: *Cellar Gnawer*: packs of 5; steals a dropped item and flees.
7. **Scatterer** - L2 cockroach the size of a loaf; nests.
   Minecraft idea: *Skitterling*: silverfish-size swarm that scatters from light and returns in the dark.
8. **Scatterer Brood Guardian** - L4, larger and tougher.
   Minecraft idea: *Nest Warden*: armoured from above; while alive the nest keeps spawning.
9. **Bad Llama** - L3, horse-size. Spits molten material; the throat is weak; trades if approached peacefully.
   Minecraft idea: Sour Llama Gang (exists): make it neutral until attacked, with a small barter table.
10. **Troglodyte Basher** - L4 lizard-like melee; thick scales, needs several hits.
    Minecraft idea: *Scalehide Bruiser*: 50% resistance until its scale cracks after 3 hits.
11. **Troglodyte Virtuoso** - L4 ranged support with a poison tongue.
    Minecraft idea: *Lashtongue*: 8-block tongue applies Poison and pulls the target 2 blocks.
12. **Thorn Cadaver** - spiky undead; drops crafting spikes.
    Minecraft idea: *Bramble Husk*: thorns 2; drops *Bone Spines* for armour upgrades.
13. **Rot Sticker** - sticks to a target, then explodes.
    Minecraft idea: *Clingbomb*: small jumper that attaches and detonates in 4 s unless knocked off (roll, water, ally hit).
14. **Green slime** - corrosive; dissolves gloves and clothing.
    Minecraft idea: *Etching Ooze*: damages armour durability instead of health.
15. **"Scat" thugs** - floor 1 group that ambushed a fast-moving party. Look and level not found **[UNSURE]**.
    Minecraft idea: *Sewer Toughs*: hide until the party is within 6 blocks.

### 1b. Floor 2 mobs

16. **Mind Horror** - L4 floating brain/jellyfish. Slow and frail; psychic pain on humans, animals unaffected.
    Minecraft idea: *Drifting Migraine*: aura of Nausea and screen shake in 10 blocks; 6 HP; pets immune.
17. **Brindle Grub** - L2-3 legless janitor. Passive until hit; spawns 1-15 per corpse when cleaners are short; grows by eating corpses.
    Minecraft idea: Mash Grubs (exists): corpses left behind attract grubs and grow them, so a kill zone gets more dangerous over time.
18. **Grub pupa** - sac that releases hornets when damaged.
    Minecraft idea: *Humming Cocoon*: hitting it spawns 2 wasps; burning it kills it safely.
19. **Brindled Vespa** - L8 human-size hornet; fast, acid spit; a wing hit grounds it.
    Minecraft idea: Rust Wasps (exists): projectile hit grounds it for 5 s, taking double melee.
20. **Danger Dingo** - L5, mastiff-size, face markings. Ridden and enslaved by kobolds; feeding turns it neutral; turns on masters when freed.
    Minecraft idea: Dune Dingo Riders (exists): meat turns a caged or riderless dingo from red to white dot; freed ones attack riders.
21. **Kobold** - L5 small canine humanoid; rider and arena handler.
    Minecraft idea: *Kennel Master*: whip buffs dingoes; its death frees them.
22. **Clurichaun / Laminak** - small fairy types (clurichaun seen at L3) recruited into a moonshine sales scheme.
    Minecraft idea: *Tonic Hawker*: throws random-effect bottles (Speed on itself, Slowness or Blindness on you).

### 1c. Floor 3 mobs (ruined city, day/night)

23. **Former circus lemur** - throws knives from ruins; masked, stealthy lookouts on roofs.
    Minecraft idea: *Rooftop Juggler*: ranged, relocates after 3 throws, sentry raises an alarm.
24. **Clowns** - L9 (ticket taker) and L10 (attacker).
    Minecraft idea: *Tent Usher*: harmless if you hold a *Faded Ticket*, otherwise calls the troupe.
25. **Mold Lion** - L15, groups of six; mould revives them by next day.
    Minecraft idea: *Sporemane*: respawns at dawn unless its corpse is burned.
26. **Street Urchin** - L8 janitor type; attacks if its rubbish is disturbed.
    Minecraft idea: *Scrap Waif*: guards loot piles; neutral until you open one.
27. **Krasue** - L16 flying head trailing organs; head and body must both be destroyed for XP.
    Minecraft idea: *Severed Lantern*: at night the head detaches; no reward unless both parts die.
28. **Shambling Berserker** - L12 stitched corpse; weak by day, about 4x stronger in the dark; berserk state.
    Minecraft idea: *Patchwork Brute*: strength scales with light level; light sources are the counter.
29. **City Elf** - L16 leader; group fighters with anti-magic; cult militia.
    Minecraft idea: *Hushblade*: hit blocks spell casting for 4 s.
30. **Red Cornet** - L21 sound-based; attack causes nausea and imbalance. W only.
    Minecraft idea: *Brass Wailer*: cone of sound, drift and Nausea; blocks between you muffle it.
31. **Town guard (Swordsman)** - L75 statue-like; invulnerable while recharging from a soul crystal at night; punishes trouble.
    Minecraft idea: *Civic Sentinel*: law enforcement in the settlement; attacks thieves only.
32. **Brain Boilers, Shadow Leaks** - named only; behaviour not found **[UNSURE]**.
    Minecraft idea: *Kettlehead* (boils over: steam burst at low HP) and *Seepshade* (walks through thin walls).

### 1d. Later but iconic mobs [LATE]

33. **Ghoul chain** (F4) - withdrawing mobs mutate by stage; L17-20, last stage hippo-size; death releases fast-growing parasites.
    Minecraft idea: *Craving Husk*: kill quickly or it advances a stage every 60 s.
34. **Jabbering mouth** (F4) - L35, car-size mouth on millipede legs; feeds its boss.
    Minecraft idea: *Gobblemaw*: eats dropped items and heals its boss by that amount.
35. **Flesher** (F4) - living skin that smothers a victim and animates its skeleton.
    Minecraft idea: *Hidecloak*: wraps a player's head until an ally hits it.
36. **Shadow Mimic** (deep) - impersonates people and objects.
    Minecraft idea: *False Friend*: shows as a white dot until it attacks. Mimic chests are the easier version.

### 1e. Bosses

Tier order (S): Neighborhood < Borough < City < Province < Country < Floor. Bosses drop shared loot, tiered boxes, a star by the name and an area map. Borough arenas may lock the gate and cut party chat.
Minecraft idea (tiers): *Block Boss / Ward Boss / District Boss*, each revealing a larger Floor Map area. This fits the existing "Boss defeat reveals an area" rule.

1. **The Hoarder** - F1 neighborhood, L7. About 15 ft tall garbage-covered transformed woman in a rubbish-filled room. Vomits L2 Scatterers without pause; blocking the mouth stops spawns and hurts her. Beaten by spells and explosives, then fists.
   Phases: none formal; spawn flood is the pressure.
   Minecraft idea: *The Packrat Matron*: spawns Skitterlings from her mouth; throwing any block item during the 2 s "gag" telegraph staggers her and stops spawns 10 s. Phase 2 at 40%: rubbish avalanches.
2. **The Juicer** - F1 neighborhood, L9. Bodybuilder/lizard hybrid in a full gym. Hurls plates and barbells that hit like comets; 2 melee/ranged support types. Blindness makes him throw at random; gym gear is usable against him.
   Minecraft idea: *Ironjaw the Unspotted*: throws weights that stay as pick-up-able heavy projectiles; smoke makes him miss; adds must die first or they feed him Strength.
3. **Ball of Swine** - F1 borough, L15. At least 30 drunk pig-orc aristocrats fused into a rolling sphere. Spiral/concentric arena with rising and sinking walls. Rams and spikes break it; then disoriented, unarmed L4-5 nobles.
   Phase 1: dodge the ball. Phase 2: mop up nobles.
   Minecraft idea: *The Banquet Boulder*: follows grooved lanes, walls move every 15 s; placed barricades or spikes crack it in 3 hits; bursts into 12 *Dazed Gentry*. Best candidate for a floor 1 showpiece.
4. **Krakaren (clone)** - F2, L9, tier disputed (borough on its page, neighborhood elsewhere) **[UNSURE]**. About 20 ft octopus-like, fixed to ceiling ducts, still and grub cages in the lair. The still is explosive; the kill was done by blowing up the room from behind a wall.
   Minecraft idea: *Auntie Undertow*: immobile, tentacle slams by zone, minion bottle-throwers; 3 stills around the room can be lit for 25% health each, but the blast hits you too.
5. **Ralph** - F2 neighborhood, L11. Fist-size gerbil with a head-size bite, extremely fast, in a kobold pit arena. Freed dingoes turned on the handlers and swallowed him; he came back out before being finished.
   Minecraft idea: *Pipsqueak the Undefeated*: tiny hitbox, high dash damage; opening dingo cages (after feeding them) wins allies. Phase 2 bursts out of whatever ate him.
6. **Rage Elemental** - F2 wandering, L93. Six-legged, badger head, train-like speed; near-instant healing; one-hit kills; reverses gravity in a corridor; leaves after 666 souls. Summoned as punishment (bathroom rule per S). Only escaped, bounced off a static shield.
   Minecraft idea: *The Reckoning*: unkillable hunter spawned by rule-breaking or by lingering near the timer end; flees for 90 s when any Safe Room Door opens; casts Levitation in corridors.
7. **Heather the bear** - F3 neighborhood, L19. Old circus bear on roller skates; parasite worms in the claws. Freed from the parasites by a healing effect.
   Minecraft idea: *Old Marigold*: skating charge along straight streets; a healing potion thrown at her ends the fight peacefully with better loot.
8. **Grimaldi / Pestiferous Vine** - F3 city, L85. Ringmaster turned plant with roots through the big top; puppets the troupe through symbionts. Poisoned blood breaks the link.
   Minecraft idea: *The Root Ringmaster*: arena-wide roots, controlled troupe; poison 3 feeding bulbs to free the puppets, then the core opens.
9. **Dispenser / Divider** - F3 neighborhood bosses. One ambushes from hiding; the other's bloated corpse can be detonated. Details thin **[UNSURE]**.
   Minecraft idea: *The Alcove* (wall-ambusher, killed by a decoy with a bomb) and *Splitbelly* (corpse blast kills nearby adds).
10. **Miss Quill / Remex** - F3 villain pair. Elderly town clerk behind a mass-kill ritual, powered by her husband bound to a soul crystal; crystal overload starts a 7-minute city-wide blast countdown.
    Minecraft idea: *The Night Registrar*: story boss; on defeat a 7-minute *Fractured Core* must be contained or carried away.
11. **Gore-Gore** (F4, L40 neighborhood) [LATE] - double-bodied train engineer; killed by dropping him in a pit and tripling the attacker.
    Minecraft idea: *Stoker Twice*: immune to knockback, but trapdoors in the engine room drop him into the ash pit for a damage window.
12. **Mimic Rex** (F4 city, L90) [LATE] - whole train station as a mimic with a stairwell inside; severed parts return; must lose over 50% mass at once.
    Minecraft idea: *The False Landing*: a fake Stairwell; its parts regrow unless several are destroyed within 10 s.
13. **Denise** (F5 borough, L53) [LATE] - mad goose in a bonnet in a falling house, 3-minute limit. Suppresses all magic and gear buffs; only objects in the room hurt her.
    Minecraft idea: *Mother Gander*: enchantments and spells off; only furnace, anvil, cauldron and piston traps in the kitchen damage her.
14. **Mrs. Ghazi** (F5 borough, L52) [LATE] - sand ooze hunting by vibration and sound; glowing core under a chair must be burned very hot; no explosives (glass walls).
    Minecraft idea: *The Dune Widow*: sculk-style hearing; sneak to the core and light it.
15. **Lusca** (F5 city, L82) [LATE] - octopus-shark mother; details thin.
    Minecraft idea: *Brinemaw*: flooding arena, air pockets, eggs hatch adds.
16. **Claude Sludgington** (F6 borough, L65) [LATE] - throne-squatting amphibian, eye lightning, tongue-swallow, 10x constitution while rooted; launched into the air exposes the belly.
    Minecraft idea: *Lord Mudsettle*: 90% resistance while touching the floor; slime pad, wind charge or shield bounce makes him vulnerable.

---

## 2. Spells

Sources: W/book-1/spells/* , W/book-8/spells/* , W/book-2/spells/*, S/books/dungeon-crawler-carl/chapters/, S/books/the-dungeon-anarchists-cookbook/chapters/ , W/book-4/equipment/drakeas-enchanted-kerchief

General: spells come from tomes (boss/loot boxes), scrolls (one use) or worn items (no mana, lost when unequipped, cooldown is not reset by re-equipping). A later "book of the floor" subscription delivers one tome per floor by mail. Spells level with use; normal cap 15, one race can reach 20. Intelligence scales duration/radius.
Minecraft idea (system): *Primer* = permanent, *Scroll* = one use, *gear spell* = bound to the item. XP per cast, level 1-15.

| Book spell | Effect | Mana / cooldown | Learned from | Levelling |
|---|---|---|---|---|
| Magic Missile | Bolt from the eyes; signature attack | cost not found **[UNSURE]** | starts F1 | variable mana from L5; at L10 becomes a beach-ball fireball |
| Torch | Following light | not found | boss tome F1 | brighter |
| Wisp Armor | -75% magic damage, mind-control immunity, no physical protection | 5 mana / 5 min | F1 | 5 min + 1 min per level |
| Confusing Fog | Opaque cloud, 10 m radius | scroll | crowd-control box | about 15-20 s at Int 3, 120 s at Int 24 |
| Protective Shell | Static dome vs physical bodies; not magic, not ghosts | none / 30 h | item | 5 s + 1 s per level; 3 m + 0.5 m per Int |
| Puddle Jumper | Teleport self + 3 within sight | 20 mana, 10 s cast / 5 h | F2 | longer range |
| Heal Critter | Heals pets only | not found | boss box, scroll | n/a |
| Minion Army | Turns hostile mobs to your side | 50 mana, 5 min cast / 5 h | beguiler box | ~2% on intelligent foes at L1 |
| Second Chance | Raises a dead, lower-level monster for 1 min | 10 mana | F2 | longer duration |
| Clockwork Triplicate | Two mechanical copies of a target/pet | not found | F3 | n/a |
| Fear | Panic; combos with a nuke | not found | F3 | n/a |
| Hole | Temporary opening in walls/floors; closing crushes what is inside | not found | [LATE] | depth vs width trade |
| Wall of Fire | 10 m x 2 m, 15 s; spreads | not found | F5 [LATE] | n/a |
| Astral Paw | Remote ghost paw to hit or grab at 10 m | not found | F5 [LATE] | claws L5, bigger L10 |
| Laundry Day | Removes enemy armour | not found | F6 [LATE] | chest L5, all L10, group L15 |
| Tripper | Sets off (does not disarm) all traps in radius | item / 5 h | F5 [LATE] | 10 m + 10 m per Int |
| Meat Hooks | Scroll that lures all carnivorous pets | scroll | F3 | 30 s + 10 s per Int |
| Ping | Pulse revealing hidden entities on map | not found | [LATE] | n/a |
| Entourage | Illusory copies while singing | not found | [LATE] | more copies |
| Twinkle Toes | Mount speed buff | not found | [LATE] | n/a |

Minecraft ideas, with original names:
1. Missile - Minecraft idea: *Spite Bolt*: 4 mana, 1 s cooldown, hold to spend up to 3x; at level 10 small explosion.
2. Torch - Minecraft idea: *Lantern Moth*: following dynamic light; level 5 outlines mobs.
3. Wisp Armor - Minecraft idea: *Gauzelight*: 5 mana, -75% magic damage, immune to Host-style mind effects.
4. Fog - Minecraft idea: *Pea Souper*: mobs inside lose targets.
5. Shell - Minecraft idea: *Stubborn Bubble*: fixed dome that pushes mobs out; cooldown 10 min game-adjusted.
6. Teleport - Minecraft idea: *Skipstone*: 3 s cast, 32 blocks line of sight, brings party within 3 blocks.
7. Pet heal - Minecraft idea: *Mend Beast*.
8. Charm - Minecraft idea: *Turncoat Chorus*: long cast, converts Grunts, never a Boss.
9. Raise - Minecraft idea: *Encore*: the last mob you killed fights for 60 s, then crumbles.
10. Triplicate - Minecraft idea: *Tin Twins*: two clockwork copies of your pet for 20 s; can carry a bomb.
11. Hole - Minecraft idea: *Borrowed Door*: passage through thin walls for 5 s; must respect generated-structure protection and Stairwell rules.
12. Fire wall - Minecraft idea: *Curtain Call*: escape line that also blocks your party.
13. Armour strip - Minecraft idea: *Spin Cycle*: knocks one armour piece off humanoid mobs, bubble particles.
14. Trap trigger - Minecraft idea: *Loose Boots*: triggers all traps within 16 blocks, friendly ones too.
15. Remote paw - Minecraft idea: *Long Arm*: pull items/levers at 10 blocks, light punch.
16. Fear - Minecraft idea: *Boo*: mobs flee 5 s; fleeing mobs take +25%.
17. Ping - Minecraft idea: *Sounding*: reveals Sightings through fog for 5 s, but not Stairwells (keep Stairwell Aids relevant).
18. Lure - Minecraft idea: *Dinner Bell*: beasts gather on you, useful for kiting or stealing mounts.
19. Illusions - Minecraft idea: *Stage Double*: a see-through copy of you draws attention for 10 s.
20. Mount speed - Minecraft idea: *Hotfoot*: Speed for your ridden pet, 15 s.

---

## 3. Weapons, explosives and gear

Sources: W/book-1/equipment/* , W/book-8/equipment/* , W/book-1/consumables/ , W/book-1/skills/ , S (as above)

### Weapons
1. **War gauntlet** - bracer that becomes a spiked fist when the hand closes; +3 Str in fist mode, +1 Dex, punch skills, 2% stun; small chance to call a god when hitting its worshippers.
   Minecraft idea: *Knucklegate*: empty-hand attacks do sword damage, 2% stun; "Zealot" mobs hit with it may turn Elite.
2. **Bloodlust shuriken** - 100 weak stars; each hit on a monster type raises damage against that type by 8%, stacking.
   Minecraft idea: *Grudge Stars*: throwable stack; +8% per hit per mob type, capped at +160%, resets each Floor.
3. **Slingshot** - low damage, knocks flyers down.
   Minecraft idea: *Yard Sling*: any pebble; grounds flying mobs.
4. **Xistera** - mechanical curved scoop on the forearm that launches items, including bombs (floor 3).
   Minecraft idea: *Flingscoop*: throws bombs 3x farther, trick bounce off walls.
5. **Repeating crossbow** [LATE] - endless basic ammo; +25% damage and speed per qualifying party member; hurts monsters that spawn more monsters.
   Minecraft idea: *Company Crossbow*: +10% per nearby party member, no ammo for basic bolts, "Barren" stops spawners.
6. **Phased bolt** [LATE] - ignores armour, bleeding and amnesia.
   Minecraft idea: *Ghostpoint Bolt*: pierces shields and armour, rare ammo.
7. **Green saber** [LATE] - one of an implied pair; effects unknown **[UNSURE]**.
   Minecraft idea: *Left Regret / Right Regret*: set bonus when dual-wielded.
8. **Gym barbell / environment weapons** - improvised.
   Minecraft idea: *Loaded Barbell*: slow two-hander with huge knockback, dropped by Ironjaw.

### Explosives
9. **Goblin dynamite** - fuse, thrown; unstable, "sweats" in storage.
   Minecraft idea: *Sweaty Stick*: small chance to go off when you take fire damage carrying it.
10. **Hobgoblin pus** - blob charge with a trigger; tiny amounts are huge.
    Minecraft idea: *Volatile Resin*: sticky, remote-detonated.
11. **Smoke bomb** - 10 m, 3 min.
    Minecraft idea: *Chimney Bomb*: mobs lose sight.
12. **Boom jug** - moonshine, goblin oil and a torch: wide fire burst. Inventor earns 1 gold per kill others make with it.
    Minecraft idea: *Firewater Jug*: lingering fire; the first crafter gets royalties when others use the recipe.
13. **Hob-lobber** - fused or impact grenade (floor 3).
    Minecraft idea: *Lobshot*: craft-time choice of fuse or impact.
14. **Proximity trigger traps** - configurable triggers from the sapper's table.
    Minecraft idea: *Doorstep Surprise*: set to mobs only, or anyone.
15. **Bomb ramp trailer** - bombs roll off the back of a vehicle.
    Minecraft idea: *Gutter Layer*: minecart/bike attachment dropping a bomb per second.
16. **Soul-crystal bomb** - city-levelling, kept in an unbreakable glass case (floor 3).
    Minecraft idea: *The Regret in a Jar*: one per Crawl, needs containment, clears a whole district.
17. **Burn gel** (moonshine + alchemy paste) and thermobaric "thermos" bomb, 100 m [LATE].
    Minecraft idea: *Cinder Paste* (paint-on fire) and *Second Sun* (endgame bomb).

### Gear and what the enchantment does
18. **Cloak** - +4 Con, poison and ice resistance, anti-piercing on all armour.
    Minecraft idea: *Duskhide Mantle*: +4 hearts, Freeze/Poison immunity, -25% arrow damage.
19. **Regeneration shirt** - near full heal in 2 minutes; negates stun, knockback, disarm, winded.
    Minecraft idea: *Unbudging Vest*: slow Regeneration, knockback immunity.
20. **Toe ring** - +3 Str, +3 heavy strike; needs a bare foot.
    Minecraft idea: *Barefoot Band*: bonus only with the boot slot empty.
21. **Spiked kneepads** - 10% reflect; cancels momentum attacks.
    Minecraft idea: *Porcupine Greaves*: Thorns plus immunity to charge/ram.
22. **Size-changing boxers** - +2 Con and the shell spell; later doubled below-waist damage but no trousers.
    Minecraft idea: *Lucky Shorts*: grants Stubborn Bubble, blocks leg armour.
23. **Foot-care kit** - nightly use in a safe area: +15% barefoot damage, unbreakable feet, traps give a warning and 5 s delay; 30 h.
    Minecraft idea: *Footbath Set*: Safe Room ritual, one-day buff, traps click before firing.
24. **Fur brush** - 10 min brushing gives +2 Con for 30 h.
    Minecraft idea: *Kindly Comb*: brush a pet for a day-long health buff.
25. **Cursed crown** - +5 Int, +5 first impression, 15% bleed-type debuff on all attacks; wearer is bound to a later royal feud.
    Minecraft idea: *Crown of Bad Company*: strong, cannot be undone: marks you for a rival heir hunter on later Floors.
26. **Butterfly charm** - +4 jump skill, +1 Int, winged fairies no longer hostile.
    Minecraft idea: *Moth-Mourner's Bell*: higher jump, flying Grunts ignore you, but it jingles (mobs hear you).
27. **Goblin pass tattoo** - goblins are neutral; fairy types deal +20%.
    Minecraft idea: *Marked Forearm*: permanent faction truce with one Faction, +20% from its rival.
28. **Patch jacket** [LATE] - +1 all stats, +1 more per sewn patch, +50% thrown-bomb range; patches break when removed.
    Minecraft idea: *Patchwork Jacket*: Bosses drop patches; the best long-term build item.
29. **Trap bandana** [LATE] - +5 trap detection, trap-trigger spell, remote detonator.
    Minecraft idea: *Saboteur's Kerchief*: outlines traps within 8 blocks.
30. **Sticky toe ring** [LATE] - wall/ceiling walking for Dex x2 s every 6 h; passes your debuffs on.
    Minecraft idea: *Gecko Loop*: 10 s wall climbing; *Pass-It-On* transfers your effects.
31. **Night wyrm ring** [LATE] - +5% stats; marking a crawler and their death gives permanent stats, but no healing meanwhile.
    Minecraft idea: *Hunter's Vow*: mark an Elite, no healing until it dies, permanent small stat. Avoid the player-killing version in co-op.
32. **Goggles** [LATE] - see invisible and illusions; focus eye-spells.
    Minecraft idea: *Truthglass Goggles*.
33. **Four-leaf patch** [LATE] - once per floor redirects a lethal hit to the nearest ally.
    Minecraft idea: *Sorry, Friend*: funny co-op totem.
34. **Weapon oil** - longer bleeding.
    Minecraft idea: *Weeping Oil*: 50 hits of bleed.
35. **Copper chopper** - looted steam motorbike with sidecar/trailer; piloting skill.
    Minecraft idea: *Rattlebike*: fast corridor mount, noisy, shrinks Floor Map reveal radius (matches S note on fast travel).
36. **Endless duct tape** - C glossary.
    Minecraft idea: *Everlasting Tape*: field repair, 10% durability, long cooldown.

Mod-ready enchantments taken from the above: *Grudge* (damage per mob type), *Rebound* (reflect), *Footing* (no knockback/charges), *Weeping* (bleed), *Company* (party bonus), *Tidy Step* (trap delay), *Hush* (blocks casting), *Barefoot* (empty boot slot bonus), *Bottomless* (free basic ammo), *Taint* (target cannot be healed; the book debuff lasts about 5 min and blocks healing).

---

## 4. Skills, stats, levels, races, classes

Sources: W/book-1/skills/ , W/book-1/artifacts/the-dungeon-system , C/glossary/ , C/floors/floor-3/ , S (both books), https://booksofbrilliance.com/2026/11/27/dungeon-crawler-carl-classes-and-races-explained/ , https://booksofbrilliance.com/2026/12/08/dungeon-crawler-carl-classes-explained/ , https://nerdist.com/article/dungeon-crawler-carl-crawler-races-ranked/

### Stats and levels
- Five stats: Strength, Dexterity, Constitution, Intelligence, Charisma. Average human starts 3-5 (earlier notes).
- **3 points per level**, banked until race/class choice on floor 3 (W). This confirms the old [UNSURE]. Distributed in safe rooms (C). A transformed pet gets fixed gains instead (+1 Str, +1 Int, +2 Cha per level), no free points (S).
- Mana equals Intelligence: supported by one data point (24 spell points while Int is quoted as 24) **[UNSURE as a rule]**. Health comes from Constitution; exact formula not found **[UNSURE]**.
- Constitution also shortens the potion cooldown. Intelligence lengthens spells. Charisma drives shows, prices, charm. Strength decides what fits in inventory.
- XP only starts after the first kill achievement. Killing higher levels is worth more. XP curve not found **[UNSURE]**. Reference: both leads are L13 at the end of floor 2 (C) and L26-27 at the end of floor 3.
- Minecraft idea: *Grit, Reflex, Vigour, Wits, Presence*. Vigour: +1 HP and shorter potion cooldown; Wits: +1 max mana; Presence: more viewers and better prices; 3 points per level, spent only in the Safe Room, unlocked on Floor 3 (or bank visibly from Floor 1).

### Skills (grow by use; cap 15 for most)
| Book skill | Effect per level | Minecraft idea (original name) |
|---|---|---|
| Pugilism | +25% bare-hand damage | *Haymaker*: unarmed damage |
| Iron Punch | +10% gauntlet damage | *Clad Fist*: gauntlet bonus |
| Smush | +10% foot pressure | *Stomp*: damage on landing on mobs |
| Powerful Strike | multiplies unarmed hits | *Follow-Through*: charged hit |
| Foot Soldier | kick damage | *Bootless Kick*: knockback kick |
| Jump/pounce skills | higher pounce, jump attacks | *Springheel*: jump height |
| Dodge | evasion | *Sidestep*: short dash |
| Explosives Handling | more info, safer | *Steady Hands*: fewer accidents |
| Improvised bombs | +10% yield, halves early detonation | *Backyard Chemistry*: bigger bombs |
| Vehicle piloting | L5 unlocks full throttle | *Road Rash*: bike speed |
| Determine Value | sorts inventory, later prices | *Appraiser's Eye*: tooltip values |
| Slingshot | grounds flyers | *Pebble Sense*: accuracy |
| Find Traps | L10 shows all traps nearby | *Tripwise*: trap outline range |
| Escape Plan | reveals hidden signs and exits | *Back Door*: hints toward an unexplored door, not Stairwells |
| Regeneration | passive healing | *Knit*: slow regeneration |
| Good First Impression | friendlier reactions | *Silver Tongue*: prices |

### Races
Chosen on entering floor 3. Personal list shaped by earlier behaviour; about 80% stay as they are. One excerpt quotes 320 options for one crawler **[UNSURE]**.
1. **Human** - baseline, small bonus. Minecraft idea: *Plainfolk*: +1 to two stats of choice.
2. **Primal** - looks human, -1 all stats, skills can reach 20, access across skill types. Minecraft idea: *Firstborn*: skill cap 20, slower start.
3. **Cat** - night vision, claw attack, quick reflexes, first nine physical hits per day halved. Minecraft idea: *Alleykin*: night vision, 9 daily "lives" that halve hits.
4. **Doppelganger** - reshapes body mass, painful; looks only, no racial powers. Minecraft idea: *Clayborn*: swap armour points between body slots, disguise as an NPC.
5. **Changeling** - becomes any race touched, with its abilities. Minecraft idea: *Borrower*: copy one trait of the last mob type touched.
6. **Caprid** - upright goat; good with debuffs in practice. Minecraft idea: *Cragborn*: ram, no fall damage under 8 blocks.
7. **Amazonian** - tall, muscular; bonuses unconfirmed **[UNSURE]**. Minecraft idea: *Tallfolk*: +reach, +hearts, bigger hitbox.
8. **Tigran** - tiger-like; effects not found **[UNSURE]**. Minecraft idea: *Stripeclaw*: leap attack.
9. **Frost Maiden** - small, floating, ice magic. Minecraft idea: *Rimeling*: slow fall/hover, ice spells -50% cost, fire weak.
10. **Igneous** - rock and lava; fires lava, moves through earth. Minecraft idea: *Slagborn*: fire immune, water hurts, short burrow.
11. **Obsidian Butterfly** - passes through allies to buff them. Minecraft idea: *Glasswing*: walking through an ally heals them.
12. **Changbi Demon** - poison touch (also allies), acid immune, smoke form. Minecraft idea: *Sootfiend*: melee poison, brief smoke form, cannot be healed by allies.
13. **Lajabless** - two faces, one goat leg; abilities not found **[UNSURE]**. Minecraft idea: *Twoface*: day form charms, night form hits harder.
14. **Skyfowl** - proud eagle-like winged people (mostly NPC on floor 3). Minecraft idea: *Highperch*: short glide, light armour only.
15. **Bloodlust Sprite, Igneous, Crocodilian, Half-djinn** etc. appear as names only. Minecraft idea: use as NPC looks, not playable.

### Classes
C counts 127+ documented; another site claims about 40,000 were chosen across the crawl **[UNSURE]**. Real jobs and odd hobbies feed the list.
1. **Compensated Anarchist** - monk/rogue: traps, explosives, unarmed, media attention; weaker blades, dearer attack spells. Minecraft idea: *Paid Troublemaker*.
2. **Former Child Actor** - bard/rogue, rare: a temporary role each floor, poison/disease immunity, survive one death at 5% HP, unlocks a manager NPC. Minecraft idea: *Faded Star*: pick a new sub-role on each Floor.
3. **Monster Truck Driver** - tank whose toughness rises with speed; ram. Minecraft idea: *Demolition Darling*: armour scales with sprint time.
4. **Shieldmaiden** - party front line with shield/crossbow. Minecraft idea: *Doorholder*: allies behind you take -20%.
5. **Black Inquisitor General** - fighter, caster and cleric in one; hybrid boss-killer. Minecraft idea: *Grim Auditor*: heals on kill, spells cost health.
6. **Blizzardmancer** - ice caster. Minecraft idea: *Snowcaller*: slow stacks into freeze.
7. **Fire Spiritualist** - healer/support with fire. Minecraft idea: *Hearthkeeper*: campfire aura heals.
8. **Forsaken Aerialist** - stacks debuffs. Minecraft idea: *Falling Acrobat*: each air hit adds a debuff.
9. **Swashbuckler** - nimble blade user. Minecraft idea: *Rake*: parry then riposte.
10. **Shepherd** - fights with a herd. Minecraft idea: *Drover*: 3 pets instead of 1.
11. **NecroBard** - offered, not taken; effects not found **[UNSURE]**. Minecraft idea: *Dirge Singer*: note blocks raise the dead.
12. **Bomb Squad Tech** - offered, not taken **[UNSURE]**. Minecraft idea: *Wirecutter*: disarm and collect traps.
13. **Prize Fighter** - offered, not taken **[UNSURE]**. Minecraft idea: *Contender*: combo counter unarmed.
14. **Artist Alley Mogul** - a floor role for a performer: selling/creating. Minecraft idea: *Stallholder*: cheaper shops, sells anywhere.
15. **Glass Cannon** [LATE] - cheap, fast-learning spells, fragile. Minecraft idea: *Thin Porcelain*: half mana, half hearts.
16. **Agent Provocateur** [LATE] - upgrade of 1; advanced bomb shop. Minecraft idea: specialisation *Ringleader*.
17. **Arcanist (fire)**, **Ranger**, **Necromancer**, **Warlock**, **Fighter**, **Cleric** - ordinary fantasy options. Minecraft idea: ship 2-3 plain choices beside the odd ones.
18. Joke classes exist (shop clerk, farmer types). Minecraft idea: *Night Shift Cashier*: hungerless, throws snacks as heals.

Good mod rule: offer 3-5 classes picked from recorded play (bombs used, unarmed kills, spells cast, trades), as the books do.

---

## 5. Interface, inventory, potions, audience, loot, announcer

Sources: S/books/dungeon-crawler-carl/chapters/ , W/book-1/consumables/ , W/book-1/achievements/ , W/book-1/artifacts/the-dungeon-system , C/glossary/ , https://www.goodreads.com/notes/54659324-dungeon-crawler-carl/ (reader highlight, dot colours)

### Minimap
- You green, crawlers blue, NPCs white, mobs red, bonded pet orange; safe rooms marked green (C). Corpse marker not found **[UNSURE]**.
- Fog of war. Moving fast shrinks useful range. Mobs turn red to white when pacified.
- Boss rewards: neighborhood map fills about 1 square mile; borough guide adds mob types and level ranges even in fog. Reading an official sign reveals guilds. [LATE] a city boss drops a map with boss locations.
- Minecraft idea: *Floor Map* (exists): add green self arrow, orange pet dot, live red-to-white change, range cut while riding, and a *Ward Almanac* from Ward Bosses listing mobs and levels per area.

### Health bar / HUD
- Shows health, mana, map, chat, buffs/debuffs, quest and rating info. Mob name, level and health bar above the head; health bar appears once damaged (seen with the elemental); description on examining. Boss intro freezes the moment with a portrait-style announcement **[UNSURE on exact form]**. Star by the name for boss winners.
- Minecraft idea: *Nameplates*: level, rank and bar; *Marquee Card*: 3 s boss title card; *Boss Pins*: star beside player names.

### Inventory and hotlist
- Anything you can lift alone for about 4 s can be stored; no practical limit; time stops for contents (food keeps) but a lit fuse in a corpse kept burning; no living things. A hotlist gives quick access; slot count not found **[UNSURE]** (I recall 10, unconfirmed).
- Minecraft idea: *Deep Pockets*: backpack page growing with Grit; *Quick Belt*: 4-6 radial/hotkey slots for potions, scrolls and spells.

### Potions
- Healing gives at least 50% health, does not cure debuffs. Mana, antidote, iron skin (+100% armour 5 min), skill tonic (+1 level), "last skill +3" potion, stat potions (max two of a kind in one source).
- Cooldown depends on Constitution: 15 s vs about 2 min for the two leads. **Drinking during cooldown poisons you.** Scrolls bypass it.
- Minecraft idea: *Gut Clock*: potion cooldown bar, base 60 s, -2 s per Vigour, early drink = Poison II. Potions *Red Rescue*, *Blue Refill*, *Tin Skin*, *Quick Study*, *Clean Slate*.

### Audience
- Four counters: views (8+ s watching), followers, favourites, patrons. Popularity improves box quality. Counting starts on floor 2 (C).
- Three sponsor slots, auctioned on reaching floors 4, 5 and 6; higher bid means cheaper later gifts; sponsor boxes beat same-tier boxes. Top-10 board with bounties from floor 4; a listed survivor gets 10% of their bounty.
- Speaking against the organisers on air risks harsher treatment. No cameras in toilets.
- Minecraft idea: *The Gallery*: viewer number from varied kills, near deaths, Boss fights, bombs; falls when idle. Thresholds award *Fan Parcels*; at Floor 3 choose one of three *Backers* (arms dealer, snack firm, pet brand), each with a perk and a small demand.

### Loot boxes
- Six tiers: Bronze, Silver, Gold, Platinum, Legendary, Celestial. Safe-area opening only; unopened boxes cannot be traded.
- Types seen: Adventurer (supplies), Weapon, Apparel, Shoe, Brawler, Crowd Control, Magic Item, Beguiler, Looter, Survivor's (win below 5% health), Goblin (explosives), Mechanic's (building), Sapper's (traps), Pet, Boss, Lucky (scratch card), a "jerk" box for nasty acts, Fan (viewers vote, delivered after 30 h), Quest, Benefactor (sponsor).
- Scratch card "fireball or custard": damages or heals at random.
- Minecraft idea: keep Copper/Silver/Gold/Radiant and add a theme: *Provisions, Arms, Wardrobe, Cobbler's, Powder, Tinker's, Menagerie, Grimoire, Close Call, Scoundrel's, Fan, Backer's*. *Coin-Flip Card*: heal or explosion.

### Achievement triggers worth copying (as triggers only)
Entered early / with a pet / without weapon, armour or supplies / alone; first damage, first kill, first unarmed kill, first kill of a higher level; reading a sign; entering the guide room; first magic gear; wall-shaking explosion; hitting a boss; killing 20+ in one blast; two mobs killed with each other; stealing from a weaker crawler; placing a structure in battle; 5+ stomp kills in a boss fight; finding stairs; inventing an item; surviving gravity reversal; damaging something 75+ levels above; building a vehicle; trap injury; reward room; pacified enemy fighting for you; boss killed by five or fewer; quest finished before it was given.
- Many give nothing but a jab; others a box. That uneven reward is part of the humour.
- Minecraft idea: *Host Commendations*: about one in three gives no box, with a line saying so.

### Announcer tone (description only)
Game-show cheer over real cruelty; insults the player while rewarding them; pop-culture asides; mock-sincere warnings; loses patience; long item descriptions that hide the vital warning at the end; overfond of bare feet. A separate, official voice gives daily floor news, patches and death counts, with an upbeat sign-off.
- Minecraft idea: *the Host* (exists): own running obsession instead of feet (for example tidy inventories or hats), a daily *Floor Bulletin* with deaths, rule patches and time left. Keep it PG-13 and avoid the sexual jokes of the source.

---

## 6. Pets, NPCs, shops, safe rooms, crafting

Sources: C/characters/mongo/ , C/characters/mordecai/ , C/glossary/ , W/book-2/characters/mongo , W/book-2/characters/growler-gary , W/book-1/tattoos/* , S (all three books)

### Pets
- **Raptor pet** - from a pet reward room on floor 2 with a key that opens one cage. 7 inches tall at first, pink feathers, bites, eats all; mastiff-size on floor 3, later a mount; stops growing at L15.
- Rules: pets stay L1 until bonded; hostility must end first; unbonded pets are lost at floor change; bond came from rescuing it. Pet biscuit feeds for a day; the "enhanced" kind has 100+ random effects, half good, and made a cat sapient. Magic carrier costs 15,000 gold.
- Minecraft idea: *Menagerie Room*: one key, choose 1 of 5 cages. *Snaggle*, a feathered runner: bond by feeding plus saving it from danger, grows at levels 5/10/15, rideable at 10. *Dubious Treat*: random permanent effect on a pet. *Travel Crate* item. Other cages: *Ember Newt* (light, fire), *Pocket Hound* (tracks loot), *Glumtoad* (poison), *Clockwork Finch* (map reveal).
- Saddle [LATE]: rider +15% spell damage; mount +20% health and melee. Minecraft idea: *Matched Saddle*.

### Guides and NPCs
- **Guide/manager** - ex-contestant paying off a contract; L50, may not fight; new monster body on each floor; teaches rules, later brews potions. Guide access normally ends with floor 4 unless a class perk makes him a manager.
  Minecraft idea: *Old Hesk*: former Crawler, different body each Floor, in a *Guide's Den* near the start; gives tutorial tips, class advice, one brew per day.
- **Safe room keeper** - small L21-ish species that serves food and enforces peace.
  Minecraft idea: *Doorkeepers*: snack seller beside Safe Room Doors.
- **Publicist and talk-show hosts** - book interviews that raise popularity.
  Minecraft idea: *Interview Booth*: short multiple-choice dialogue that changes Gallery numbers.
- **Tattooed summoner (Signet)** - L60 elite with her own storyline; tattoos fight for her.
  Minecraft idea: *Inkwife Orla*: neutral Elite; help her to earn a tattoo summon.
- **Drunk gnoll bartender** - L25, trapped in his bar. W places him on floor 3 **[UNSURE]**.
  Minecraft idea: *Mumbling Barkeep*: trades rumours (Painted Area hints) for drinks.
- **Shopkeepers** (floor 3) - general goods, gear buyer, hobgoblin explosives stall, pharmacist, inn.
  Minecraft idea: *Sundries & Such*, *The Short Fuse*, *Doctor Maybe's*, *The Dented Tankard*.

### Clubs
- **Desperado Club** - members only by tattoo pass; entrances in several towns share one main room; casino, dance floor, market, pet room; opens from floor 3. Holding this pass blocks the rival club's.
- **Club Vanquisher** - rival club with its own pass; benefits barely described **[UNSURE]**.
- Minecraft idea: two exclusive memberships: *The Crooked Candle* (gambling, black market, bombs) and *The Upright Order* (healing, blessings, armour). Joining one closes the other. Shared instance reached from several doors.

### Safe rooms / personal space
- Safe rooms look like Earth shops on floor 1 (fast food, diner, office). Food, beds, showers, screens; loot opening and stat spending. Explosives go inert. Peace rule: 1st offence freeze about 100 s, 2nd one hour, 3rd gear stripped and dumped in a mob nest. A door opening throws a chaser away for about 75-120 s. **All close one hour before collapse and expel occupants.** Some give a daily XP cookie.
- Personal space: 50,000 gold base, 5 levels (C); available from floor 4 (S), moves with you. Upgrades: fast-rest bed (2 h, 30 h bonus), stat shower, training room, crafting studio, cleaner bot (25,000), manager room. Parties can join theirs.
- Minecraft idea: *Farmhouse improvements*: *Feather Bed* (short well-rested buff), *Rain Barrel Shower* (mobs notice you later), *Training Barn* (skill practice), *Potting Shed* (alchemy), *Powder Shed* (bombs), *Kennel*, bought with *Crowns* (coins). *Biscuit Tin*: one XP biscuit per day. *Last Call*: doors shut shortly before collapse, which would tie in with the Descent Window (design decision needed, conflicts with the current rule that the door stays usable).

### Crafting tables
- Alchemy, Sapper's (stabilises bombs and traps built on it), Engineering, Armourer's (scrap to armour), Repair bench, Metalwork, Bolt workshop, Makeup table; levels 1-3 seen. Recipes found by experiment; inventions get named and pay royalties.
- Minecraft idea: *Stillbench* (potions), *Fusebench* (bombs, traps, triggers), *Tinker's Bench* (vehicles, gadgets), *Scrap Anvil* (armour, patches), *Fletcher's Vice* (special bolts); each level 1-3 raising recipe tier and lowering mishap chance.

---

## Source conflicts and gaps

- **Hoarder kill, Krakaren tier, Ball level**: Krakaren is borough on its W page and neighborhood on W's floor page; Ball of Swine L15 appears on the floor and event pages but not its own.
- **Second Chance**: W says it revives a dead ally and that the lead died and was revived. S twice describes it as raising a monster/undead minion for a minute. S fits the "no respawn" rule, so I followed S.
- **Minion Army**: W book 1 and S say it converts enemies; W book 2 says it summons small creatures. Followed the first.
- **Hole**: W books 2-3 give it to the male lead; W book 4+ to the cat. Effect is consistent.
- **Protective Shell**: W book 2 calls it the cat's spell; detailed book 1 text says item spell of the lead.
- **Bosses vs. elemental**: old notes say the elemental was killed by a bomb; W's bestiary says it was not killed, while its item and floor pages say it was defeated. Treat as escaped **[UNSURE]**.
- **Floor 1 survivors**: 2.55M (W) vs under 1.3M (C). Floor times: F1 5 days, F2 6, F3 8, F4 10 (all C; fills the floor 3 gap in the old notes).
- **Not found**: mana costs for most spells, XP curve, health formula, hotlist size, corpse dots, club benefits, floor 3 stairwell guards (one stairway was gated by a quest), stats for most races/classes.
- **Refused automated access, not retried**: the fandom wiki (403 on robots.txt, 402 earlier), tvtropes (403), supersummary (429).
