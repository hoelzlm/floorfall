package dev.crawlmode.finale;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.finale.Reaction;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Prop;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Spectators {
    public static final List<String> LOOKS = List.of("finale_spectator_lady", "finale_spectator_fan", "finale_spectator_critic");
    private static final float WIDTH = 0.7F;
    private static final float HEIGHT = 1.4F;
    private static final int SEEN_FROM_CHUNKS = 4;
    private static final double SITS_AT = 0.5;
    private static final int ROSES_HEAL_FOR = 100;
    private static final int QUARTER = 90;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(CrawlMode.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Spectator>> TYPE =
            ENTITIES.registerEntityType("finale_spectator", Spectator::new, MobCategory.MISC,
                    builder -> builder.sized(WIDTH, HEIGHT).clientTrackingRange(SEEN_FROM_CHUNKS).updateInterval(20).fireImmune().noLootTable());

    private Spectators() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    public static void seat(ServerLevel level, Cell cell) {
        for (FloorTemplate.Marker seat : cell.template().props(Prop.SPECTATOR)) {
            BlockPos at = new BlockPos(cell.pos().originX() + seat.x(), FloorLayout.FLOOR_Y + seat.y(), cell.pos().originZ() + seat.z());
            Spectator.seat(level, Vec3.atBottomCenterOf(at).subtract(0, isOnAStair(level, at) ? SITS_AT : 0, 0), towardsTheMiddle(seat),
                    level.getRandom().nextInt(LOOKS.size()));
        }
    }

    private static boolean isOnAStair(ServerLevel level, BlockPos at) {
        return level.getBlockState(at.below()).getBlock() instanceof StairBlock;
    }

    private static float towardsTheMiddle(FloorTemplate.Marker seat) {
        double x = FloorTemplate.SIZE / 2.0 - seat.x() - 0.5;
        double z = FloorTemplate.SIZE / 2.0 - seat.z() - 0.5;
        double yaw = Math.toDegrees(Math.atan2(-x, z));
        return Math.round(yaw / QUARTER) * QUARTER;
    }

    public static void react(ServerPlayer crawler, Cell cell, Reaction reaction) {
        ServerLevel level = crawler.level();
        AABB house = new AABB(cell.pos().originX(), FloorLayout.FLOOR_Y, cell.pos().originZ(), cell.pos().originX() + FloorTemplate.SIZE,
                FloorLayout.FLOOR_Y + cell.template().height(), cell.pos().originZ() + FloorTemplate.SIZE);
        List<Spectator> crowd = level.getEntitiesOfClass(Spectator.class, house);
        crowd.forEach(spectator -> spectator.react(level, reaction));
        if (!crowd.isEmpty() && reaction.throwsRoses()) {
            level.getEntitiesOfClass(ServerPlayer.class, house, other -> !other.isSpectator()).forEach(Spectators::throwRoses);
        }
    }

    private static void throwRoses(ServerPlayer crawler) {
        crawler.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ROSES_HEAL_FOR, 1));
        crawler.level().sendParticles(ParticleTypes.CHERRY_LEAVES, crawler.getX(), crawler.getY() + 3, crawler.getZ(), 40, 1.4, 0.4, 1.4, 0);
        crawler.level().sendParticles(ParticleTypes.HEART, crawler.getX(), crawler.getY() + 2.2, crawler.getZ(), 4, 0.5, 0.2, 0.5, 0);
        crawler.level().playSound(null, crawler.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5F, 1.4F);
    }
}
