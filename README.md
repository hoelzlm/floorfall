# Dungeon Crawl Mode

A Minecraft mod that ends the world and puts what is left of it on television.

For a few days you play normal survival. Then the Apocalypse comes, every player is dropped into a dungeon of nine Floors, and a cheerful Host comments on what happens to them. Find a Stairwell before the Floor collapses, go down, and leave the last Floor alive.

On the way there are many Factions of monsters and their Bosses, Safe Rooms, Loot Boxes, Levels and Stats, Spells, weapons with a name and a trick, things to throw, an Audience with Sponsors, traders and a pet. It works alone and with friends.

> **Unofficial fan work.** This mod is inspired by the book series *Dungeon Crawler Carl*. It is not affiliated with, endorsed by or connected to its author or publisher. All names, characters and texts in the mod are its own, and nothing is quoted from the books. It is also not an official Minecraft product, and is neither approved by nor associated with Mojang or Microsoft.

## Screenshots

| | |
| --- | --- |
| ![Two goblins attack in a marble hall](docs/images/fight.jpg) A fight on Floor 1 | ![A wooden farmhouse with chests, beds and a trader](docs/images/safe-room.jpg) Your Safe Room, with its guide and a trader |
| ![A huge brass machine in a marble hall](docs/images/clockwork-colossus.jpg) The Clockwork Colossus | ![A hooded king with two ghostly swords](docs/images/hollow-king.jpg) The Hollow King of Thieves |
| ![A village with market stalls](docs/images/village.jpg) The village of Floor 3 | ![Three cards, each with a Calling](docs/images/calling.jpg) Choosing a Calling |

## Install

You need Minecraft **26.3**, NeoForge **26.3.0.118** or newer for 26.3, and the mod's jar, `crawlmode-1.0.0.jar`. If you were not given a jar, [build it](#build-from-source). The mod has to be on the server **and** on every player's game.

### For a player

