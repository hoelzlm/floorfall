package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BlindCreature extends CrawlCreature {
    private static final EntityDataAccessor<Boolean> UNDERGROUND =
            SynchedEntityData.defineId(BlindCreature.class, EntityDataSerializers.BOOLEAN);
    private static final float SINKS = 0.14F;
    private static final double SEARCHES_AT = 0.9;

    private float depth;
    private float depthBefore;

    public BlindCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(UNDERGROUND, false);
    }

    @Override
    protected Goal noticingGoal() {
        return new NearestAttackableTargetGoal<>(this, Player.class, true, (prey, level) -> Footsteps.isHeard(prey));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        if (target != null && !isBoss() && !Footsteps.isHeard(target)) {
            Vec3 noise = Footsteps.lastNoiseOf(target);
            setTarget(null);
            getNavigation().moveTo(noise.x, noise.y, noise.z, SEARCHES_AT);
        }
    }

    void goUnder(boolean under) {
        getEntityData().set(UNDERGROUND, under);
    }

    public boolean isUnderground() {
        return getEntityData().get(UNDERGROUND);
    }

    private boolean digs() {
        return !isWindingUp() && act().filter(kind -> kind == AbilityKind.RAIL_BURROW || kind == AbilityKind.RAIL_BREACH).isPresent();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            depthBefore = depth;
            depth = Mth.approach(depth, isUnderground() ? 1 : 0, isUnderground() ? SINKS : 2 * SINKS);
        } else if (isUnderground() && !digs()) {
            goUnder(false);
            hold(false);
        }
    }

    @Override
    public float depth(float partialTicks) {
        return Mth.lerp(partialTicks, depthBefore, depth);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return isUnderground() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean isPickable() {
        return !isUnderground() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !isUnderground() && super.isPushable();
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return !isUnderground() && super.isWithinMeleeAttackRange(target);
    }
}
