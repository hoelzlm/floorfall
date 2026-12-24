package dev.crawlmode.creature;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class ParcelCreature extends CrawlCreature {
    private static final EntityDataAccessor<Boolean> CLOSED =
            SynchedEntityData.defineId(ParcelCreature.class, EntityDataSerializers.BOOLEAN);
    private static final double OPENS_WITHIN = 4.5;
    private static final float KEEPS_OUT = 0.5F;
    private static final int CLOSES_AFTER = 120;
    private static final float FOLDS = 0.2F;

    private int bored;
    private float shut = 1;
    private float shutBefore = 1;

    public ParcelCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLOSED, true);
    }

    @Override
    protected Goal noticingGoal() {
        return new NearestAttackableTargetGoal<>(this, Player.class, true, (prey, level) -> !isClosed() || distanceTo(prey) <= OPENS_WITHIN);
    }

    public boolean isClosed() {
        return getEntityData().get(CLOSED);
    }

    @Override
    public boolean isHelpless() {
        return isClosed();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bored = getTarget() == null ? bored + 1 : 0;
        if (isClosed() && getTarget() != null) {
            getEntityData().set(CLOSED, false);
            hold(false);
            playSound(SoundEvents.BARREL_OPEN, 1.2F, 0.7F);
        } else if (isClosed()) {
            hold(true);
        } else if (bored > CLOSES_AFTER) {
            getEntityData().set(CLOSED, true);
            playSound(SoundEvents.BARREL_CLOSE, 1, 0.8F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, isClosed() ? damage * KEEPS_OUT : damage);
    }

    @Override
    public void tick() {
        super.tick();
        shutBefore = shut;
        shut = Mth.approach(shut, isClosed() ? 1 : 0, FOLDS);
    }

    @Override
    public float closed(float partialTicks) {
        return Mth.lerp(partialTicks, shutBefore, shut);
    }
}
