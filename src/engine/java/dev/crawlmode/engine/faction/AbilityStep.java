package dev.crawlmode.engine.faction;

public sealed interface AbilityStep {
    record Rest() implements AbilityStep {}

    record WindUp(Ability ability, boolean first) implements AbilityStep {}

    record Strike(Ability ability) implements AbilityStep {}

    record Sustain(Ability ability) implements AbilityStep {}
}
