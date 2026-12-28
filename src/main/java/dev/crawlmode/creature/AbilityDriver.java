package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.AbilityRoutine;
import dev.crawlmode.engine.faction.AbilityStep;
import dev.crawlmode.engine.faction.Surroundings;
import dev.crawlmode.engine.faction.Throw;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

final class AbilityDriver implements Surroundings {
    private static final double RAM_REACH = 0.4;
    private static final double RAM_PUSH = 1.3;
    private static final double SLAM_PUSH = 0.7;
    private static final int JET_PARTICLES_EVERY = 2;
    private static final int WINDUP_PARTICLES_EVERY = 3;

    private final Mob mob;
    private final AbilityRoutine routine;
    private final RuinActs ruinActs;
    private final ArcadeActs arcadeActs;
    private final RailActs railActs;
    private final BacklotActs backlotActs;
    private final ColdActs coldActs;
    private final Set<UUID> rammed = new HashSet<>();
    private final Maneuvers maneuvers;
    private final Hatchery hatchery;
    private final GardenActs gardenActs;
    private final FinaleActs finaleActs;
    private Vec3 heading = Vec3.ZERO;

    AbilityDriver(Mob mob, List<Ability> abilities, Hatchery hatchery) {
        this.mob = mob;
        this.ruinActs = new RuinActs(mob);
        this.gardenActs = new GardenActs(mob, this::cutShort);
        this.finaleActs = new FinaleActs(mob);
        this.arcadeActs = new ArcadeActs(mob);
        this.railActs = new RailActs(mob);
        this.backlotActs = new BacklotActs(mob);
        this.coldActs = new ColdActs(mob);
        this.maneuvers = new Maneuvers(mob);
        this.hatchery = hatchery;
        this.routine = new AbilityRoutine(abilities, mob.getRandom()::nextInt, ability -> Allegiance.timesUsed(mob, ability));
    }

    void tick(ServerLevel level) {
        carryOut(level, routine.tick(this));
    }

    void stepDown(double floor, Supplier<Optional<Vec3>> clear) {
        maneuvers.stepDown(floor, clear);
    }

    void press(double damage) {
        coldActs.struckMeanwhile();
        Optional<Ability> pressed = routine.current();
        if (routine.press(damage) && mob.level() instanceof ServerLevel level) {
            mob.playSound(SoundEvents.SHIELD_BREAK.value(), 1, 0.7F);
            pressed.ifPresent(ability -> gardenActs.breakOpen(level, ability));
            backlotActs.letGo(level);
        }
    }

    void hush(int ticks) {
        routine.hush(ticks);
    }

    private void cutShort() {
        routine.interrupt();
        if (mob.level() instanceof ServerLevel level) {
            letGo(level);
        }
    }

    private Optional<AbilityKind> doing() {
        return routine.isWindingUp() ? Optional.empty() : routine.current().map(Ability::kind);
    }

    boolean wardsOff(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (gardenActs.share(source, doing()) == 0 || finaleActs.parries(source));
    }

    double admit(DamageSource source, double damage) {
        return damage * gardenActs.share(source, doing()) * finaleActs.share(source) * BacklotActs.share(doing());
    }

    boolean ridesOn(LivingEntity crawler) {
        return gardenActs.ridesOn(crawler);
    }

    void shake() {
        gardenActs.shake();
    }

    void letGo(ServerLevel level) {
        finaleActs.rest();
        backlotActs.letGo(level);
        gardenActs.letGo(level);
    }

    void carryOut(ServerLevel level, AbilityStep step) {
        switch (step) {
            case AbilityStep.Rest() -> {
                gardenActs.rest(level);
                finaleActs.rest();
                backlotActs.letGo(level);
                if (mob instanceof CrawlCreature creature) {
                    creature.showRest();
                }
            }
            case AbilityStep.WindUp(Ability ability, boolean first) -> windUp(level, ability, first);
            case AbilityStep.Strike(Ability ability) -> strike(level, ability);
            case AbilityStep.Sustain(Ability ability) -> sustain(level, ability);
        }
    }

