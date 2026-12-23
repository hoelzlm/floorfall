package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.Ability;
import java.util.List;

public record BossPhase(double from, List<Ability> attacks, List<String> summons, boolean guarded, double pace) {}
