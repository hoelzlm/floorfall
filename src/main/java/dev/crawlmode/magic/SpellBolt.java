package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.PointBlank;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.enchanting.Enchanting;
import dev.crawlmode.engine.homing.Homing;
import dev.crawlmode.engine.magic.SpellStrength;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SpellBolt extends ThrowableProjectile {
    private static final double SPEED = 1.5;
    private static final float FAN_DEGREES = 7;
    private static final Homing HOMING = new Homing(5, 35, 10);
    private static final double PUSH = 0.25;

    private int colour;
    private double damage;
    private int flight;

    public SpellBolt(EntityType<? extends SpellBolt> type, Level level) {
        super(type, level);
    }

    static void volley(ServerLevel level, ServerPlayer caster, int colour, SpellStrength strength) {
        for (int i = 0; i < strength.count(); i++) {
            float fan = (i - (strength.count() - 1) / 2F) * FAN_DEGREES;
            Vec3 heading = Vec3.directionFromRotation(caster.getXRot(), caster.getYRot() + fan);
            shoot(level, caster, colour, strength.power(), caster.getEyePosition().add(heading.scale(0.4)).add(0, -0.15, 0), heading,
                    strength.range());
        }
    }

    static void shoot(ServerLevel level, ServerPlayer caster, int colour, double damage, Vec3 from, Vec3 heading, double range) {
        SpellBolt bolt = new SpellBolt(Magic.BOLT.get(), level);
        bolt.colour = colour;
        bolt.damage = damage;
        bolt.flight = (int) Math.ceil(range / SPEED);
        bolt.setOwner(caster);
        bolt.setPos(from);
        bolt.shoot(heading.x, heading.y, heading.z, (float) SPEED, 0);
        Enchanting.makeHoming(bolt, HOMING);
        level.addFreshEntity(bolt);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    protected float getAirDrag() {
        return 1;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && Monsters.isMonster(entity);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel) {
            PointBlank.hit(this, this::canHitEntity).ifPresent(this::hitTargetOrDeflectSelf);
        }
        if (isRemoved()) {
            return;
        }
        super.tick();
        if (level() instanceof ServerLevel level && !isRemoved()) {
            if (tickCount > flight) {
                fizzleOut(level, position());
            } else {
                Show.puff(level, SpellShow.mote(colour), position().subtract(getDeltaMovement().scale(0.5)), 3, 0.06, 0.01);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity victim
                && getOwner() instanceof LivingEntity caster) {
            SpellDamage.hurt(level, this, caster, victim, damage);
            Targets.push(victim, getDeltaMovement().normalize().scale(PUSH), 1);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {}

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            fizzleOut(level, hit.getLocation());
        }
    }

    private void fizzleOut(ServerLevel level, Vec3 at) {
        Show.puff(level, SpellShow.mote(colour), at, 14, 0.1, 0.12);
        Show.puff(level, SpellShow.rune(colour), at, 3, 0.2, 0.05);
        Show.sound(level, at, SoundEvents.SHULKER_BULLET_HIT, 0.5F, 1.5F);
        discard();
    }
}
