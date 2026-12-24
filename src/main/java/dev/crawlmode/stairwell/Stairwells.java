package dev.crawlmode.stairwell;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.GateLook;
import dev.crawlmode.engine.stairwell.OpeningShow;
import dev.crawlmode.engine.stairwell.StairwellSign;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Stairwells {
    private static final double NEAR = 40;
    private static final int WRITE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final class Well {
        private final CellPos cell;
        private final FloorTemplate room;
        private final List<OpeningShow.Step> steps;
        private StairwellGate gate;
        private int openingFor = OpeningShow.LASTS;

        private Well(Cell cell, GateLook look) {
            this.cell = cell.pos();
            this.room = cell.template();
            this.steps = OpeningShow.steps(room, look.motion());
        }

        private BlockPos at(FloorTemplate.Marker marker) {
            return new BlockPos(cell.originX() + marker.x(), FloorLayout.FLOOR_Y + marker.y(), cell.originZ() + marker.z());
        }

        private boolean hasCompany(ServerLevel level) {
            return level.hasNearbyAlivePlayer(cell.originX() + FloorTemplate.SIZE / 2.0, FloorLayout.FLOOR_Y, cell.originZ() + FloorTemplate.SIZE / 2.0, NEAR);
        }
    }

    private final Map<CellPos, Well> wells = new HashMap<>();
    private final GateLook look;
    private final Function<String, BlockState> blocks;
    private boolean open;

    public Stairwells(FloorLayout layout, GateLook look, Function<String, BlockState> blocks) {
        this.look = look;
        this.blocks = blocks;
        layout.stairwells().forEach(stairwell -> wells.put(stairwell.cell(), new Well(layout.cell(stairwell.cell()).orElseThrow(), look)));
    }

    public int light() {
        return look.glow();
    }

    public boolean areSealed() {
        return !open;
    }

    public void open(Optional<ServerLevel> built, Predicate<CellPos> isBuilt) {
        open = true;
        built.ifPresent(level -> wells.values().stream().filter(well -> isBuilt.test(well.cell)).forEach(well -> {
            if (well.hasCompany(level)) {
                well.openingFor = 0;
                gateOf(level, well).startOpening();
            } else {
                change(level, well);
            }
        }));
    }

    public void seal(Optional<ServerLevel> built, Predicate<CellPos> isBuilt) {
        open = false;
        built.ifPresent(level -> wells.values().stream().filter(well -> isBuilt.test(well.cell)).forEach(well -> change(level, well)));
    }

    private void change(ServerLevel level, Well well) {
        well.openingFor = OpeningShow.LASTS;
        well.room.openings().forEach(opening -> level.setBlock(well.at(opening.at()), blocks.apply(open ? opening.open() : opening.sealed()), WRITE_FLAGS));
        if (well.gate != null) {
            well.gate.discard();
        }
    }

    public void onCellBuilt(ServerLevel level, CellPos cell) {
        Well well = wells.get(cell);
        if (well == null) {
            return;
        }
        for (BlockPos at : BlockPos.betweenClosed(well.at(new FloorTemplate.Marker(0, 0, 0)),
                well.at(new FloorTemplate.Marker(FloorTemplate.SIZE - 1, well.room.height() - 1, FloorTemplate.SIZE - 1)))) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock) {
                level.setBlock(at, Block.updateFromNeighbourShapes(state, level, at), WRITE_FLAGS);
            }
        }
        change(level, well);
    }

    public void tick(ServerLevel level, Predicate<CellPos> isBuilt, Optional<StairwellSign> sign) {
        for (Well well : wells.values()) {
            if (well.openingFor < OpeningShow.LASTS) {
                well.steps.stream().filter(step -> step.tick() == well.openingFor)
                        .forEach(step -> level.setBlock(well.at(step.at()), blocks.apply(step.block()), WRITE_FLAGS));
                well.openingFor++;
            }
            if (well.hasCompany(level) && isBuilt.test(well.cell)) {
                gateOf(level, well).show(sign);
            }
        }
    }

    private StairwellGate gateOf(ServerLevel level, Well well) {
        if (well.gate == null || well.gate.isRemoved()) {
            well.gate = StairwellGate.raise(level, well.cell, well.room, look, open);
        }
        return well.gate;
    }
}
