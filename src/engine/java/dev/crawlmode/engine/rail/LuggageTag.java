package dev.crawlmode.engine.rail;

public enum LuggageTag {
    YELLOW(0xFFD23C),
    BLUE(0x3C7BFF),
    PURPLE(0xC05AF0),
    WHITE(0xF4F4F4),
    ;

    private final int colour;

    LuggageTag(int colour) {
        this.colour = colour;
    }

    public int colour() {
        return colour;
    }
}
