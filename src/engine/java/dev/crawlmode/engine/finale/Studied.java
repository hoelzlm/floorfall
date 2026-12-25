package dev.crawlmode.engine.finale;

public final class Studied {
    public enum Style { BLADE, SHOT, SPELL, BLAST }

    private static final double READ = 0.2;

    private Style known;

    public Studied(Style known) {
        this.known = known;
    }

    public Style known() {
        return known;
    }

    public double admits(Style style) {
        return style == known ? READ : 1;
    }

    public void learn(Style style) {
        known = style;
    }
}
