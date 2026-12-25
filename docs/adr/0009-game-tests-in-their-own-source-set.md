# Game tests live in their own source set and share one Crawl per server

What only a running game shows (spawns, item use, enchantment effects, a Floor discard) is tested by NeoForge game tests. They complement the engine seam of ADR 0002 and do not replace it: rules stay in engine tests.

- The tests are the source set `gametest`. Only the `gameTestServer` run loads it, joined with the mod's own classes, so the shipped jar, the client and the smoke run never see it.
- `GameTestRegistry` finds `@CrawlGameTest` methods in the mod's scan data. There is no list to edit, so parallel changes do not collide.
- The game test server ignores datapack dimensions and builds its worlds from the `flat_all_dimensions` world preset. The build generates a test-only copy of that preset with the Floors from `data/crawlmode/dimension` added; without it every Floor is missing.
- A server has one Crawl. A test that changes it sets `ownCrawl = true` and gets its own test environment, which the game runs alone. Every environment ends with all mock Crawlers leaving and a fresh Crawl. Whether a Crawl was running is asked of the Elimination, not of the dimension: a discarded Floor is rebuilt a tick later, and a Crawler who joins in between is not pulled. A fresh Crawl is offered in single player only, so the test server poses as one.
- The server ticks as fast as it can while chunks load on other threads, so a tick count is not a time. Wait for a condition with a generous `maxTicks`.

A finished test drops its callbacks (`FinishedTests`). Minecraft keeps every test until the run ends, and a callback that holds a mock Crawler holds the whole **Floor** the Crawler was on: 286 tests kept 147 levels and 4 GB alive, now 12 levels and under half a gigabyte.
