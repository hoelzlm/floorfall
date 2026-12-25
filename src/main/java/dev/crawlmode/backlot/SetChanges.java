package dev.crawlmode.backlot;

import dev.crawlmode.engine.backlot.CallSheet;
import dev.crawlmode.engine.backlot.SetChange;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class SetChanges {
    private static final int WATCHED_WITHIN = FloorTemplate.SIZE + FloorTemplate.SIZE / 2;
    private static final int REMINDS_EVERY = 20;
    private static final int MARKS_EVERY = 4;
    private static final int WRITE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
    private static final DustParticleOptions CHALK = new DustParticleOptions(0xFF5A2A, 1.4F);

    private final Map<CellPos, Cell> stages = new HashMap<>();
    private final Function<String, BlockState> states;
    private final Set<CellPos> built = new HashSet<>();
    private final Set<CellPos> changed = new HashSet<>();
    private final Map<CellPos, SetChange> running = new HashMap<>();

    public SetChanges(Collection<Cell> cells, Set<CellPos> lairs, Function<String, BlockState> states) {
        this.states = states;
        cells.stream().filter(cell -> cell.template().otherScene().isPresent() && !lairs.contains(cell.pos()))
                .forEach(cell -> stages.put(cell.pos(), cell));
    }

    public void onCellBuilt(CellPos pos) {
        built.add(pos);
    }

    public void tick(ServerLevel level) {
        stages.keySet().stream().filter(pos -> built.contains(pos) && CallSheet.isCalledAt(pos, level.getGameTime()) && isWatched(level, pos))
                .forEach(this::call);
        for (CellPos pos : List.copyOf(running.keySet())) {
            play(level, stages.get(pos), running.get(pos));
        }
    }

    public void call(CellPos pos) {
        if (stages.containsKey(pos)) {
            running.computeIfAbsent(pos, called -> new SetChange(stages.get(called).template(), changed.contains(called)));
        }
    }

    public boolean isScenery(ServerLevel level, BlockPos at) {
        Cell stage = stages.get(CellPos.containing(at.getX(), at.getZ()));
        int x = Math.floorMod(at.getX(), FloorTemplate.SIZE);
        int y = at.getY() - FloorLayout.FLOOR_Y;
        int z = Math.floorMod(at.getZ(), FloorTemplate.SIZE);
        if (stage == null || !stage.template().changes(x, y, z)) {
            return true;
        }
        FloorTemplate.Marker place = new FloorTemplate.Marker(x, y, z);
        BlockState there = level.getBlockState(at);
        return blockOf(stage.template(), place).filter(there::equals).isPresent()
                || blockOf(stage.template().otherScene().orElseThrow(), place).filter(there::equals).isPresent();
    }

    private Optional<BlockState> blockOf(FloorTemplate scene, FloorTemplate.Marker at) {
        return scene.blockAt(at.x(), at.y(), at.z(), Set.of()).map(block -> states.apply(block.blockId()));
    }

    private static boolean isWatched(ServerLevel level, CellPos pos) {
        return level.players().stream().anyMatch(crawler -> distance(crawler, pos) <= WATCHED_WITHIN);
    }

    private static double distance(Entity from, CellPos pos) {
        double middle = FloorTemplate.SIZE / 2.0;
        return Math.max(Math.abs(from.getX() - pos.originX() - middle), Math.abs(from.getZ() - pos.originZ() - middle));
    }

    private void play(ServerLevel level, Cell stage, SetChange change) {
        CellPos pos = stage.pos();
        int notice = change.ticksOfNoticeLeft();
        change.tick();
        if (notice > 0) {
            announce(level, pos, change, notice);
            return;
        }
        List<LivingEntity> inTheWay = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos.originX(), FloorLayout.FLOOR_Y, pos.originZ(),
                pos.originX() + FloorTemplate.SIZE, FloorLayout.FLOOR_Y + stage.template().height(), pos.originZ() + FloorTemplate.SIZE));
        List<FloorTemplate.Marker> leaving = change.toClear();
        for (FloorTemplate.Marker at : leaving) {
            BlockPos place = placeOf(pos, at);
            if (inTheWay.stream().noneMatch(who -> who.getBoundingBox().intersects(new AABB(place).move(0, 0.1, 0)))) {
                if (blockOf(change.from(), at).filter(level.getBlockState(place)::equals).isPresent()) {
                    strike(level, place, Blocks.AIR.defaultBlockState());
                }
                change.cleared(at);
            }
        }
        List<FloorTemplate.Marker> arriving = change.toSet();
        for (FloorTemplate.Marker at : arriving) {
            BlockPos place = placeOf(pos, at);
            if (inTheWay.stream().noneMatch(who -> who.getBoundingBox().intersects(new AABB(place)))) {
                if (!level.getBlockState(place).isAir()) {
                    level.destroyBlock(place, true);
                }
                strike(level, place, blockOf(change.to(), at).orElseThrow());
                change.set(at);
            }
        }
        if (!leaving.isEmpty() || !arriving.isEmpty()) {
            BlockPos middle = middle(pos);
            if (level.getGameTime() % MARKS_EVERY == 0) {
                level.playSound(null, middle, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.6F, arriving.isEmpty() ? 1.3F : 0.8F);
            }
        }
        if (change.isOver()) {
            running.remove(pos);
            if (!changed.remove(pos)) {
                changed.add(pos);
            }
            level.playSound(null, middle(pos), SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 2, 0.5F);
        }
    }

    private static void strike(ServerLevel level, BlockPos place, BlockState state) {
        BlockState seen = state.isAir() ? level.getBlockState(place) : state;
        level.setBlock(place, state, WRITE_FLAGS);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, seen), place.getX() + 0.5, place.getY() + 0.5, place.getZ() + 0.5,
                3, 0.3, 0.3, 0.3, 0.02);
    }

    private static BlockPos placeOf(CellPos pos, FloorTemplate.Marker at) {
        return new BlockPos(pos.originX() + at.x(), FloorLayout.FLOOR_Y + at.y(), pos.originZ() + at.z());
    }

    private static BlockPos middle(CellPos pos) {
        return new BlockPos(pos.originX() + FloorTemplate.SIZE / 2, FloorLayout.FLOOR_Y + 2, pos.originZ() + FloorTemplate.SIZE / 2);
    }

    private static void announce(ServerLevel level, CellPos pos, SetChange change, int left) {
        if (left % REMINDS_EVERY == 0) {
            level.playSound(null, middle(pos), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 2, left == REMINDS_EVERY ? 1.4F : 0.7F);
            Component warning = Component.translatable("crawlmode.floor_8.notice.set_change", left / REMINDS_EVERY)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            level.players().stream().filter(crawler -> distance(crawler, pos) <= FloorTemplate.SIZE / 2.0 + 1)
                    .forEach((ServerPlayer crawler) -> crawler.sendOverlayMessage(warning));
        }
        if (left % MARKS_EVERY == 0) {
            for (FloorTemplate.Marker at : change.footprint()) {
                BlockPos place = placeOf(pos, at);
                level.sendParticles(CHALK, place.getX() + 0.5, place.getY() + 0.1, place.getZ() + 0.5, 2, 0.25, 0.02, 0.25, 0);
            }
        }
    }
}
