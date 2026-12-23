package dev.crawlmode.engine.space;

public record Body(double width, double height) {
    public Body {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("a body needs a width and a height");
        }
    }
}
