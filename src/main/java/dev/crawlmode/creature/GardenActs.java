package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Leap;
import dev.crawlmode.engine.garden.Cap;
import dev.crawlmode.engine.garden.Cling;
import dev.crawlmode.engine.garden.Shears;
import dev.crawlmode.engine.garden.Thread;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class GardenActs {
    private static final ResourceKey<DamageType> CLINGING =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "clinging"));
    private static final double JAWS_ARC = 0.3;
    private static final int CHEWS_EVERY = 12;
    private static final int CHEWS = 2;
    private static final double STUCK_SHARE = 2;
    private static final int GULPS_EVERY = 14;
    private static final double SPIT = 0.8;
    private static final double SPIT_UP = 0.35;
    private static final double LATCH_REACH = 0.35;
    private static final double HIGHEST_HOP = 1.2;
    private static final int HOP_TICKS = 12;
    private static final double ON_THE_BACK = 0.75;
    private static final double UP_THE_BACK = 0.4;
    private static final int STUNNED_TICKS = 50;
    private static final int BLADE_PARTICLES = 14;

    private final Mob mob;
    private final Runnable finish;
    private int elapsed;
    private LivingEntity victim;
    private Mob ward;
    private boolean stuck;
    private Cling cling;
    private Leap leap;
    private Vec3 heading = Vec3.ZERO;
    private AbilityMissile strand;

    GardenActs(Mob mob, Runnable finish) {
        this.mob = mob;
        this.finish = finish;
    }

    private void busy(boolean busy) {
        if (mob instanceof CrawlCreature creature) {
            creature.keepBusy(busy);
        }
    }

    void strike(ServerLevel level, Ability ability) {
        letGo(level);
        elapsed = 0;
        busy(ability.active() > 0);
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case HOTHOUSE_CLAMP -> clamp(level, ability);
            case HOTHOUSE_SWALLOW -> swallow(level, ability);
            case HOTHOUSE_NECTAR -> AbilityPuddle.spill(level, mob, ability, neediest(ability).position());
            case HOTHOUSE_SHELTER -> {
                turnSlowly();
                AbilityStrikes.particles(level, ability, mob.position().add(0, 0.2, 0), 14, mob.getBbWidth() / 2, 0.03);
            }
            case HOTHOUSE_THREAD -> spin(level, ability);
            case HOTHOUSE_LATCH -> {
                Vec3 way = target == null ? mob.getLookAngle() : target.position().subtract(mob.position());
                heading = way.multiply(1, 0, 1).normalize();
                leap = Leap.to(way.horizontalDistance(), Math.min(way.y, HIGHEST_HOP), ability.speed(), HOP_TICKS);
                hop(level, ability);
            }
            case HOTHOUSE_SHEAR -> shear(level, ability);
            case HOTHOUSE_SCENT -> {
                if (target != null) {
                    Vec3 from = AbilityDriver.muzzle(mob);
                    AbilityMissile.launch(level, mob, ability, from,
                            target.getBoundingBox().getCenter().subtract(from).normalize().scale(ability.speed()));
                }
            }
            default -> throw new IllegalArgumentException(ability.kind() + " does not grow here");
        }
    }

    void sustain(ServerLevel level, Ability ability) {
        elapsed++;
        mob.getNavigation().stop();
        switch (ability.kind()) {
            case HOTHOUSE_CLAMP -> chew(level, ability);
            case HOTHOUSE_SWALLOW -> digest(level, ability);
            case HOTHOUSE_SHELTER -> turnSlowly();
            case HOTHOUSE_THREAD -> hold(level, ability);
            case HOTHOUSE_LATCH -> {
                if (cling == null) {
                    hop(level, ability);
                } else {
                    ride(level, ability);
                }
            }
            default -> {}
        }
    }

    void rest(ServerLevel level) {
        if (victim != null || ward != null || stuck || cling != null) {
            letGo(level);
        } else {
            busy(false);
        }
    }

    void letGo(ServerLevel level) {
        if (victim != null && victim.getVehicle() == mob) {
            victim.stopRiding();
            Vec3 ahead = Vec3.directionFromRotation(0, mob.getYHeadRot());
            victim.teleportTo(mob.getX(), mob.getY() + 0.1, mob.getZ());
            RuinActs.fling(victim, ahead.scale(SPIT).add(0, SPIT_UP, 0));
            mob.playSound(SoundEvents.LLAMA_SPIT, 1.5F, 0.5F);
        }
        if (cling != null) {
            mob.setDeltaMovement(Vec3.ZERO);
            if (victim != null) {
                mob.setPos(victim.position());
            }
        }
        if (strand != null) {
            strand.discard();
        }
        victim = null;
        ward = null;
        strand = null;
        cling = null;
        stuck = false;
        busy(false);
    }

    double share(DamageSource source, Optional<AbilityKind> act) {
        if (stuck) {
            return STUCK_SHARE;
        }
        if (act.filter(AbilityKind.HOTHOUSE_SHELTER::equals).isEmpty() || source.getSourcePosition() == null) {
            return 1;
        }
        Vec3 way = source.getSourcePosition().subtract(mob.position()).multiply(1, 0, 1).normalize();
        return Cap.share(way.dot(Vec3.directionFromRotation(0, mob.getYHeadRot())));
    }

    void breakOpen(ServerLevel level, Ability ability) {
        if (ability.kind() == AbilityKind.HOTHOUSE_SWALLOW) {
            AbilityStrikes.particles(level, ability, mob.getEyePosition(), 30, 0.5, 0.1);
            letGo(level);
            AbilityStrikes.daze(mob, ability.specials().stun());
        }
    }

    boolean ridesOn(LivingEntity crawler) {
        return cling != null && victim == crawler;
    }

    void shake() {
        cling.jump();
    }

    private boolean isAhead(LivingEntity foe, double reach, double arc) {
        Vec3 way = foe.position().subtract(mob.position());
        return mob.getBoundingBox().inflate(reach, 0.8, reach).intersects(foe.getBoundingBox())
                && way.multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, mob.getYHeadRot())) >= arc
                && mob.getSensing().hasLineOfSight(foe);
    }

    private Optional<LivingEntity> caught(ServerLevel level, double reach) {
        return AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(reach, 0.8, reach)).stream()
                .filter(foe -> isAhead(foe, reach, JAWS_ARC)).min(Comparator.comparingDouble(mob::distanceToSqr));
    }

    private void bite(ServerLevel level, Ability ability) {
        bite(level, ability, level.damageSources().mobAttack(mob));
    }

    private void bite(ServerLevel level, Ability ability, DamageSource source) {
        AbilityStrikes.hurt(level, mob, victim, source, ability, ability.damage());
        AbilityStrikes.particles(level, ability, victim.getBoundingBox().getCenter(), 8, 0.25, 0.05);
    }

    private void clamp(ServerLevel level, Ability ability) {
        victim = caught(level, ability.maxRange()).orElse(null);
        stuck = victim == null;
        if (stuck) {
            Vec3 ahead = mob.position().add(Vec3.directionFromRotation(0, mob.getYHeadRot()).scale(mob.getBbWidth()));
            AbilityStrikes.particles(level, ability, ahead.add(0, 0.2, 0), 12, 0.3, 0.05);
        } else {
            bite(level, ability);
        }
    }

    private void chew(ServerLevel level, Ability ability) {
        if (stuck) {
            if (elapsed % CHEWS_EVERY == 0) {
                Vec3 head = mob.getEyePosition();
                level.sendParticles(ParticleTypes.CRIT, head.x, head.y, head.z, 5, 0.3, 0.2, 0.3, 0.1);
            }
            return;
        }
        if (elapsed % CHEWS_EVERY == 0 && victim != null) {
            if (victim.isAlive() && isAhead(victim, ability.maxRange(), JAWS_ARC)) {
                bite(level, ability);
            }
            if (elapsed >= CHEWS * CHEWS_EVERY) {
                finish.run();
            }
        }
    }

    private void swallow(ServerLevel level, Ability ability) {
        victim = caught(level, ability.maxRange()).filter(foe -> !foe.isPassenger() && foe.getVehicle() == null).orElse(null);
        if (victim == null || !victim.startRiding(mob, true, true)) {
            victim = null;
            finish.run();
            return;
        }
        tell(victim, "message.crawlmode.hothouse.swallowed");
        mob.playSound(SoundEvents.GENERIC_EAT.value(), 2, 0.5F);
    }

    private void digest(ServerLevel level, Ability ability) {
        if (victim == null || victim.getVehicle() != mob || !victim.isAlive()) {
            finish.run();
        } else if (elapsed % GULPS_EVERY == 0) {
            bite(level, ability);
        }
    }

    private LivingEntity neediest(Ability ability) {
        return Stream.concat(Stream.of(mob), alliesWithin(ability.maxRange()))
                .min(Comparator.comparingDouble(ally -> ally.getHealth() / ally.getMaxHealth())).orElse(mob);
    }

    private Stream<Mob> alliesWithin(double radius) {
        return mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(radius),
                ally -> ally != mob && ally.isAlive() && Allegiance.sameFaction(mob, ally) && mob.getSensing().hasLineOfSight(ally)).stream();
    }

    private void turnSlowly() {
        LivingEntity target = mob.getTarget();
        if (target != null) {
            mob.lookAt(target, 3, 10);
            mob.yBodyRot = mob.getYRot();
            mob.yHeadRot = mob.getYRot();
        }
    }

    private void spin(ServerLevel level, Ability ability) {
        ward = alliesWithin(ability.radius()).max(Comparator.comparingDouble(LivingEntity::getMaxHealth)).orElse(null);
        if (ward == null) {
            finish.run();
        } else {
            strand = AbilityMissile.tie(level, mob, ability, ward);
        }
    }

    private void hold(ServerLevel level, Ability ability) {
        if (ward == null || !ward.isAlive() || ward.distanceTo(mob) > ability.radius() * 1.5) {
            finish.run();
            return;
        }
        AbilityStrikes.applyEffects(mob, ward, ability);
        Thread thread = new Thread(mob.getX(), mob.getZ(), ward.getX(), ward.getZ());
        Optional<LivingEntity> cutter = AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().minmax(ward.getBoundingBox())).stream()
                .filter(foe -> thread.isCutBy(foe.getX(), foe.getZ())).findFirst();
        if (cutter.isPresent()) {
            ability.effects().forEach(effect -> AbilityStrikes.effect(effect).ifPresent(ward::removeEffect));
            AbilityStrikes.particles(level, ability, cutter.get().getBoundingBox().getCenter(), 24, 0.4, 0.1);
            mob.playSound(SoundEvents.SHEEP_SHEAR, 2, 0.7F);
            finish.run();
            stunFor(STUNNED_TICKS);
        }
    }

    private void stunFor(int ticks) {
        CreatureCombat.hush(mob, ticks);
        AbilityStrikes.daze(mob, ticks);
    }

    private void hop(ServerLevel level, Ability ability) {
        if (elapsed >= leap.ticks()) {
            finish.run();
            return;
        }
        mob.setDeltaMovement(heading.x * leap.forward(), leap.riseAt(elapsed), heading.z * leap.forward());
        mob.resetFallDistance();
        for (LivingEntity foe : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(LATCH_REACH))) {
            victim = foe;
            bite(level, ability);
            if (isRidden(level, foe)) {
                victim = null;
                finish.run();
            } else {
                cling = new Cling(ability.specials().lasts());
                tell(foe, "message.crawlmode.hothouse.latched");
            }
            return;
        }
    }

    private boolean isRidden(ServerLevel level, LivingEntity foe) {
        return level.getEntitiesOfClass(Mob.class, foe.getBoundingBox().inflate(2),
                other -> other != mob && CreatureCombat.ridesOn(other, foe)).stream().findAny().isPresent();
    }

    private void ride(ServerLevel level, Ability ability) {
        cling.tick();
        boolean follows = !(mob instanceof CrawlCreature creature) || creature.mayChase(victim.position());
        if (!cling.holds() || !victim.isAlive() || victim.level() != level || victim.isInWater() || victim.isSpectator() || !follows) {
            boolean shaken = cling.isShakenOff() || victim.isInWater();
            finish.run();
            if (shaken) {
                mob.playSound(SoundEvents.SHULKER_BULLET_HURT, 1, 0.8F);
                stunFor(STUNNED_TICKS);
            }
            return;
        }
        Vec3 behind = Vec3.directionFromRotation(0, victim.getYRot()).scale(-ON_THE_BACK);
        Vec3 at = victim.position().add(behind.x, victim.getBbHeight() * UP_THE_BACK, behind.z);
        mob.snapTo(at.x, at.y, at.z, victim.getYRot(), 0);
        mob.yBodyRot = victim.getYRot();
        mob.yHeadRot = victim.getYRot();
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        if (cling.bites()) {
            bite(level, ability, level.damageSources().source(CLINGING, mob));
        }
    }

    private void shear(ServerLevel level, Ability ability) {
        Vec3 front = Vec3.directionFromRotation(0, mob.getYHeadRot());
        List<LivingEntity> foes = AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.maxRange(), 1, ability.maxRange()));
        for (LivingEntity foe : foes) {
            Vec3 way = foe.position().subtract(mob.position()).multiply(1, 0, 1);
            if (Shears.cut(way.length(), way.normalize().dot(front), ability.maxRange()) && mob.getSensing().hasLineOfSight(foe)) {
                AbilityStrikes.hurt(level, mob, foe, level.damageSources().mobAttack(mob), ability, ability.damage());
            }
        }
        for (int i = 0; i <= BLADE_PARTICLES; i++) {
            Vec3 at = front.yRot((float) Math.toRadians(80 - 160.0 * i / BLADE_PARTICLES)).scale(ability.maxRange() * 0.75);
            AbilityStrikes.particles(level, ability, mob.position().add(at.x, 1.1, at.z), 1, 0.05, 0);
        }
    }

    private static void tell(LivingEntity who, String key) {
        if (who instanceof ServerPlayer crawler) {
            crawler.sendOverlayMessage(Component.translatable(key));
        }
    }
}
