package dev.crawlmode.engine.magic;

public record KnownSpell(String id, int rank, int experience, int experienceForNextRank, int cost, int cooldown,
        int cooldownLeft) {}
