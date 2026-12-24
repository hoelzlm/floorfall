# A Floor owns its place in the curve, not only its content

The Crawl has nine Floors, filled by different people at the same time. Each Floor therefore states in its own `floor.txt` where it stands in the curve: the Levels a Crawler arrives and leaves with, the factors on experience, Crawl Coins and Viewers, and the lowest Loot Box. The alternative, one table of all Floors, shows the curve at a glance but is a file everybody edits; `ProgressionPaceTest` and `AudiencePaceTest` print the whole curve instead.

- **The pace is slowed in one place.** Six more Floors of kills at growing rewards would reach any Level cap early, so `late-levels` in `progression.txt` makes every Level from 28 on dearer. Floors 1 to 3 play as before. The cap is 60, because the points of 59 Levels are still fewer than all Stats together can take, so a choice remains until the end.
- **The least box lifts Achievements and Sponsors, not Bosses.** A copper box on Floor 8 is no reward, but a Boss's tier is written on the Boss.
- **A Floor Timer is 45 minutes**, half of what it was with three Floors. A settings file written earlier keeps its number.
- **Borrowed content is marked and compared.** A Floor that is not filled yet says `borrowed`. A test finds the Floors that really share rooms or creatures with another and compares, so the mark can be neither forgotten nor removed too early. The rule that no two Bosses share a signature attack holds only among Floors without the mark.
- **`/crawl floor <N>` goes through the engine** as an Event, and gives the Level usual on that Floor. A Floor tried at Level 1 says nothing about it.
- **Empty Floors stay loaded as dimensions.** Six more cost about 0.1 ms of a 50 ms tick, 3 MB, and no start time that could be told from chance, which is less than creating them on demand would cost in code.
