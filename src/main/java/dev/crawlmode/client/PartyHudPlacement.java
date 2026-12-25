package dev.crawlmode.client;

import dev.crawlmode.client.FloorMapSettings.Corner;
import java.util.Optional;

record PartyHudPlacement(int left, int top, int width, int bottom) {
    static final int WIDTH = 104;
    static final int MARGIN = 4;
    private static final int BELOW_AUDIENCE = 24;
    private static final int BELOW_STATUS_EFFECTS = 54;
    private static final int ABOVE_MANA = 40;

    static PartyHudPlacement of(int guiWidth, int guiHeight, Optional<Corner> map) {
        boolean onTheRight = map.filter(corner -> corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT).isPresent();
        return new PartyHudPlacement(onTheRight ? guiWidth - MARGIN - WIDTH : MARGIN,
                onTheRight ? BELOW_STATUS_EFFECTS : BELOW_AUDIENCE, WIDTH, guiHeight - ABOVE_MANA);
    }

    int right() {
        return left + width;
    }
}
