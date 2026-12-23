package dev.crawlmode.audience;

import dev.crawlmode.engine.audience.Sponsor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class SponsorCrate extends Entity {
    private static final EntityDataAccessor<Integer> COLOUR =
            SynchedEntityData.defineId(SponsorCrate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LANDED =
            SynchedEntityData.defineId(SponsorCrate.class, EntityDataSerializers.BOOLEAN);
    private static final String COLOUR_KEY = "Colour";
    private static final String LANDED_KEY = "Landed";
    private static final double FALL_SPEED = 0.12;
    private static final int TRAIL_EVERY = 2;
    private static final int GLITTER_EVERY = 12;
    private static final int HUM_EVERY = 80;
    private static final float DUST_SIZE = 1.4F;

    SponsorCrate(EntityType<SponsorCrate> type, Level level) {
        super(type, level);
    }

    public static SponsorCrate drop(ServerLevel level, Sponsor sponsor, Vec3 from) {
        SponsorCrate crate = new SponsorCrate(SponsorCrates.TYPE.get(), level);
        crate.setPos(from);
        crate.getEntityData().set(COLOUR, sponsor.colour());
        crate.setCustomName(Component.literal(sponsor.brand()).withColor(sponsor.colour()));
        crate.setCustomNameVisible(true);
        level.addFreshEntity(crate);
        crate.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
        level.sendParticles(ParticleTypes.FIREWORK, from.x, from.y, from.z, 40, 0.4, 0.2, 0.4, 0.12);
        return crate;
    }

    public int colour() {
        return getEntityData().get(COLOUR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLOUR, 0xFFFFFF);
        builder.define(LANDED, false);
    }

    public boolean hasLanded() {
        return getEntityData().get(LANDED);
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            setDeltaMovement(0, -FALL_SPEED, 0);
            move(MoverType.SELF, getDeltaMovement());
            if (onGround() && !hasLanded()) {
                land(level);
            }
            shine(level);
        }
    }

    private void land(ServerLevel level) {
        getEntityData().set(LANDED, true);
        sound(SoundEvents.WOOD_FALL, 1, 0.6F);
        sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1, 1);
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 20, 0.5, 0.05, 0.5, 0.05);
        level.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 0.5, getZ(), 40, 0.3, 0.3, 0.3, 0.15);
    }

    private void shine(ServerLevel level) {
        if (!hasLanded() && tickCount % TRAIL_EVERY == 0 || tickCount % GLITTER_EVERY == 0) {
            level.sendParticles(new DustParticleOptions(colour(), DUST_SIZE), getX(), getY() + 1.1, getZ(), 3, 0.35, 0.3, 0.35, 0);
        }
        if (hasLanded() && tickCount % HUM_EVERY == 0) {
            sound(SoundEvents.BEACON_AMBIENT, 0.6F, 1.4F);
        }
    }

    public void burst(ServerLevel level) {
        sound(SoundEvents.CHEST_OPEN, 1, 1.2F);
        sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1, 1.2F);
        level.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 0.6, getZ(), 60, 0.3, 0.4, 0.3, 0.2);
        level.sendParticles(new DustParticleOptions(colour(), DUST_SIZE), getX(), getY() + 0.8, getZ(), 40, 0.6, 0.5, 0.6, 0);
        discard();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        getEntityData().set(COLOUR, input.getIntOr(COLOUR_KEY, 0xFFFFFF));
        getEntityData().set(LANDED, input.getBooleanOr(LANDED_KEY, false));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt(COLOUR_KEY, colour());
        output.putBoolean(LANDED_KEY, hasLanded());
    }
}
