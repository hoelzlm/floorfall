package dev.crawlmode.engine.save;

import dev.crawlmode.engine.boss.BossEncounter;
import dev.crawlmode.engine.faction.Fallen;

public record FloorTraces(BossEncounter.Snapshot bosses, Fallen.Snapshot monsters) {}
