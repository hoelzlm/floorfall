package dev.crawlmode.creature;

import dev.crawlmode.engine.ModId;
import dev.crawlmode.engine.finale.Comeback;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ChampionCreature extends CrawlCreature {
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(ChampionCreature.class, EntityDataSerializers.BOOLEAN);
    private static final String COUNT = "count_";
    private static final double COUNT_SIZE = 1.2;
    private static final double COUNT_HEIGHT = 2.7;
    private static final float CERTAIN = 100;
    private static final double HEARD_WITHIN = 10;
    private static final Component PIN_IT = Component.translatable("message.crawlmode.finale.pin");
    private static final float FALLS = 0.15F;
    private static final ResourceKey<DamageType> PIN =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.parse(ModId.of("pin")));

    private final Comeback comeback = new Comeback();
    private GroundMark pin;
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
        pin = GroundMark.circle((ServerLevel) level(), GroundMark.Form.REFUGE, position(), Comeback.PIN_REACH, Comeback.COUNTS_TO * Comeback.BEAT);
        level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(HEARD_WITHIN)).forEach(crawler -> crawler.sendOverlayMessage(PIN_IT));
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
        if (isDown() && !position().equals(pin.position())) {
            teleportTo(pin.getX(), pin.getY(), pin.getZ());
            setDeltaMovement(Vec3.ZERO);
        }
        comeback.counts().ifPresent(count -> {
            FinaleProp.bring(level, COUNT + count, COUNT_SIZE, position().add(0, COUNT_HEIGHT, 0),
                    (stage, prop) -> isAlive() && isDown() && prop.tickCount < Comeback.BEAT);
            playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, 1.4F - 0.2F * count);
        });
        List<ServerPlayer> pinning = isDown() ? pinning(level) : List.of();
        switch (comeback.count(!pinning.isEmpty())) {
            case RISES -> getUp(level);
            case OUT -> stayDown(level, pinning.getFirst());
            case STANDS, COUNTS -> { }
        }
    }

    private List<ServerPlayer> pinning(ServerLevel level) {
        return level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(Comeback.PIN_REACH), crawler -> crawler.isAlive()
                && !crawler.isSpectator() && crawler.position().subtract(position()).horizontalDistance() <= Comeback.PIN_REACH);
    }

    private void letGo() {
        getEntityData().set(DOWN, false);
        hold(false);
        pin.discard();
    }

    private void getUp(ServerLevel level) {
        letGo();
        setHealth((float) (getMaxHealth() * Comeback.RISES_WITH));
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY(0.6), getZ(), 24, 0.4, 0.6, 0.4, 0.3);
        playSound(SoundEvents.PLAYER_LEVELUP, 1.2F, 0.7F);
    }

    private void stayDown(ServerLevel level, ServerPlayer winner) {
        letGo();
        playSound(SoundEvents.BELL_BLOCK, 2, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 14, 0.5, 0.1, 0.5, 0.03);
        damageCooldownTime = 0;
        hurtServer(level, level.damageSources().source(PIN, null, winner), getMaxHealth() * CERTAIN);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return (!isDown() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, damage);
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
