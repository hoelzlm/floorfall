package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Charm;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class BananaPeel extends Entity implements ItemSupplier {
    private static final double REACH_OF_A_STAND = 64;
    private static final double SLIDE = 0.7;
    private static final double LIFT = 0.35;

    private UUID owner;
    private int lifeTicks;
    private int slipTicks;

    BananaPeel(EntityType<? extends BananaPeel> type, Level level) {
        super(type, level);
    }

    static void drop(ServerPlayer crawler, Charm.Peels peels) {
        ServerLevel level = crawler.level();
        List<BananaPeel> mine = level.getEntitiesOfClass(BananaPeel.class, crawler.getBoundingBox().inflate(REACH_OF_A_STAND),
                peel -> crawler.getUUID().equals(peel.owner));
        if (mine.size() >= peels.most()) {
            mine.stream().max(Comparator.comparingInt(peel -> peel.tickCount)).ifPresent(Entity::discard);
        }
        BananaPeel peel = new BananaPeel(Arms.BANANA_PEEL.get(), level);
        peel.owner = crawler.getUUID();
        peel.lifeTicks = Clock.ticks(peels.seconds());
        peel.slipTicks = Clock.ticks(peels.slip());
        peel.snapTo(crawler.position().add(0, 0.1, 0));
        level.addFreshEntity(peel);
        Show.sound(peel, SoundEvents.SLIME_BLOCK_FALL, 0.6F, 1.6F);
    }

    @Override
    public ItemStack getItem() {
        return Arms.PEEL_ICON.toStack();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            applyGravity();
            move(MoverType.SELF, getDeltaMovement());
            if (tickCount > lifeTicks) {
                discard();
                return;
            }
            level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.15),
                    entity -> entity.isAlive() && Monsters.isMonster(entity) && !Monsters.isBoss(entity)).stream()
                    .findFirst().ifPresent(monster -> trip(level, monster));
        }
    }

    private void trip(ServerLevel level, LivingEntity monster) {
        Vec3 ahead = Vec3.directionFromRotation(0, monster.getYRot());
        monster.addEffect(new MobEffectInstance(Arms.DAZZLED, slipTicks));
        Targets.push(monster, ahead.scale(SLIDE).add(0, LIFT, 0));
        Show.puff(level, ParticleTypes.CRIT, monster.position(), 12, 0.3, 0.2);
        Show.sound(monster, SoundEvents.SLIME_BLOCK_STEP, 1.2F, 0.6F);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
