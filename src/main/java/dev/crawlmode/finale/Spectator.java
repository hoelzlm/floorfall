package dev.crawlmode.finale;

import dev.crawlmode.engine.finale.Reaction;
import java.util.Optional;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class Spectator extends Entity {
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Spectator.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(Spectator.class, EntityDataSerializers.INT);
    private static final String LOOK_KEY = "Look";
    private static final int CALM = -1;
    private static final int EXCITED_FOR = 60;
    private static final int CLAPS_EVERY = 5;
    private static final float CLAP_VOLUME = 0.25F;
    private static final int ONE_IN_CALLS_OUT = 5;

    private int excitedUntil;

    Spectator(EntityType<Spectator> type, Level level) {
        super(type, level);
    }

    static Spectator seat(ServerLevel level, Vec3 at, float yaw, int look) {
        Spectator spectator = new Spectator(Spectators.TYPE.get(), level);
        spectator.snapTo(at, yaw, 0);
        spectator.getEntityData().set(LOOK, look);
        level.addFreshEntity(spectator);
        return spectator;
    }

    public int look() {
        return getEntityData().get(LOOK);
    }

    public Optional<Reaction> mood() {
        int mood = getEntityData().get(MOOD);
        return mood == CALM ? Optional.empty() : Optional.of(Reaction.values()[mood]);
    }

    void react(ServerLevel level, Reaction reaction) {
        getEntityData().set(MOOD, reaction.ordinal());
        excitedUntil = tickCount + EXCITED_FOR + random.nextInt(EXCITED_FOR / 2);
        if (random.nextInt(ONE_IN_CALLS_OUT) == 0) {
            callOut(reaction);
        }
        if (reaction == Reaction.OVATION) {
            particles(level, random.nextBoolean() ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER);
        } else if (reaction == Reaction.BOO) {
            particles(level, ParticleTypes.ANGRY_VILLAGER);
        }
    }

    private void particles(ServerLevel level, ParticleOptions what) {
        level.sendParticles(what, getX(), getY() + getBbHeight() + 0.2, getZ(), 1, 0.2, 0.1, 0.2, 0);
    }

    private void callOut(Reaction reaction) {
        sound(switch (reaction) {
            case BOO -> SoundEvents.VILLAGER_NO;
            case GASP -> SoundEvents.VILLAGER_HURT;
            case LAUGHTER -> SoundEvents.WITCH_CELEBRATE;
            case APPLAUSE -> SoundEvents.VILLAGER_YES;
            case OVATION -> SoundEvents.VILLAGER_CELEBRATE;
        }, 0.9F);
    }

    private void sound(SoundEvent sound, float volume) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.NEUTRAL, volume, 0.7F + random.nextFloat() * 0.7F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || mood().isEmpty()) {
            return;
        }
        boolean claps = mood().filter(mood -> mood == Reaction.APPLAUSE || mood == Reaction.OVATION).isPresent();
        if (claps && (tickCount + look()) % CLAPS_EVERY == 0) {
            sound(SoundEvents.BAMBOO_WOOD_HIT, CLAP_VOLUME);
        }
        if (tickCount > excitedUntil) {
            getEntityData().set(MOOD, CALM);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, 0);
        builder.define(MOOD, CALM);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        getEntityData().set(LOOK, input.getIntOr(LOOK_KEY, 0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt(LOOK_KEY, look());
    }
}
