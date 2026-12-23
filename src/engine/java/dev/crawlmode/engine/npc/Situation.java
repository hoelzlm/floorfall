package dev.crawlmode.engine.npc;

public record Situation(int floor, long ticksLeft, long ticksUntilWindow, int unspentPoints, Belongings belongings, Companion companion) {
    public enum Companion { NONE, WELL, RESTING }
}
