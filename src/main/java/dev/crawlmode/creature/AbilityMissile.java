package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Throw;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AbilityMissile extends ThrowableProjectile {
    private static final String POPS = "bubble";
    private static final int LONGEST_FLIGHT = 100;
    private static final double PULL_PER_BLOCK = 0.16;
    private static final double HARDEST_PULL = 1.8;
    private static final EntityDataAccessor<String> LOOK =
            SynchedEntityData.defineId(AbilityMissile.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> FALLS =
            SynchedEntityData.defineId(AbilityMissile.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> ROPED =
            SynchedEntityData.defineId(AbilityMissile.class, EntityDataSerializers.BOOLEAN);

    private Ability ability;
    private Mob tiedTo;
    private int rebounds;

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

    static AbilityMissile tie(ServerLevel level, LivingEntity owner, Ability ability, Mob ward) {
        AbilityMissile strand = new AbilityMissile(CreatureTypes.MISSILE.get(), level);
        strand.tiedTo = ward;
        strand.setOwner(owner);
        strand.setPos(ward.getBoundingBox().getCenter());
        strand.getEntityData().set(LOOK, ability.look());
        strand.getEntityData().set(ROPED, true);
        level.addFreshEntity(strand);
        return strand;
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
        return (ability == null || ability.kind() != AbilityKind.ROCKFALL) && super.canHitEntity(entity) && entity != owner && (owner == null || !Allegiance.sameFaction(owner, entity));
    }

    @Override
    public void tick() {
        if (tiedTo != null) {
            if (tiedTo.isAlive() && getOwner() != null && getOwner().isAlive()) {
                setPos(tiedTo.getBoundingBox().getCenter());
            } else {
                discard();
            }
            return;
        }
        if (level() instanceof ServerLevel && ability != null
                && (ability.kind() == AbilityKind.GRASP || ability.kind() == AbilityKind.SWARM || ability.kind() == AbilityKind.BUBBLE)) {
            GraspingHand.steer(this);
        }
        if (level() instanceof ServerLevel level && ability != null) {
            hitWhoeverItIsIn(level);
        }
        if (isRemoved()) {
            return;
        }
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (ability == null || tickCount > LONGEST_FLIGHT) {
                discard();
            } else {
                AbilityStrikes.particles(level, ability, position(), 1, 0.05, 0.01);
            }
        }
    }

    private void hitWhoeverItIsIn(ServerLevel level) {
        double margin = ProjectileUtil.computeMargin(this);
        level.getEntities(this, getBoundingBox().inflate(margin), this::canHitEntity).stream()
                .filter(entity -> entity.getBoundingBox().inflate(margin).contains(position()))
                .findFirst().ifPresent(entity -> hitTargetOrDeflectSelf(new EntityHitResult(entity, position())));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && ability != null && !getEntityData().get(FALLS)
                && hit.getEntity() instanceof LivingEntity victim && getOwner() instanceof LivingEntity owner) {
            if (ability.kind() == AbilityKind.SCATTER) {
                victim.damageCooldownTime = 0;
            }
            DamageSource source = damageSources().mobProjectile(this, owner);
            if (ability.kind() == AbilityKind.HOTHOUSE_SCENT) {
                if (owner instanceof Mob sprayer && victim.hurtServer(level, source, (float) ability.damage())) {
                    Scent.spray(level, sprayer, victim, ability);
                }
                return;
            }
            boolean hurt = AbilityStrikes.hurt(level, owner, victim, source, ability, ability.damage());
            if (hurt && ability.kind() == AbilityKind.GRASP) {
                GraspingHand.pull(owner, victim);
            } else if (hurt && isRoped()) {
                double pull = Math.min(HARDEST_PULL, victim.distanceTo(owner) * PULL_PER_BLOCK);
                victim.knockback(pull, victim.getX() - owner.getX(), victim.getZ() - owner.getZ(), source, (float) ability.damage());
            }
        }
    }

    @Override
    public boolean isPickable() {
        return POPS.equals(look());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!isPickable() || ability == null) {
            return false;
        }
        AbilityStrikes.particles(level, ability, position(), 14, 0.25, 0.08);
        playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.5F, 0.8F);
        discard();
        return true;
    }

    private boolean rebounds(HitResult hit) {
        if (ability.kind() != AbilityKind.BOUNCE || !(hit instanceof BlockHitResult wall) || hit.getType() != HitResult.Type.BLOCK
                || rebounds >= ability.specials().count()) {
            return false;
        }
        rebounds++;
        Vec3 normal = wall.getDirection().getUnitVec3();
        Vec3 way = getDeltaMovement();
        setPos(hit.getLocation().add(normal.scale(getBbWidth() / 2)));
        setDeltaMovement(way.subtract(normal.scale(2 * way.dot(normal))));
        needsSync = true;
        playSound(SoundEvents.AMETHYST_BLOCK_HIT, 1, 1.2F + rebounds * 0.15F);
        return true;
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level && ability != null && !rebounds(hit)) {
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
