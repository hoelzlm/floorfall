package dev.crawlmode.creature;

import dev.crawlmode.engine.finale.Comeback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ChampionCreature extends CrawlCreature {
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(ChampionCreature.class, EntityDataSerializers.BOOLEAN);
    private static final String COUNT = "count_";
    private static final double COUNT_SIZE = 1.2;
    private static final float FALLS = 0.15F;

    private final Comeback comeback = new Comeback();
    private float lying;
    private float lyingBefore;

    public ChampionCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOWN, false);
    }

    @Override
    public void die(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(level() instanceof ServerLevel) || !comeback.falls()) {
            super.die(source);
            return;
        }
        setHealth((float) Math.max(1, getMaxHealth() * Comeback.LEFT_LYING));
        getEntityData().set(DOWN, true);
        CreatureCombat.hush(this, Comeback.COUNTS_TO * Comeback.BEAT);
        showRest();
        hold(true);
        setDeltaMovement(Vec3.ZERO);
        playSound(SoundEvents.ARMOR_STAND_FALL, 1.5F, 0.7F);
    }

    public boolean isDown() {
        return getEntityData().get(DOWN);
    }

    @Override
    public boolean isHelpless() {
        return isDown();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        comeback.counts().ifPresent(count -> {
            FinaleProp.bring(level, COUNT + count, COUNT_SIZE, position().add(0, getBbHeight() * 0.7, 0),
                    (stage, prop) -> isAlive() && isDown() && prop.tickCount < Comeback.BEAT);
            playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, 1.4F - 0.2F * count);
        });
        if (comeback.rises()) {
            getEntityData().set(DOWN, false);
            hold(false);
            setHealth((float) (getMaxHealth() * Comeback.RISES_WITH));
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY(0.6), getZ(), 24, 0.4, 0.6, 0.4, 0.3);
            playSound(SoundEvents.PLAYER_LEVELUP, 1.2F, 0.7F);
        }
    }

    @Override
    public void tick() {
        super.tick();
        lyingBefore = lying;
        lying = Mth.approach(lying, isDown() ? 1 : 0, FALLS);
    }

    @Override
    public float lying(float partialTicks) {
        return Mth.lerp(partialTicks, lyingBefore, lying);
    }
}
