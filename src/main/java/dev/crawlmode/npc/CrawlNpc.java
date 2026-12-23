package dev.crawlmode.npc;

import dev.crawlmode.engine.npc.Npc;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

public final class CrawlNpc extends PathfinderMob {
    private static final float NOTICES_FROM = 10;

    public CrawlNpc(EntityType<? extends CrawlNpc> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setPermanentlyInvulnerable(true);
        setCustomName(type.getDescription());
        setCustomNameVisible(true);
    }

    public Npc traits() {
        return NpcTypes.traits(getType());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, NOTICES_FROM, 1.0F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public void setDeltaMovement(Vec3 motion) {
        super.setDeltaMovement(new Vec3(0, Math.min(0, motion.y), 0));
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * traits().pitch();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    public void greet() {
        BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(traits().voice()))
                .ifPresent(voice -> playSound(voice, 1.0F, getVoicePitch()));
    }
}
