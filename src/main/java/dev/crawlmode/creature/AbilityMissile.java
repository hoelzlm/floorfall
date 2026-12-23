package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Throw;
import dev.crawlmode.engine.homing.Heading;
import dev.crawlmode.engine.homing.Homing;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AbilityMissile extends ThrowableProjectile {
    private static final int LONGEST_FLIGHT = 100;
    private static final Homing SWARMING = new Homing(14, 90, 24);
    private static final double PULL_PER_BLOCK = 0.16;
    private static final double HARDEST_PULL = 1.8;
    private static final EntityDataAccessor<String> LOOK =
            SynchedEntityData.defineId(AbilityMissile.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> FALLS =
            SynchedEntityData.defineId(AbilityMissile.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> ROPED =
            SynchedEntityData.defineId(AbilityMissile.class, EntityDataSerializers.BOOLEAN);

    private Ability ability;

    public AbilityMissile(EntityType<? extends AbilityMissile> type, Level level) {
        super(type, level);
    }

    static void launch(ServerLevel level, LivingEntity owner, Ability ability, Vec3 from, Vec3 velocity) {
        AbilityMissile missile = new AbilityMissile(CreatureTypes.MISSILE.get(), level);
        missile.ability = ability;
        missile.setOwner(owner);
        missile.setPos(from);
        missile.setDeltaMovement(velocity);
        missile.getEntityData().set(LOOK, ability.look());
        missile.getEntityData().set(FALLS, ability.kind() == AbilityKind.LOB || ability.kind() == AbilityKind.PUDDLE);
        missile.getEntityData().set(ROPED, ability.kind() == AbilityKind.LASSO);
        level.addFreshEntity(missile);
    }

    public String look() {
        return getEntityData().get(LOOK);
    }

    public boolean isRoped() {
        return getEntityData().get(ROPED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, "");
        builder.define(FALLS, false);
        builder.define(ROPED, false);
    }

    @Override
    protected double getDefaultGravity() {
        return getEntityData().get(FALLS) ? Throw.GRAVITY : 0;
    }

    @Override
    protected float getAirDrag() {
        return 1;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        Entity owner = getOwner();
        return super.canHitEntity(entity) && entity != owner && (owner == null || !Allegiance.sameFaction(owner, entity));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (ability == null || tickCount > LONGEST_FLIGHT) {
                discard();
            } else {
                if (ability.kind() == AbilityKind.SWARM) {
                    chase();
                }
                AbilityStrikes.particles(level, ability, position(), 1, 0.05, 0.01);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && ability != null && !getEntityData().get(FALLS)
                && hit.getEntity() instanceof LivingEntity victim && getOwner() instanceof LivingEntity owner) {
            DamageSource source = damageSources().mobProjectile(this, owner);
            if (AbilityStrikes.hurt(level, owner, victim, source, ability, ability.damage()) && isRoped()) {
                double pull = Math.min(HARDEST_PULL, victim.distanceTo(owner) * PULL_PER_BLOCK);
                victim.knockback(pull, victim.getX() - owner.getX(), victim.getZ() - owner.getZ(), source, (float) ability.damage());
            }
        }
    }

    private void chase() {
        if (getOwner() instanceof Mob owner && owner.getTarget() != null) {
            Heading after = SWARMING.steer(heading(position()), heading(getDeltaMovement()),
                    List.of(heading(owner.getTarget().getBoundingBox().getCenter())));
            setDeltaMovement(after.x(), after.y(), after.z());
            needsSync = true;
        }
    }

    private static Heading heading(Vec3 vec) {
        return new Heading(vec.x, vec.y, vec.z);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level && ability != null) {
            if (ability.kind() == AbilityKind.LOB && getOwner() instanceof LivingEntity owner) {
                AbilityStrikes.blast(level, owner, this, hit.getLocation(), ability);
            } else if (ability.kind() == AbilityKind.PUDDLE && getOwner() instanceof LivingEntity owner) {
                AbilityPuddle.spill(level, owner, ability, hit.getLocation());
            } else {
                AbilityStrikes.particles(level, ability, hit.getLocation(), 12, 0.15, 0.1);
            }
            discard();
        }
    }
}
