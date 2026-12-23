# Creatures are data lines with a generated shape

A creature is a line in `creatures.txt` (size, speed, voice), a shape and a texture made by `tools/textures`, and a mob line of its Faction (health, damage, abilities). One entity class, one renderer and one model class serve them all, and entity types are registered by reading the data file. We chose this over a hand-written entity, model and renderer class per creature because three Floors and the Bosses need dozens of them, and the parts that differ are proportions, colours and numbers.

- When an ability is used is decided by `AbilityRoutine` in the engine, once per mob; `dev.crawlmode.creature` only carries it out. It is a package of its own, not an adapter, because the client needs its entity classes and it knows nothing of the Crawl. A vanilla mob in the Faction data uses the same routine.
- Shape and texture are described together in Python, one module per Faction in `tools/textures/creatures`, because box layout and paint must agree on every texel. The script writes `assets/crawlmode/creature/<id>.json` and the PNG files; both are committed and never edited by hand. `python3 tools/textures/build.py` rebuilds everything, `python3 tools/textures/preview.py out.png <id>` draws a creature without starting the game. It needs Python with Pillow; the Gradle build does not.
- Animation goes by part name (`head`, `neck`, `right_arm`, `right_front_leg`, `wheel`, `key` and so on, listed in `shape.py`), so a new creature walks, strikes and winds up without code.
- What an ability does beyond a strike has a class of its own in `dev.crawlmode.creature`: `Maneuvers` moves the mob (leap, dive) or marks the ground, `Hatchery` brings Offshoots. How often a brood was laid stands in the mob's entity tags, because a mob gets a new `AbilityRoutine` each time its chunk loads.
- **Bosses** are such creatures too. Theirs may be larger than a door (`lair=true`), and their fights are described in ADR 0016.
- Behaviour classes: `MachineCreature`, `RiderCreature` (circles and charges instead of standing in reach), `FlyingCreature`. The client picks `WingedModel`, `RiderModel` or `GrubModel` by the parts a shape has (`right_wing`, `rider`, `cocoon` or `bung`).

To add a creature: a `creature` line, a `Shape` in a Faction module, a run of the script, a name in `en_us.json`, a `mob` line. Tests fail while one of them is missing. If it needs behaviour of its own, extend `CrawlCreature` and name the class in `CreatureTypes.behaviour`; if it moves unlike the others, extend `CreatureModel` and choose it in `CreatureClient`.

The cost is that shapes can only be changed through the script, not in a model editor.
