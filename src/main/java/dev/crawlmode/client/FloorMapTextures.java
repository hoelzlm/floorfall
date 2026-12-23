package dev.crawlmode.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.map.MapCell;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

final class FloorMapTextures {
    private static final int SIZE = 256;

    private final Map<MapCell, DynamicTexture> regions = new HashMap<>();

    private static Identifier id(MapCell region) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "floor_map/region_" + region.x() + "_" + region.z());
    }

    void clear() {
        regions.keySet().forEach(region -> Minecraft.getInstance().getTextureManager().release(id(region)));
        regions.clear();
    }

    void update(FloorMapView view) {
        view.takeChanges().ifPresent(changes -> {
            Set<DynamicTexture> touched = new HashSet<>();
            for (int z = changes.fromZ(); z <= changes.toZ(); z++) {
                for (int x = changes.fromX(); x <= changes.toX(); x++) {
                    int colour = view.colourAt(x, z);
                    if (colour != FloorMapView.NOTHING) {
                        DynamicTexture region = regions.computeIfAbsent(
                                new MapCell(Math.floorDiv(x, SIZE), Math.floorDiv(z, SIZE)), FloorMapTextures::create);
                        region.getPixels().setPixel(Math.floorMod(x, SIZE), Math.floorMod(z, SIZE), colour);
                        touched.add(region);
                    }
                }
            }
            touched.forEach(DynamicTexture::upload);
        });
    }

    private static DynamicTexture create(MapCell region) {
        Identifier id = id(region);
        DynamicTexture texture = new DynamicTexture(id::toString, new NativeImage(SIZE, SIZE, true));
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return texture;
    }

    void draw(GuiGraphicsExtractor graphics, double west, double north, double east, double south) {
        for (MapCell region : regions.keySet()) {
            int left = region.x() * SIZE;
            int top = region.z() * SIZE;
            if (left < east && left + SIZE > west && top < south && top + SIZE > north) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, id(region), left, top, 0, 0, SIZE, SIZE, SIZE, SIZE);
            }
        }
    }
}