    private void windUp(ServerLevel level, Ability ability, boolean first) {
        mob.getNavigation().stop();
        faceTarget();
        if (first) {
            Allegiance.countUse(mob, ability);
            if (mob instanceof CrawlCreature creature) {
                creature.showWindup(ability.kind(), ability.windup());
            }
            if (soundsBeforeStrike(ability)) {
                playSound(ability);
            }
        }
        arcadeActs.windUp(level, ability, first);
        railActs.windUp(level, ability, first);
        backlotActs.windUp(level, ability, first);
        coldActs.windUp(level, ability, first);
        if (mob.tickCount % WINDUP_PARTICLES_EVERY == 0) {
            AbilityStrikes.particles(level, ability, mob.getEyePosition(), 2, mob.getBbWidth() / 3, 0.02);
        }
    }

    private static boolean soundsBeforeStrike(Ability ability) {
        return switch (ability.kind()) {
            case CHARGE, DETONATE, LOB, FADE, POUNCE, ERUPT, WHIRL, HEAL, RALLY, HATCH, BROOD, LEAP, DIVE, PUDDLE,
                    RAIL_PENALTY, RAIL_HALT, RAIL_REGROUP, RAIL_BURROW, RAIL_SINKHOLE, RAIL_TRAP, RAIL_GUARD, RAIL_WIRE,
                    DRAG, GUARD, CONDUCT, LURE,
                    HOTHOUSE_CLAMP, HOTHOUSE_SWALLOW, HOTHOUSE_SHELTER, HOTHOUSE_LATCH, HOTHOUSE_SHEAR,
                    FINALE_RIPOSTE, FINALE_WALTZ, FINALE_SECOND_MASK, FINALE_BLAZE_TRAIL,
                    FINALE_BURNING_GLASS, FINALE_HOT_POTATO, FINALE_STUDIED, FINALE_TOWEL,
                    BACKLOT_SWING, BACKLOT_SQUIBS, BACKLOT_ENCORE, BACKLOT_POSE, BACKLOT_FITTING, BACKLOT_LIMELIGHT,
                    COLD_CARVE, COLD_PRESERVE, COLD_FRAGILE, COLD_DELIVERY, COLD_MUSH -> true;
            case SHOOT, SLAM, JET, SCATTER, GRASP, TOSS, RIPPLE, VOLLEY, SWARM, LASSO, TOPPLE, OVERLOAD, RAMPAGE, CLUTCH, HOWL, IMPALE, DECOYS, ROCKFALL, LAST_LIGHT,
                    RAIL_EXPRESS, RAIL_BREACH, RAIL_TURNTABLE,
                    BUBBLE, CLAMP, BOUNCE, CRESCENDO, SWEEP, CAROM, BREAKER,
                    HOTHOUSE_NECTAR, HOTHOUSE_THREAD, HOTHOUSE_SCENT, HOTHOUSE_RUNNERS, HOTHOUSE_INHALE, HOTHOUSE_BELL_JAR,
                    FINALE_CHAIRS, FINALE_POWDER_TRAIL, FINALE_GREATEST_HITS,
                    BACKLOT_SCALES, BACKLOT_FLASH, BACKLOT_CONTINUITY, BACKLOT_FACADE, BACKLOT_STAND_IN, BACKLOT_SHOT_LIST,
                    COLD_BOOMERANG, COLD_SNOWBALL, COLD_CHOPPING_BOARD, COLD_MISDELIVERY, COLD_AVALANCHE -> false;
            case SPOTLESS, PRIVATE_VIEW -> false;
            case PRESS, POLARITY -> false;
            case REAPING, HIGH_WATER -> false;
            case BAGGAGE_CLAIM, FOUR_BEATS -> false;
            case TURNOVER, DEAD_END -> false;
            case CROSSHAIR, EIGHT_ARMS -> false;
            case STATUE_GARDEN, TILT -> false;
            case BACKLOT_RECAST, BACKLOT_ARC_WEB -> false;
            case FINALE_PANNED, FINALE_COUNTERWEIGHTS -> false;
        };
    }

