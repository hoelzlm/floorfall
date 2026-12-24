package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AbilityPuddle extends Entity {
    private static final double DEEPEST_GROUND = 8;
    private static final int BITES_EVERY = 10;
    private static final double DEPTH = 0.5;
    private static final EntityDataAccessor<String> LOOK =
            SynchedEntityData.defineId(AbilityPuddle.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(AbilityPuddle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LASTS =
            SynchedEntityData.defineId(AbilityPuddle.class, EntityDataSerializers.INT);

    private Ability ability;
    private LivingEntity owner;

    public AbilityPuddle(EntityType<? extends AbilityPuddle> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void spill(ServerLevel level, LivingEntity owner, Ability ability, Vec3 at) {
        AbilityPuddle puddle = new AbilityPuddle(CreatureTypes.PUDDLE.get(), level);
        puddle.ability = ability;
        puddle.owner = owner;
        puddle.setPos(AbilityStrikes.groundBelow(level, owner, at, DEEPEST_GROUND));
        puddle.getEntityData().set(LOOK, ability.look());
        puddle.getEntityData().set(RADIUS, (float) ability.radius());
        puddle.getEntityData().set(LASTS, ability.specials().lasts());
        level.addFreshEntity(puddle);
    }

    public String look() {
        return getEntityData().get(LOOK);
    }

    public float radius() {
        return getEntityData().get(RADIUS);
    }

    public int lasts() {
        return getEntityData().get(LASTS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, "");
        builder.define(RADIUS, 1F);
        builder.define(LASTS, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (ability == null || tickCount > lasts()) {
            discard();
        } else if (tickCount % BITES_EVERY == 0) {
            AbilityStrikes.particles(level, ability, position().add(0, 0.1, 0), 5, radius() / 2, 0.02);
            AABB pool = new AABB(position(), position()).inflate(radius(), 0, radius()).expandTowards(0, DEPTH, 0);
            if (ability.kind() == AbilityKind.HOTHOUSE_NECTAR) {
                feed(level, pool);
            }
            for (LivingEntity victim : AbilityStrikes.foesIn(level, owner, pool)) {
                if (victim.position().subtract(position()).horizontalDistance() <= radius()) {
                    if (ability.kind() == AbilityKind.HOTHOUSE_NECTAR) {
                        AbilityStrikes.applyEffects(owner, victim, ability);
                        continue;
                    }
                    AbilityStrikes.hurt(level, owner, victim, damageSources().indirectMagic(this, owner), ability, ability.damage());
                }
            }
        }
    }

    private void feed(ServerLevel level, AABB pool) {
        for (Mob ally : level.getEntitiesOfClass(Mob.class, pool, ally -> ally.isAlive() && Allegiance.sameFaction(owner, ally))) {
            if (ally.getHealth() < ally.getMaxHealth()) {
                ally.heal((float) ability.damage());
                level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight(), ally.getZ(), 1, 0.2, 0.1, 0.2, 0);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
