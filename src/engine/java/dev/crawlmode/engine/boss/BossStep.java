package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.AbilityStep;

public sealed interface BossStep {
    record Wait() implements BossStep {}

    record Enter(boolean first) implements BossStep {}

    record Change(int phase, boolean first) implements BossStep {}

    record Stagger(boolean first) implements BossStep {}

    record Act(AbilityStep step) implements BossStep {}

    record Reset() implements BossStep {}
}