    private void strike(ServerLevel level, Ability ability) {
        if (mob instanceof CrawlCreature creature) {
            creature.showStrike(ability.kind(), Math.max(1, ability.active()));
        }
        if (!soundsBeforeStrike(ability)) {
            playSound(ability);
        }
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case SHOOT, SWARM, LASSO -> {
                if (target != null) {
                    Vec3 from = muzzle();
                    Vec3 aim = target.getBoundingBox().getCenter().subtract(from).normalize();
                    AbilityMissile.launch(level, mob, ability, from, aim.scale(ability.speed()));
                }
            }
            case LOB, PUDDLE -> {
                if (target != null) {
                    lob(level, ability, target);
                }
            }
            case VOLLEY -> {
                if (target != null) {
                    volley(level, ability, target);
                }
            }
            case LEAP, DIVE -> maneuvers.strike(level, ability);
            case HATCH -> hatchery.hatch(level, mob, ability);
            case BROOD -> hatchery.brood(level, mob, ability);
            case CHARGE -> {
                rammed.clear();
                heading = target == null ? mob.getLookAngle() : target.position().subtract(mob.position());
                heading = heading.multiply(1, 0, 1).normalize();
                sustain(level, ability);
            }
            case SLAM -> slam(level, ability);
            case JET -> sustain(level, ability);
            case DETONATE -> {
                AbilityStrikes.blast(level, mob, mob, mob.position().add(0, mob.getBbHeight() / 2, 0), ability);
                mob.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
                mob.discard();
            }
            case FADE, SCATTER, GRASP, POUNCE, TOSS, ERUPT, WHIRL, RIPPLE -> ruinActs.strike(level, ability);
            case HOTHOUSE_CLAMP, HOTHOUSE_SWALLOW, HOTHOUSE_NECTAR, HOTHOUSE_SHELTER, HOTHOUSE_THREAD, HOTHOUSE_LATCH, HOTHOUSE_SHEAR, HOTHOUSE_SCENT -> gardenActs.strike(level, ability);
            case BUBBLE, DRAG, GUARD, CLAMP, BOUNCE, CONDUCT, LURE, CRESCENDO -> arcadeActs.strike(level, ability);
            case FINALE_RIPOSTE, FINALE_WALTZ, FINALE_SECOND_MASK, FINALE_BLAZE_TRAIL,
                    FINALE_BURNING_GLASS, FINALE_HOT_POTATO, FINALE_STUDIED, FINALE_TOWEL ->
                    finaleActs.strike(level, ability);
            case COLD_BOOMERANG, COLD_CARVE, COLD_PRESERVE, COLD_FRAGILE, COLD_DELIVERY, COLD_SNOWBALL, COLD_MUSH -> coldActs.strike(level, ability);
            case RAIL_PENALTY, RAIL_HALT, RAIL_REGROUP, RAIL_BURROW, RAIL_SINKHOLE, RAIL_TRAP, RAIL_GUARD, RAIL_WIRE -> railActs.strike(level, ability);
            case BACKLOT_SWING, BACKLOT_SQUIBS, BACKLOT_ENCORE, BACKLOT_POSE, BACKLOT_SCALES, BACKLOT_FITTING, BACKLOT_LIMELIGHT, BACKLOT_FLASH,
                    BACKLOT_CONTINUITY -> backlotActs.strike(level, ability);
            case TOPPLE, OVERLOAD, RAMPAGE, CLUTCH, HOWL, IMPALE, DECOYS, ROCKFALL, LAST_LIGHT, RAIL_EXPRESS, RAIL_BREACH, RAIL_TURNTABLE,
                    SWEEP, CAROM, BREAKER,
                    HOTHOUSE_RUNNERS, HOTHOUSE_INHALE, HOTHOUSE_BELL_JAR,
                    FINALE_CHAIRS, FINALE_POWDER_TRAIL, FINALE_GREATEST_HITS,
                    BACKLOT_FACADE, BACKLOT_STAND_IN, BACKLOT_SHOT_LIST,
                    COLD_CHOPPING_BOARD, COLD_MISDELIVERY, COLD_AVALANCHE ->
                    throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case SPOTLESS, PRIVATE_VIEW -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case PRESS, POLARITY -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case REAPING, HIGH_WATER -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case BAGGAGE_CLAIM, FOUR_BEATS -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case TURNOVER, DEAD_END -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case CROSSHAIR, EIGHT_ARMS -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case STATUE_GARDEN, TILT -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case BACKLOT_RECAST, BACKLOT_ARC_WEB -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case FINALE_PANNED, FINALE_COUNTERWEIGHTS -> throw new IllegalArgumentException(ability.id() + " belongs to a Boss");
            case HEAL -> allies(ability.radius(), true).forEach(ally -> AbilityStrikes.applyEffects(mob, ally, ability));
            case RALLY -> allies(ability.radius(), false).forEach(ally -> AbilityStrikes.applyEffects(mob, ally, ability));
        }
    }

    private void sustain(ServerLevel level, Ability ability) {
        switch (ability.kind()) {
            case CHARGE -> ram(level, ability);
            case JET -> spray(level, ability);
            case LEAP, DIVE -> maneuvers.sustain(level, ability);
            case FADE, SCATTER, GRASP, POUNCE, TOSS, ERUPT, WHIRL, RIPPLE -> ruinActs.sustain(level, ability);
            case HOTHOUSE_CLAMP, HOTHOUSE_SWALLOW, HOTHOUSE_NECTAR, HOTHOUSE_SHELTER, HOTHOUSE_THREAD, HOTHOUSE_LATCH, HOTHOUSE_SHEAR, HOTHOUSE_SCENT -> gardenActs.sustain(level, ability);
            case BUBBLE, DRAG, GUARD, CLAMP, BOUNCE, CONDUCT, LURE, CRESCENDO -> arcadeActs.sustain(level, ability);
            case FINALE_RIPOSTE, FINALE_WALTZ, FINALE_SECOND_MASK, FINALE_BLAZE_TRAIL,
                    FINALE_BURNING_GLASS, FINALE_HOT_POTATO, FINALE_STUDIED, FINALE_TOWEL ->
                    finaleActs.sustain(level, ability);
            case COLD_BOOMERANG, COLD_CARVE, COLD_PRESERVE, COLD_FRAGILE, COLD_DELIVERY, COLD_SNOWBALL, COLD_MUSH -> coldActs.sustain(level, ability);
            case RAIL_PENALTY, RAIL_HALT, RAIL_REGROUP, RAIL_BURROW, RAIL_GUARD, RAIL_WIRE -> railActs.sustain(level, ability);
            case BACKLOT_SWING, BACKLOT_SQUIBS, BACKLOT_ENCORE, BACKLOT_POSE, BACKLOT_SCALES, BACKLOT_FITTING, BACKLOT_LIMELIGHT, BACKLOT_FLASH,
                    BACKLOT_CONTINUITY -> backlotActs.sustain(level, ability);
            case SHOOT, LOB, SLAM, DETONATE, HEAL, RALLY, HATCH, BROOD, VOLLEY, SWARM, PUDDLE, LASSO,
                    TOPPLE, OVERLOAD, RAMPAGE, CLUTCH, HOWL, IMPALE, DECOYS, ROCKFALL, LAST_LIGHT,
                    RAIL_SINKHOLE, RAIL_TRAP, RAIL_EXPRESS, RAIL_BREACH, RAIL_TURNTABLE, SWEEP, CAROM, BREAKER,
                    HOTHOUSE_RUNNERS, HOTHOUSE_INHALE, HOTHOUSE_BELL_JAR,
                    FINALE_CHAIRS, FINALE_POWDER_TRAIL, FINALE_GREATEST_HITS,
                    BACKLOT_FACADE, BACKLOT_STAND_IN, BACKLOT_SHOT_LIST,
                    COLD_CHOPPING_BOARD, COLD_MISDELIVERY, COLD_AVALANCHE -> {}
            case SPOTLESS, PRIVATE_VIEW -> {}
            case PRESS, POLARITY -> {}
            case REAPING, HIGH_WATER -> {}
            case BAGGAGE_CLAIM, FOUR_BEATS -> {}
            case TURNOVER, DEAD_END -> {}
            case CROSSHAIR, EIGHT_ARMS -> {}
            case STATUE_GARDEN, TILT -> {}
            case BACKLOT_RECAST, BACKLOT_ARC_WEB -> {}
            case FINALE_PANNED, FINALE_COUNTERWEIGHTS -> {}
        }
    }

    private void lob(ServerLevel level, Ability ability, LivingEntity target) {
        Vec3 from = muzzle();
        Vec3 path = target.position().subtract(from);
        Vec3 flat = path.multiply(1, 0, 1);
        Throw thrown = Throw.arc(flat.length(), path.y, ability.speed());
        AbilityMissile.launch(level, mob, ability, from, flat.normalize().scale(thrown.forward()).add(0, thrown.up(), 0));
    }

    private void volley(ServerLevel level, Ability ability, LivingEntity target) {
        Vec3 from = muzzle();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(from).normalize().scale(ability.speed());
        for (double degrees : ability.specials().fan()) {
            AbilityMissile.launch(level, mob, ability, from, aim.yRot((float) Math.toRadians(degrees)));
        }
    }

    private void ram(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(heading.x * ability.speed(), mob.getDeltaMovement().y, heading.z * ability.speed());
        mob.setYRot((float) Math.toDegrees(Math.atan2(-heading.x, heading.z)));
        mob.yBodyRot = mob.getYRot();
        AbilityStrikes.particles(level, ability, mob.position().add(0, 0.2, 0), 2, 0.2, 0.02);
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(RAM_REACH))) {
            if (rammed.add(victim.getUUID())) {
                push(level, ability, victim, ability.damage(), RAM_PUSH);
            }
        }
    }

    private void slam(ServerLevel level, Ability ability) {
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.radius(), 1, ability.radius()))) {
            push(level, ability, victim, ability.damageAt(mob.distanceTo(victim)), SLAM_PUSH);
        }
        AbilityStrikes.particles(level, ability, mob.position().add(0, 0.2, 0), 50, ability.radius() / 2, 0.08);
    }

    private void push(ServerLevel level, Ability ability, LivingEntity victim, double damage, double strength) {
        AbilityStrikes.push(level, mob, ability, victim, damage, strength);
    }

    private void spray(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        faceTarget();
        Vec3 from = mob.position().add(0, mob.getBbHeight() * 0.6, 0);
        LivingEntity target = mob.getTarget();
        Vec3 aim = target == null ? mob.getLookAngle() : target.getBoundingBox().getCenter().subtract(from).normalize();
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.maxRange()))) {
            Vec3 path = victim.getBoundingBox().getCenter().subtract(from);
            if (ability.jetReaches(path.length(), path.normalize().dot(aim)) && mob.getSensing().hasLineOfSight(victim)) {
                AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage());
            }
        }
        if (mob.tickCount % JET_PARTICLES_EVERY == 0) {
            for (int step = 1; step <= ability.maxRange(); step++) {
                AbilityStrikes.particles(level, ability, from.add(aim.scale(step)), 1, 0.1 * step, 0.03);
            }
        }
    }

    private Vec3 muzzle() {
        return muzzle(mob);
    }

    static Vec3 muzzle(Mob mob) {
        Vec3 ahead = Vec3.directionFromRotation(0, mob.getYHeadRot()).scale(mob.getBbWidth() / 2 + 0.2);
        return mob.getEyePosition().add(ahead);
    }

    private void faceTarget() {
        LivingEntity target = mob.getTarget();
        if (target != null) {
            mob.lookAt(target, 30, 30);
            mob.getLookControl().setLookAt(target, 30, 30);
        }
    }

    void playSound(Ability ability) {
        BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(ability.sound()))
                .ifPresent(sound -> mob.playSound(sound, 1.0F, mob.getVoicePitch()));
    }

    private List<Mob> allies(double radius, boolean onlyWounded) {
        return mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(radius),
                ally -> ally != mob && ally.isAlive() && Allegiance.sameFaction(mob, ally)
                        && (!onlyWounded || ally.getHealth() < ally.getMaxHealth()));
    }

    @Override
    public boolean hasTarget() {
        return mob.getTarget() != null && mob.getTarget().isAlive();
    }

    @Override
    public boolean seesTarget() {
        return hasTarget() && mob.getSensing().hasLineOfSight(mob.getTarget());
    }

    @Override
    public double targetDistance() {
        return hasTarget() ? mob.distanceTo(mob.getTarget()) : Double.MAX_VALUE;
    }

    @Override
    public double healthShare() {
        return mob.getHealth() / mob.getMaxHealth();
    }

    @Override
    public boolean allyWithin(double radius, boolean onlyWounded) {
        return !allies(radius, onlyWounded).isEmpty();
    }
}
