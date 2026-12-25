package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.PlayDead;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class PerformerCreature extends CrawlCreature {
    private static final EntityDataAccessor<Boolean> DOWN =
            SynchedEntityData.defineId(PerformerCreature.class, EntityDataSerializers.BOOLEAN);
    private static final float FALLS = 0.1F;
    private static final int BREATHES_EVERY = 16;

    private final PlayDead death = new PlayDead();
    private float lying;
    private float lyingBefore;

    public PerformerCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOWN, false);
    }

    double admit(DamageSource source, double damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return damage;
        }
        boolean stood = !death.isDown();
        double admitted = death.admit(damage, getHealth());
        if (stood && death.isDown()) {
            goDown(true);
            SoundEvent last = getDeathSound();
            if (last != null) {
                playSound(last, 1, getVoicePitch());
            }
        }
        return admitted;
    }

    private void goDown(boolean down) {
        getEntityData().set(DOWN, down);
        hold(down);
        keepBusy(down);
        showRest();
    }

    boolean encore() {
        boolean called = death.encore();
        if (called) {
            getUp();
        }
        return called;
    }

    private void getUp() {
        goDown(false);
        setHealth((float) PlayDead.healthAfter(getMaxHealth()));
        playSound(SoundEvents.VILLAGER_CELEBRATE, 1, 0.8F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 12, 0.4, 0.5, 0.4, 0.05);
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (death.getsUp()) {
            getUp();
        } else if (death.isDown() && tickCount % BREATHES_EVERY == 0) {
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 1, 0.2, 0.05, 0.2, 0);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            lyingBefore = lying;
            lying = Mth.approach(lying, isHelpless() ? 1 : 0, FALLS);
        }
    }

    @Override
    public float lying(float partialTicks) {
        return Mth.lerp(partialTicks, lyingBefore, lying);
    }

    @Override
    public boolean isHelpless() {
        return getEntityData().get(DOWN);
    }

    @Override
    public boolean isPushable() {
        return !isHelpless() && super.isPushable();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isHelpless() && super.canAttack(target);
    }
}
