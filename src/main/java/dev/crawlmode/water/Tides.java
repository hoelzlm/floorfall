package dev.crawlmode.water;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.tide.Tide;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Tides {
    private static final int HEARD_WITHIN = FloorTemplate.SIZE + FloorTemplate.SIZE / 2;
    private static final int KEPT_WITHIN = 4 * FloorTemplate.SIZE;
    private static final int GURGLES_EVERY = 16;
    private static final int WRITE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;

    private final List<Cell> cells;
    private final Map<CellPos, Integer> shown = new HashMap<>();

    public Tides(FloorLayout layout) {
        cells = layout.cells().stream().filter(cell -> !cell.template().tide().isEmpty()).toList();
    }

    public void onCellBuilt(CellPos pos) {
        shown.put(pos, 0);
    }

    public void tick(ServerLevel level) {
        int height = Tide.height(level.getGameTime());
        for (Cell cell : cells) {
            if (shown.containsKey(cell.pos()) && isNear(level, cell, KEPT_WITHIN)) {
                flood(level, cell, height);
                Tide.announced(level.getGameTime()).ifPresent(turn -> announce(level, cell, turn));
            }
        }
    }

    private static boolean isNear(ServerLevel level, Cell cell, int within) {
        return level.players().stream().anyMatch(crawler -> distance(crawler, cell) <= within);
    }

    private static double distance(ServerPlayer crawler, Cell cell) {
        double middle = FloorTemplate.SIZE / 2.0;
        return Math.max(Math.abs(crawler.getX() - cell.pos().originX() - middle), Math.abs(crawler.getZ() - cell.pos().originZ() - middle));
    }

    private void flood(ServerLevel level, Cell cell, int height) {
        int before = shown.put(cell.pos(), height);
        if (before == height) {
            return;
        }
        for (FloorTemplate.Marker mark : cell.template().tide()) {
            int filling = Tide.filling(height, mark.y());
            BlockPos at = new BlockPos(cell.pos().originX() + mark.x(), FloorLayout.FLOOR_Y + mark.y(), cell.pos().originZ() + mark.z());
            if (filling != Tide.filling(before, mark.y())) {
                BlockState there = level.getBlockState(at);
                if (there.isAir() || there.is(Blocks.WATER)) {
                    level.setBlock(at, water(filling), WRITE_FLAGS);
                }
            }
        }
        if (height % GURGLES_EVERY == 0) {
            sound(level, cell, height > before ? 1.2F : 0.6F);
        }
    }

    private static BlockState water(int eighths) {
        return eighths == 0 ? Blocks.AIR.defaultBlockState()
                : Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, Tide.FULL - eighths);
    }

    private static void announce(ServerLevel level, Cell cell, Tide.Turn turn) {
        BlockPos middle = middle(cell);
        level.playSound(null, middle, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, turn == Tide.Turn.RISING ? 0.8F : 0.5F);
        for (FloorTemplate.Marker mark : cell.template().tide()) {
            if (mark.y() == 0) {
                level.sendParticles(ParticleTypes.SPLASH, cell.pos().originX() + mark.x() + 0.5, FloorLayout.FLOOR_Y + 0.2,
                        cell.pos().originZ() + mark.z() + 0.5, 2, 0.4, 0.1, 0.4, 0);
            }
        }
        level.players().stream().filter(crawler -> distance(crawler, cell) <= HEARD_WITHIN).forEach(crawler ->
                crawler.sendOverlayMessage(Component.translatable("tide.crawlmode." + turn.name().toLowerCase(Locale.ROOT))));
    }

    private static void sound(ServerLevel level, Cell cell, float pitch) {
        level.playSound(null, middle(cell), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 1.5F, pitch);
    }

    private static BlockPos middle(Cell cell) {
        return new BlockPos(cell.pos().originX() + FloorTemplate.SIZE / 2, FloorLayout.FLOOR_Y + 1, cell.pos().originZ() + FloorTemplate.SIZE / 2);
    }
}
