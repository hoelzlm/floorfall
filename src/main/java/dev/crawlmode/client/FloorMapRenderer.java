package dev.crawlmode.client;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.aids.Area;
import dev.crawlmode.engine.map.DotKind;
import dev.crawlmode.engine.map.MapCell;
import dev.crawlmode.engine.map.MapDot;
import dev.crawlmode.engine.map.Terrain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

final class FloorMapRenderer {
    private enum Mark {
        SELF("self", 11),
        CRAWLER("crawler", 7),
        MATE("mate", 7),
        NPC("npc", 7),
        MONSTER("monster", 7),
        BOSS("boss", 11),
        AREA_BOSS("area_boss", 15),
        SAFE_ROOM_DOOR("safe_room_door", 11);

        private final Identifier sprite;
        private final Component label;
        private final int size;

        Mark(String name, int size) {
            this.sprite = FloorMapRenderer.sprite(name);
            this.label = FloorMapRenderer.label(name);
            this.size = size;
        }

        static Mark of(DotKind kind) {
            return switch (kind) {
                case MONSTER -> MONSTER;
                case CRAWLER -> CRAWLER;
                case MATE -> MATE;
                case NPC -> NPC;
                case BOSS -> BOSS;
                case AREA_BOSS -> AREA_BOSS;
            };
        }
    }

    private record LegendRow(Component label, Mark mark, int colour) {}

    private static final Identifier UNEXPLORED = sprite("unexplored");
    private static final Component NORTH = label("north");
    private static final int UNEXPLORED_SIZE = 16;
    private static final int FRAME = 4;
    private static final int PAINTED = 0x3030D0FF;
    private static final int PAINTED_EDGE = 0xFF60E0FF;
    private static final int NORTH_PLATE = 0xFF34303E;
    private static final int OUTLINE = 0xFF18141E;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int QUIET_TEXT = 0xFFB4B4C0;
    private static final int PADDING = 6;
    private static final int LEGEND_ICON = 12;
    private static final int LEGEND_STEP = 12;
    private static final int LEGEND_TOP = 28;
    private static final int LINE = 10;

    private final FloorMapView view;
    private final FloorMapTextures textures = new FloorMapTextures();

    FloorMapRenderer(FloorMapView view) {
        this.view = view;
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_map/" + name);
    }

    private static Component label(String name) {
        return Component.translatable("hud.crawlmode.floor_map." + name);
    }

    void clear() {
        textures.clear();
    }

    void drawMinimap(GuiGraphicsExtractor graphics, Minecraft minecraft, FloorMapPlacement place, double zoom,
            float partialTick) {
        drawPanel(graphics, place.left(), place.top(), place.size(), place.size());
        drawMap(graphics, minecraft, place.left() + FRAME, place.top() + FRAME, place.size() - 2 * FRAME,
                place.size() - 2 * FRAME, zoom, partialTick);
    }

    void drawFullScreen(GuiGraphicsExtractor graphics, Minecraft minecraft, double zoom, Component zoomKey,
            float partialTick) {
        Font font = minecraft.font;
        List<LegendRow> rows = legend();
        Component title = Component.translatable("hud.crawlmode.floor_map.title", view.floor());
        Component zoomHint = Component.translatable("hud.crawlmode.floor_map.zoom", zoomKey, zoomText(zoom));
        int textWidth = rows.stream().mapToInt(row -> font.width(row.label()) + LEGEND_ICON + 4).max().orElse(0);
        int legendWidth = Math.max(textWidth, Math.max(font.width(title), font.width(zoomHint))) + 2 * PADDING;
        int left = FloorMapPlacement.MARGIN;
        int top = FloorMapPlacement.BELOW_TIMER;
        int width = graphics.guiWidth() - 2 * left;
        int height = graphics.guiHeight() - top - FloorMapPlacement.MARGIN;
        int mapWidth = width - legendWidth - FRAME;
        drawPanel(graphics, left, top, width, height);
        drawMap(graphics, minecraft, left + FRAME, top + FRAME, mapWidth, height - 2 * FRAME, zoom, partialTick);

        int legendLeft = left + FRAME + mapWidth + PADDING;
        graphics.text(font, title, legendLeft, top + PADDING + 1, TEXT);
        graphics.text(font, zoomHint, legendLeft, top + PADDING + 1 + LINE, QUIET_TEXT);
        int step = Math.min(LEGEND_STEP, (height - LEGEND_TOP - FRAME) / rows.size());
        int y = top + LEGEND_TOP;
        for (LegendRow row : rows) {
            drawLegendRow(graphics, font, row, legendLeft, y + step / 2);
            y += step;
        }
    }

    private static String zoomText(double zoom) {
        return (zoom < 1 ? "1/" + Math.round(1 / zoom) : String.valueOf(Math.round(zoom))) + "x";
    }

