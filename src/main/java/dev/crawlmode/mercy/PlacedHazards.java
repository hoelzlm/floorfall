package dev.crawlmode.mercy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.crawlmode.CrawlMode;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

final class PlacedHazards {
    private static final int FIRE_SPREADS = 4;
    private static final int LONGEST_FLOW = 64;
    private static final double TOUCHING = 0.1;

    record Placed(UUID by, boolean kindled) {
        private static final Codec<Placed> CODEC = RecordCodecBuilder.create(placed -> placed.group(
                UUIDUtil.CODEC.fieldOf("by").forGetter(Placed::by),
                Codec.BOOL.fieldOf("kindled").forGetter(Placed::kindled)).apply(placed, Placed::new));
    }

    private static final Codec<Map<Long, Placed>> CODEC = Codec.unboundedMap(Codec.STRING.xmap(Long::parseLong, String::valueOf),
            Placed.CODEC);

    private final DeferredRegister<AttachmentType<?>> attachments =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private final Supplier<AttachmentType<Map<Long, Placed>>> placed = attachments.register("placed_hazards",
            () -> AttachmentType.<Map<Long, Placed>>builder(() -> Map.of()).serialize(CODEC.fieldOf("placed")).build());

    PlacedHazards(IEventBus modBus) {
        attachments.register(modBus);
    }

    void remember(Level level, BlockPos at, UUID by, boolean kindled) {
        var chunk = level.getChunkAt(at);
        Map<Long, Placed> all = new HashMap<>(chunk.getData(placed));
        all.put(at.asLong(), new Placed(by, kindled));
        chunk.setData(placed, Map.copyOf(all));
    }

    Optional<UUID> placerOf(Level level, BlockPos at) {
        return at(level, at).map(Placed::by);
    }

    private Optional<Placed> at(Level level, BlockPos at) {
        return level.getChunkAt(at).getExistingData(placed).map(all -> all.get(at.asLong()));
    }

    Stream<UUID> touching(LivingEntity victim, DamageSource source) {
        Level level = victim.level();
        AABB body = victim.getBoundingBox();
        if (source.is(DamageTypes.IN_FIRE)) {
            return cells(body).filter(at -> level.getBlockState(at).getBlock() instanceof BaseFireBlock)
                    .flatMap(at -> kindler(level, at).stream());
        }
        if (source.is(DamageTypes.LAVA)) {
            return cells(body).filter(at -> level.getFluidState(at).is(FluidTags.LAVA))
                    .flatMap(at -> pourer(level, at).stream());
        }
        if (source.is(DamageTypeTags.IS_DROWNING)) {
            BlockPos eyes = BlockPos.containing(victim.getEyePosition());
            return pourer(level, eyes).or(() -> placerOf(level, eyes)).stream();
        }
        if (source.is(DamageTypes.IN_WALL)) {
            return placerOf(level, BlockPos.containing(victim.getEyePosition())).stream();
        }
        return cells(body.expandTowards(0, -TOUCHING, 0).inflate(TOUCHING, 0, TOUCHING))
                .filter(at -> harmsBy(level, at, source))
                .flatMap(at -> placerOf(level, at).stream());
    }

    private static boolean harmsBy(Level level, BlockPos at, DamageSource source) {
        var block = level.getBlockState(at).getBlock();
        return source.is(DamageTypes.CAMPFIRE) && block instanceof CampfireBlock
                || source.is(DamageTypes.HOT_FLOOR) && level.getBlockState(at).is(Blocks.MAGMA_BLOCK)
                || source.is(DamageTypes.CACTUS) && block instanceof CactusBlock
                || source.is(DamageTypes.SWEET_BERRY_BUSH) && block instanceof SweetBerryBushBlock
                || source.is(DamageTypes.FREEZE) && level.getBlockState(at).is(Blocks.POWDER_SNOW)
                || source.is(DamageTypes.STALAGMITE) && block instanceof PointedDripstoneBlock;
    }

    private static Stream<BlockPos> cells(AABB box) {
        return BlockPos.betweenClosedStream(box.deflate(1.0E-6)).map(BlockPos::immutable);
    }

    private Optional<UUID> kindler(Level level, BlockPos fire) {
        return at(level, fire).filter(Placed::kindled).or(() -> BlockPos
                .betweenClosedStream(new AABB(fire).inflate(FIRE_SPREADS)).map(BlockPos::immutable)
                .flatMap(near -> at(level, near).filter(Placed::kindled).stream()).findFirst()).map(Placed::by);
    }

    private Optional<UUID> pourer(Level level, BlockPos from) {
        FluidState start = level.getFluidState(from);
        if (start.isEmpty()) {
            return Optional.empty();
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(from);
        while (!open.isEmpty() && seen.size() < LONGEST_FLOW) {
            BlockPos at = open.remove();
            if (!seen.add(at)) {
                continue;
            }
            FluidState here = level.getFluidState(at);
            if (here.isSource()) {
                Optional<UUID> by = placerOf(level, at);
                if (by.isPresent()) {
                    return by;
                }
                continue;
            }
            for (Direction side : Direction.values()) {
                FluidState next = level.getFluidState(at.relative(side));
                if (side != Direction.DOWN && next.getType().isSame(start.getType())
                        && (side == Direction.UP || next.getAmount() > here.getAmount() || next.isSource())) {
                    open.add(at.relative(side));
                }
            }
        }
        return Optional.empty();
    }
}
