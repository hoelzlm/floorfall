package dev.crawlmode.finale;

import dev.crawlmode.engine.finale.Footlights;
import dev.crawlmode.engine.finale.Footlights.Light;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Prop;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;

public final class FootlightRows {
    private static final List<Prop> ROWS = List.of(Prop.FOOTLIGHT_FIRST, Prop.FOOTLIGHT_SECOND);
    private static final int SEEN_WITHIN = 2 * FloorTemplate.SIZE;
    private static final int GLOWS_EVERY = 5;
    private static final int FLAMES_EVERY = 3;
    private static final int BURNS_EVERY = 10;
    private static final double FLAME_HEIGHT = 1.6;

    private final List<Cell> cells;

    public FootlightRows(FloorLayout layout, Set<CellPos> bossCells) {
        cells = layout.cells().stream().filter(cell -> !bossCells.contains(cell.pos())
                && ROWS.stream().anyMatch(row -> !cell.template().props(row).isEmpty())).toList();
    }

    public void tick(ServerLevel level) {
        for (Cell cell : cells) {
            if (level.players().stream().anyMatch(crawler -> isNear(crawler, cell))) {
                for (int row = 0; row < ROWS.size(); row++) {
                    burn(level, cell, cell.template().props(ROWS.get(row)), row);
                }
            }
        }
    }

    private static boolean isNear(ServerPlayer crawler, Cell cell) {
        double middle = FloorTemplate.SIZE / 2.0;
        return Math.max(Math.abs(crawler.getX() - cell.pos().originX() - middle), Math.abs(crawler.getZ() - cell.pos().originZ() - middle))
                <= SEEN_WITHIN;
    }

    private static void burn(ServerLevel level, Cell cell, List<FloorTemplate.Marker> row, int number) {
        long now = level.getGameTime();
        Light light = Footlights.at(now, number);
        Light before = Footlights.at(now - 1, number);
        if (light == Light.DARK || row.isEmpty()) {
            return;
        }
        if (light != before) {
            announce(level, at(cell, row.get(row.size() / 2)), light);
        }
        for (FloorTemplate.Marker mark : row) {
            BlockPos at = at(cell, mark);
            if (light == Light.GLOWING && now % GLOWS_EVERY == 0) {
                puff(level, at, ParticleTypes.SMALL_FLAME, 0.05, 0.004);
            } else if (light == Light.BURNING && now % FLAMES_EVERY == 0) {
                puff(level, at, ParticleTypes.FLAME, 0.3, 0.06);
                puff(level, at, ParticleTypes.FLAME, 0.9, 0.05);
            }
            if (light == Light.BURNING && now % BURNS_EVERY == 0) {
                AABB flame = new AABB(at).setMaxY(at.getY() + FLAME_HEIGHT);
                level.getEntitiesOfClass(ServerPlayer.class, flame).forEach(crawler -> scorch(level, crawler));
            }
        }
    }

    private static void scorch(ServerLevel level, ServerPlayer crawler) {
        float burn = (float) Footlights.burn(crawler.getMaxHealth(), crawler.getHealth());
        if (burn > 0) {
            crawler.hurtServer(level, level.damageSources().inFire(), burn);
        }
    }

    private static BlockPos at(Cell cell, FloorTemplate.Marker mark) {
        return new BlockPos(cell.pos().originX() + mark.x(), FloorLayout.FLOOR_Y + mark.y(), cell.pos().originZ() + mark.z());
    }

    private static void puff(ServerLevel level, BlockPos at, ParticleOptions what, double up, double speed) {
        level.sendParticles(what, at.getX() + 0.5, at.getY() + up, at.getZ() + 0.5, 2, 0.25, 0.1, 0.25, speed);
    }

    private static void announce(ServerLevel level, BlockPos at, Light light) {
        SoundEvent sound = light == Light.GLOWING ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.FIRECHARGE_USE;
        level.playSound(null, at, sound, SoundSource.BLOCKS, 0.7F, light == Light.GLOWING ? 1.6F : 0.9F);
    }
}
