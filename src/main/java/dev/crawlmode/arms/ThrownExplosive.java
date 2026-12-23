package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.Casualty;
import dev.crawlmode.engine.arms.Explosive;
import dev.crawlmode.engine.arms.Payload;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class ThrownExplosive extends ThrowableItemProjectile {
    private static final double BOUNCE = 0.35;
    private static final double REST_SPEED = 0.12;
    private static final double OFF_THE_FACE = 0.02;
    private static final double BLAST_HEIGHT = 0.3;
    private static final int LINGER_EVERY = 20;
    private static final int SMOKE_EVERY = 5;
    private static final int SMOKE_BLIND_TICKS = 30;
    private static final int PULL_TICKS = 15;
    private static final double PULL_SPEED = 0.28;
    private static final double BLAST_PUSH = 0.7;
    private static final double BLAST_LIFT = 0.35;
    private static final float BURN_SECONDS = 3;

    private @Nullable Explosive bomb;
    private ItemStack thrown = ItemStack.EMPTY;
    private int settledTicks;
    private int lingeringTicks;
    private boolean settled;

    ThrownExplosive(EntityType<? extends ThrownExplosive> type, Level level) {
        super(type, level);
    }

    ThrownExplosive(ServerLevel level, LivingEntity thrower, ItemStack stack) {
        super(Arms.THROWN_EXPLOSIVE.get(), thrower, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.TNT;
    }

    @Override
    public ItemStack getWeaponItem() {
        return thrown.isEmpty() ? getItem() : thrown;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.045;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return Monsters.isMonster(entity) && super.canHitEntity(entity);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            tickServer(server);
        } else if (!settled && !getItem().isEmpty()) {
            super.tick();
        }
    }

    private void tickServer(ServerLevel level) {
        if (bomb == null) {
            if (!(getItem().getItem() instanceof ExplosiveItem item)) {
                discard();
                return;
            }
            bomb = item.explosive();
        }
        if (lingeringTicks > 0) {
            linger(level);
            return;
        }
        if (settled) {
            settledTicks++;
        } else {
            super.tick();
        }
        if (isRemoved() || lingeringTicks > 0) {
            return;
        }
        switch (bomb.payload()) {
            case Payload.Blast blast -> burnFuse(level, ticks(blast.fuseSeconds()));
            case Payload.Implode implode -> {
                if (tickCount >= ticks(implode.fuseSeconds()) - PULL_TICKS) {
                    pull(level);
                }
                burnFuse(level, ticks(implode.fuseSeconds()));
            }
            case Payload.Mine mine -> watch(level, mine);
            case Payload.Burn ignored -> Show.puff(level, ParticleTypes.FLAME, position(), 1, 0.05, 0);
            case Payload.Smoke ignored -> Show.puff(level, ParticleTypes.SMOKE, position(), 2, 0.05, 0);
        }
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * Arsenal.TICKS_PER_SECOND);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!landsOn(hit)) {
            setDeltaMovement(getDeltaMovement().multiply(-BOUNCE, 1, -BOUNCE));
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (landsOn(hit)) {
            return;
        }
        Vec3 normal = hit.getDirection().getUnitVec3();
        Vec3 speed = getDeltaMovement();
        Vec3 bounced = speed.subtract(normal.scale(2 * speed.dot(normal))).scale(BOUNCE);
        setPos(position().add(normal.scale(OFF_THE_FACE)));
        setDeltaMovement(bounced);
        if (isMine() || normal.y > 0 && bounced.length() < REST_SPEED) {
            settled = true;
            setDeltaMovement(Vec3.ZERO);
            needsSync = true;
        }
        if (level() instanceof ServerLevel && bounced.length() >= REST_SPEED) {
            Show.sound(this, SoundEvents.WOOD_HIT, 0.6F, 1.2F);
        }
    }

    private boolean isMine() {
        return getItem().getItem() instanceof ExplosiveItem item && item.explosive().payload() instanceof Payload.Mine;
    }

    private boolean landsOn(HitResult hit) {
        if (!(getItem().getItem() instanceof ExplosiveItem item)) {
            return false;
        }
        return switch (item.explosive().payload()) {
            case Payload.Burn burn -> shatter(hit, burn.seconds(), true);
            case Payload.Smoke smoke -> shatter(hit, smoke.seconds(), false);
            case Payload.Blast ignored -> false;
            case Payload.Mine ignored -> false;
            case Payload.Implode ignored -> false;
        };
    }

    private boolean shatter(HitResult hit, double seconds, boolean ablaze) {
        setDeltaMovement(Vec3.ZERO);
        if (level() instanceof ServerLevel server) {
            setPos(hit.getLocation());
            Show.sound(this, SoundEvents.SPLASH_POTION_BREAK, 1.2F, 0.8F);
            Show.sound(this, ablaze ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F);
            thrown = getItem();
            setItem(ItemStack.EMPTY);
            if (!ablaze) {
                hurtAround(server);
            }
            lingeringTicks = ticks(seconds);
        }
        return true;
    }

    private void burnFuse(ServerLevel level, int fuse) {
        Show.puff(level, ParticleTypes.SMOKE, position().add(0, 0.3, 0), 1, 0.02, 0);
        Show.puff(level, ParticleTypes.SMALL_FLAME, position().add(0, 0.3, 0), 1, 0.02, 0);
        if (tickCount == 1) {
            Show.sound(this, SoundEvents.TNT_PRIMED, 1.0F, 1.2F);
        }
        if (tickCount >= fuse) {
            explode(level);
        }
    }

    private void pull(ServerLevel level) {
        Show.ring(level, ParticleTypes.REVERSE_PORTAL, position().add(0, 0.3, 0),
                bomb.radius() * (0.2 + 0.8 * random.nextDouble()));
        for (LivingEntity monster : Targets.monstersAround(level, position(), bomb.radius())) {
            Vec3 inwards = position().subtract(monster.position());
            if (inwards.length() > 1) {
                Targets.push(monster, inwards.normalize().scale(PULL_SPEED));
            }
        }
        if (tickCount % 5 == 0) {
            Show.sound(this, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.5F);
        }
    }

    private void watch(ServerLevel level, Payload.Mine mine) {
        if (settledTicks == 1) {
            Show.sound(this, SoundEvents.TRIPWIRE_ATTACH, 1.0F, 0.8F);
        }
        if (settledTicks < ticks(mine.armSeconds())) {
            return;
        }
        if (settledTicks == ticks(mine.armSeconds())) {
            Show.sound(this, SoundEvents.TRIPWIRE_CLICK_ON, 1.0F, 1.4F);
        }
        if (settledTicks % LINGER_EVERY == 0) {
            Show.puff(level, DustParticleOptions.REDSTONE, position().add(0, 0.4, 0), 2, 0.05, 0);
        }
        if (!Targets.monstersAround(level, position(), mine.trigger()).isEmpty()) {
            explode(level);
        } else if (settledTicks >= ticks(mine.seconds())) {
            Show.puff(level, ParticleTypes.SMOKE, position(), 8, 0.1, 0.02);
            Show.sound(this, SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.2F);
            discard();
        }
    }

    private void explode(ServerLevel level) {
        hurtAround(level);
        Show.puff(level, ParticleTypes.EXPLOSION_EMITTER, blastCentre(), 1, 0, 0);
        Show.puff(level, ParticleTypes.LARGE_SMOKE, blastCentre(), 40, bomb.radius() / 3, 0.05);
        Show.puff(level, ParticleTypes.FLAME, blastCentre(), 40, bomb.radius() / 4, 0.1);
        Show.sound(this, SoundEvents.GENERIC_EXPLODE, 3.0F, 0.9F);
        discard();
    }

    private Vec3 blastCentre() {
        return position().add(0, BLAST_HEIGHT, 0);
    }

    private void hurtAround(ServerLevel level) {
        Vec3 centre = blastCentre();
        double across = 2 * bomb.radius();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, across, across, across), LivingEntity::isAlive)) {
            Casualty casualty = Targets.casualty(victim, getOwner());
            double damage = bomb.damageTo(casualty, Targets.distance(victim, centre), ServerExplosion.getSeenPercent(centre, victim));
            if (casualty == Casualty.THROWER) {
                damage = StuntDouble.ownBlast(victim, damage);
            }
            if (damage > 0 && victim.hurtServer(level, level.damageSources().source(Arms.BLAST_DAMAGE, this, getOwner()), (float) damage)) {
                shake(victim, centre);
            }
        }
    }

    public boolean throwsBack() {
        return bomb != null && !(bomb.payload() instanceof Payload.Burn) && !(bomb.payload() instanceof Payload.Smoke);
    }

    private void shake(LivingEntity victim, Vec3 centre) {
        if (bomb.payload() instanceof Payload.Burn) {
            if (Monsters.isMonster(victim)) {
                victim.igniteForSeconds(BURN_SECONDS);
            }
        } else if (throwsBack()) {
            Vec3 away = victim.position().subtract(centre).horizontal().normalize();
            Targets.push(victim, away.scale(BLAST_PUSH).add(0, BLAST_LIFT, 0));
            victim.syncVelocity = true;
        }
    }

    private void linger(ServerLevel level) {
        lingeringTicks--;
        boolean ablaze = bomb.payload() instanceof Payload.Burn;
        double spread = bomb.radius() * 0.45;
        if (ablaze) {
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.15, getZ(), 14, spread, 0.1, spread, 0.02);
            level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.1, getZ(), 1, spread, 0, spread, 0);
            if (lingeringTicks % LINGER_EVERY == 0) {
                hurtAround(level);
                Show.sound(this, SoundEvents.FIRE_AMBIENT, 1.0F, 1.0F);
            }
        } else {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.8, getZ(), 5, spread, 0.6, spread, 0.005);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8, getZ(), 12, spread, 0.6, spread, 0.005);
            if (lingeringTicks % SMOKE_EVERY == 0) {
                blind(level);
            }
        }
        if (lingeringTicks == 0) {
            discard();
        }
    }

    private void blind(ServerLevel level) {
        for (LivingEntity monster : Targets.monstersAround(level, position(), bomb.radius())) {
            monster.addEffect(new MobEffectInstance(Arms.SMOKE_BLIND, SMOKE_BLIND_TICKS), getOwner());
            if (monster instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
    }
}
