package dev.crawlmode.client;

import dev.crawlmode.client.FloorMapSettings.Corner;

record FloorMapPlacement(int left, int top, int size) {
    static final int MARGIN = 4;
    static final int BELOW_TIMER = 22;
    private static final int ABOVE_HOTBAR = 58;
    private static final int BAR_HALF_WIDTH = 91;
    private static final int OFF_HAND_WIDTH = 30;
    private static final int SMALLEST_BESIDE_A_BAR = 96;
    private static final int CROSSHAIR = 10;

    static FloorMapPlacement of(int guiWidth, int guiHeight, int wanted, Corner corner) {
        boolean above = corner == Corner.TOP_LEFT || corner == Corner.TOP_RIGHT;
        int barHalf = above ? BAR_HALF_WIDTH : BAR_HALF_WIDTH + OFF_HAND_WIDTH;
        int beside = guiWidth / 2 - barHalf - 2 * MARGIN;
        boolean fitsBeside = beside >= Math.min(wanted, SMALLEST_BESIDE_A_BAR);
        int edge = fitsBeside ? MARGIN : above ? BELOW_TIMER : ABOVE_HOTBAR;
        int room = fitsBeside ? beside : guiWidth / 2 - CROSSHAIR - MARGIN;
        int height = fitsBeside ? guiHeight - 2 * MARGIN : guiHeight - BELOW_TIMER - ABOVE_HOTBAR;
        int size = Math.min(Math.min(wanted, room), height);
        int left = corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT ? MARGIN : guiWidth - size - MARGIN;
        return new FloorMapPlacement(left, above ? edge : guiHeight - size - edge, size);
    }

    int right() {
        return left + size;
    }

    int bottom() {
        return top + size;
    }
}