1. Download the NeoForge installer for 26.3 from [neoforged.net](https://neoforged.net/), run it and choose *Install client*. The installer needs Java. The game itself brings its own Java 25 with the Minecraft launcher.
2. Start the *NeoForge* profile once in the launcher, then quit.
3. Put the jar into the `mods` folder of your Minecraft folder: `%APPDATA%\.minecraft\mods` on Windows, `~/Library/Application Support/minecraft/mods` on macOS, `~/.minecraft/mods` on Linux.
4. Start the *NeoForge* profile again and create a **new** survival world. The Crawl is final by default, so do not take a world you love.

### For a server

1. Install **Java 25**.
2. Run the NeoForge installer in an empty folder: `java -jar neoforge-26.3.0.118-installer.jar --installServer`
3. Put the jar into the `mods` folder there. Create it if it is missing.
4. Start the server with `./run.sh` (Windows: `run.bat`). The first start stops and asks you to read the [Minecraft EULA](https://aka.ms/MinecraftEULA). If you accept it, set `eula=true` in `eula.txt` and start again.
5. Every player installs the mod as above and joins.

You do not have to finish in one sitting. A restart of the server, or leaving a single-player world, stops the Crawl, and the next start goes on where it was: your Floor, the time left, your Level, Spells and Safe Room chests. You stand at the arrival of your Floor again; dead monsters and Bosses stay dead, but blocks you placed on a Floor and items lying there are gone. An update of the mod ends a running Crawl.

## How to play

- **Before.** You have three Minecraft days, one hour of play, to gather gear. You keep what you carry.
- **The Floor.** You arrive on Floor 1 with a *Contestant's Handbook*. It explains every key, item and rule, with your own keys and the settings of this Crawl. Read it.
- **The Floor Timer.** The bar at the top shows how long the Floor lasts. Stairwells stay sealed until the last 10 minutes. Whoever is still on the Floor at zero is out.
- **Finding a way down.** The Floor Map draws itself where you walk, but it does not mark Stairwells. Some items hint at them.
- **Safe Rooms.** Wooden doors with a lantern lead to a room that is yours alone. Nothing can hurt you there, but the Floor Timer goes on.
- **Loot Boxes.** Open them in your Safe Room. Anywhere else they burst and the prize is gone.
- **Getting stronger.** Kills, descents and Achievements give experience. Each Level gives points to spend on the Character Sheet.
- **Bosses.** Every Faction has one, three to a Floor. A Boss waits in its own room, fights in phases and shows each attack before it lands: get off the marks on the ground. Every Boss has one big trick of its own, and some leave it dazed if you answer them well. Beating a Boss gives a gold or radiant Loot Box and opens a gate, and one Boss per Floor gives away a Stairwell. Alone and with the gear of its Floor, plan one to two minutes and bring potions.
- **Your Calling.** On Floor 3 you choose one of three Callings, offered for how you have played so far. A Calling changes your Stats, gives you a Passive that works by itself, and a Spell or an item to start with. Nothing can touch you while you choose, but after a minute the Host chooses for you. There are 30 of them, and on Floor 6 yours grows: you choose one of two improvements.
- **Winning.** Take a Stairwell on Floor 9, the last one. You go home with what you carry and what is in your Safe Room chests.
- **Dying.** By default you are out and watch the others. Alone, you can choose a fresh Crawl in the chat.

## Keys

| Key | What it does |
| --- | --- |
| `M` (hold) | Big Floor Map |
| `Z` | Zoom the Floor Map |
| `K` | Character Sheet |
| `R` | Cast the chosen Spell |
| `V` / `B` | Next / previous Spell |
| `H` | Choose your Calling on Floor 3 and its improvement on Floor 6, later read what it does |

Change them under *Options > Controls > Key Binds*. Everything else (opening, throwing, talking, reading) is the normal use button.

## Commands

| Command | What it does | Who may use it |
| --- | --- | --- |
| `/crawl apocalypse` | Starts the Crawl now; after one is over, begins a new one from a clean world | Operators (level 2), or a world with cheats |
| `/crawl spawn <faction> <rank>` | Spawns one monster, for example `/crawl spawn marble_goblins grunt` (ranks: `grunt`, `elite`, `shaman`) | Operators |
| `/crawl calling <id>` | Gives you a Calling, for example `/crawl calling party_popper` (ids: `data/crawlmode/calling/callings.txt`) | Operators, for themselves |
| `/crawl floor <number>` | Takes you straight to a Floor, at the Level usual there and, if nobody stays behind above, with a fresh Floor Timer. Starts no Crawl by itself | Operators, for themselves |
| `/crawlgame skip [minutes]` | Sets the time left on the Floor Timer. Without a number: 10 minutes, when the Stairwells open | Operators |
| `/stairwell` | Takes you down as if you stood in a Stairwell. Sealed Stairwells stay sealed | Operators, for themselves |
| `/crawlgame fresh` | Starts a fresh Crawl | An eliminated player in single-player |
| `/crawlgame leave` | Leaves the Crawl for good | An eliminated player in single-player |

The last two are what the buttons in the chat do.

## Settings

The files appear in the `config` folder after the first start. The rules of the Crawl are in `crawlmode-settings.toml`. They count on the server (or for the world you play alone) and are read when it starts.

| Setting | Default | What it does | System property |
| --- | --- | --- | --- |
| `daysUntilApocalypse` | `3` | Minecraft days (20 minutes each) until the Crawl starts, 0 to 1000 | `crawlmode.apocalypseDelayDays` |
| `floorTimerMinutes` | `45` | How long a Floor lasts, 0.1 to 1440 | `crawlmode.floorTimerMinutes` |
| `elimination` | `PERMANENT` | `PERMANENT`: a death is final. `RESPAWN`: you return to the start of the Floor. A collapsing Floor is final either way | `crawlmode.elimination` |
| `difficulty` | `NORMAL` | How tough the monsters and Bosses are, see below | `crawlmode.difficulty` |

| Difficulty | Monster health | Monster damage |
| --- | --- | --- |
| `EASY` | 75% | 60% |
| `NORMAL` | 100% | 100% |
| `HARD` | 130% | 120% |
| `BRUTAL` | 160% | 140% |

Minecraft's own difficulty counts on top of this one. A system property, given to Java as `-Dcrawlmode.difficulty=hard`, wins over the file.

The Floor Map has settings of its own: `crawlmode-local.toml` for how far it reveals the Floor and shows dots, `crawlmode-client.toml` for its corner of the screen and its size.

## Build from source

You need git and any JDK from 17 on. Gradle fetches Java 25 itself.

```sh
git clone https://github.com/hoelzlm/mc-dungeon-crawler-mode.git
cd mc-dungeon-crawler-mode
./gradlew build
```

The jar is then in `build/libs`. `./gradlew runClient` starts the game with the mod, and `./gradlew runGameTestServer` runs the tests inside the game.

To work on the mod, read [CODING_STANDARDS.md](CODING_STANDARDS.md), the words we use in [GLOSSARY.md](GLOSSARY.md) and the decisions in [docs/adr](docs/adr).

## License

[MIT](LICENSE)
