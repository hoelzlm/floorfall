package dev.crawlmode.engine.ranking;

public record Rank(int place, String name, boolean own, boolean out, int floor, int level, int bosses, long viewers, long points) {}