    private List<LegendRow> legend() {
        List<LegendRow> rows = new ArrayList<>();
        for (Mark mark : Mark.values()) {
            if (mark == Mark.AREA_BOSS && !view.hasMetAnAreaBoss()) {
                continue;
            }
            rows.add(new LegendRow(mark.label, mark, 0));
        }
        rows.add(new LegendRow(label("painted"), null, PAINTED_EDGE));
        rows.add(new LegendRow(label("wall"), null, FloorMapView.WALL_EDGE));
        rows.add(new LegendRow(label("floor"), null, FloorMapView.FLOOR));
        rows.add(new LegendRow(label("doorway"), null, FloorMapView.DOORWAY));
        rows.add(new LegendRow(label("obstacle"), null, FloorMapView.OBSTACLE));
        if (view.has(Terrain.TURF)) {
            rows.add(new LegendRow(label("turf"), null, FloorMapView.TURF));
        }
        if (view.has(Terrain.WATER)) {
            rows.add(new LegendRow(label("water"), null, FloorMapView.WATER));
        }
        rows.add(new LegendRow(label("unexplored"), null, FloorMapView.UNEXPLORED));
        return rows;
    }

    private static void drawLegendRow(GuiGraphicsExtractor graphics, Font font, LegendRow row, int left, int middle) {
        int centre = left + LEGEND_ICON / 2;
        if (row.mark() != null) {
            drawMark(graphics, row.mark(), centre, middle);
        } else {
            graphics.fill(centre - 5, middle - 4, centre + 5, middle + 4, OUTLINE);
            if (row.colour() == FloorMapView.UNEXPLORED) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UNEXPLORED, centre - 4, middle - 3, 8, 6);
            } else {
                graphics.fill(centre - 4, middle - 3, centre + 4, middle + 3, row.colour());
            }
        }
        graphics.text(font, row.label(), left + LEGEND_ICON + 4, middle - 4, TEXT);
    }

    private static void drawPanel(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CharacterSheetScreen.PANEL, left, top, width, height);
    }

    private void drawMap(GuiGraphicsExtractor graphics, Minecraft minecraft, int left, int top, int width, int height,
            double zoom, float partialTick) {
        LocalPlayer player = minecraft.player;
        double pixel = zoom * minecraft.getWindow().getGuiScale();
        Vec3 position = player.getPosition(partialTick);
        double centreX = Math.round(position.x() * pixel) / pixel;
        double centreZ = Math.round(position.z() * pixel) / pixel;
        int middleX = left + width / 2;
        int middleY = top + height / 2;
        double reachX = width / zoom;
        double reachZ = height / zoom;

        textures.update(view);
        graphics.enableScissor(left, top, left + width, top + height);
        int shiftX = Math.floorMod((int) Math.floor(centreX * zoom), UNEXPLORED_SIZE);
        int shiftY = Math.floorMod((int) Math.floor(centreZ * zoom), UNEXPLORED_SIZE);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UNEXPLORED, left - shiftX, top - shiftY,
                width + UNEXPLORED_SIZE, height + UNEXPLORED_SIZE);
        graphics.pose().pushMatrix();
        graphics.pose().translate(middleX, middleY);
        graphics.pose().scale((float) zoom);
        graphics.pose().translate((float) -centreX, (float) -centreZ);
        textures.draw(graphics, centreX - reachX, centreZ - reachZ, centreX + reachX, centreZ + reachZ);
        graphics.pose().popMatrix();

        for (Area area : view.painted()) {
            int fromX = middleX + scaled(area.minX() - centreX, zoom);
            int fromY = middleY + scaled(area.minZ() - centreZ, zoom);
            int toX = middleX + scaled(area.maxX() + 1 - centreX, zoom);
            int toY = middleY + scaled(area.maxZ() + 1 - centreZ, zoom);
            graphics.fill(fromX, fromY, toX, toY, PAINTED);
            graphics.outline(fromX, fromY, toX - fromX, toY - fromY, PAINTED_EDGE);
        }
        for (MapCell door : view.doors()) {
            drawMark(graphics, Mark.SAFE_ROOM_DOOR, middleX + scaled(door.x() + 0.5 - centreX, zoom),
                    middleY + scaled(door.z() + 0.5 - centreZ, zoom));
        }
        for (MapDot dot : view.dots()) {
            Mark mark = Mark.of(dot.kind());
            int x = middleX + scaled(dot.x() + 0.5 - centreX, zoom);
            int y = middleY + scaled(dot.z() + 0.5 - centreZ, zoom);
            if (dot.kind() == DotKind.MATE) {
                x = Math.clamp(x, left + mark.size / 2 + 1, left + width - mark.size / 2 - 1);
                y = Math.clamp(y, top + mark.size / 2 + 1, top + height - mark.size / 2 - 1);
            }
            drawMark(graphics, mark, x, y);
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(middleX, middleY);
        graphics.pose().rotate((float) Math.toRadians(player.getViewYRot(partialTick) + 180));
        graphics.pose().translate(-Mark.SELF.size / 2f, -Mark.SELF.size / 2f);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Mark.SELF.sprite, 0, 0, Mark.SELF.size, Mark.SELF.size);
        graphics.pose().popMatrix();
        graphics.fill(middleX - 5, top, middleX + 5, top + 10, NORTH_PLATE);
        graphics.centeredText(minecraft.font, NORTH, middleX, top + 1, TEXT);
        graphics.disableScissor();
    }

    private static int scaled(double blocks, double zoom) {
        return (int) Math.round(blocks * zoom);
    }

    private static void drawMark(GuiGraphicsExtractor graphics, Mark mark, int x, int y) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, mark.sprite, x - mark.size / 2, y - mark.size / 2, mark.size, mark.size);
    }
}
