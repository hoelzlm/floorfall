package dev.crawlmode.engine.calling;

public record Punch(int count, double power, double factor) {
    public boolean finishes() {
        return factor > 1;
    }
}
