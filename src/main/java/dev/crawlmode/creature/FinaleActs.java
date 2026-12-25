package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.Facing;
import dev.crawlmode.engine.finale.HotLight;
import dev.crawlmode.engine.finale.Riposte;
import dev.crawlmode.engine.finale.Studied;
import dev.crawlmode.engine.finale.Waltz;
import dev.crawlmode.engine.space.Vector;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class FinaleActs {
    private static final TagKey<DamageType> SPELL =
            TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "spell"));
    private static final double UNARMED = 1.4;
    private static final double BLADE_HALF_WIDTH = 0.7;
    private static final double LUNGE_SPEED = 0.8;
    private static final double THRUST_PUSH = 0.5;
    private static final double FLOOR_BESIDE = 1.5;
    private static final double DEEPEST_FLOOR = 4;
    private static final int TRAIL_EVERY = 2;
    private static final double LIGHT_STARTS_SHORT = 3;
    private static final int LIGHT_PARTICLES_EVERY = 4;
    private static final double PILLAR = 3;
    private static final int YANKS = 14;
    private static final double YANK_STOPS = 1.6;
    private static final double YANK_SPEED = 0.55;
    private static final int MENDS_EVERY = 10;
    private static final double READ_SIZE = 0.8;
    private static final String READS = "read_";

    private final Mob mob;
    private int elapsed;
    private Vec3 heading = Vec3.ZERO;
    private Riposte riposte;
    private Waltz waltz;
    private Vec3 light = Vec3.ZERO;
    private HotLight heat;
    private GroundMark mark;
    private Studied studied;
    private Studied.Style lastStyle = Studied.Style.BLADE;
    private FinaleProp notes;
    private ReturningDisc disc;
    private Mob protege;
    private AbilityMissile towel;

    FinaleActs(Mob mob) {
        this.mob = mob;
    }

    void strike(ServerLevel level, Ability ability) {
        rest();
        elapsed = 0;
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case FINALE_RIPOSTE -> {
                riposte = new Riposte(ability.active());
                heading = Vec3.ZERO;
            }
            case FINALE_WALTZ -> {
                Vec3 way = target == null ? mob.getLookAngle() : target.position().subtract(mob.position());
                waltz = new Waltz(way.x, way.z, ability.radius() + FLOOR_BESIDE, mob.getRandom().nextBoolean());
                mark = GroundMark.circle(level, GroundMark.Form.REFUGE, danceFloor(level, 0), ability.radius(), ability.active());
                dance(level, ability);
            }
            case FINALE_SECOND_MASK -> bareFaced(level, ability).ifPresent(ally -> SecondMask.give(level, ally, ability.specials().lasts()));
            case FINALE_BLAZE_TRAIL -> {
                heading = towards(target);
                blaze(level, ability);
            }
            case FINALE_SPOTLIGHT -> {
                Vec3 at = target == null ? mob.position() : target.position();
                Vec3 aside = mob.position().subtract(at).multiply(1, 0, 1).normalize().scale(LIGHT_STARTS_SHORT);
                light = at.add(aside);
                heat = new HotLight();
                mark = GroundMark.circle(level, GroundMark.Form.SPOT, light, ability.radius(), ability.active());
            }
            case FINALE_HOT_POTATO -> {
                if (target != null && mob.hasLineOfSight(target)) {
                    LitCandle.handTo(level, mob, ability, target);
                }
            }
            case FINALE_RETURN -> {
                if (target != null) {
                    disc = ReturningDisc.cast(level, mob, ability, target);
                }
            }
            case FINALE_STUDIED -> {
                studied = new Studied(lastStyle);
                notes = FinaleProp.bring(level, noteOf(lastStyle), READ_SIZE, FinaleProp.above(mob), (stage, prop) -> {
                    prop.setPos(FinaleProp.above(mob));
                    return studied != null && mob.isAlive();
                });
            }
            case FINALE_TOWEL -> {
                protege = weakest(level, ability).orElse(null);
                if (protege != null) {
                    towel = AbilityMissile.tie(level, mob, ability, protege);
                }
            }
            default -> throw new IllegalArgumentException(ability.kind() + " is not in this show");
        }
    }

    void sustain(ServerLevel level, Ability ability) {
        elapsed++;
        switch (ability.kind()) {
            case FINALE_RIPOSTE -> duel(level, ability);
            case FINALE_WALTZ -> dance(level, ability);
            case FINALE_BLAZE_TRAIL -> blaze(level, ability);
            case FINALE_SPOTLIGHT -> shine(level, ability);
            case FINALE_TOWEL -> mend(level, ability);
            default -> {}
        }
    }

    void rest() {
        riposte = null;
        waltz = null;
        heat = null;
        studied = null;
        protege = null;
        if (mark != null) {
            mark.discard();
            mark = null;
        }
        if (towel != null) {
            towel.discard();
            towel = null;
        }
        if (notes != null) {
            notes.discard();
            notes = null;
        }
    }

    boolean parries(DamageSource source) {
        if (riposte == null || !(source.getDirectEntity() instanceof LivingEntity striker) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !Facing.shields(mob.getYRot(), striker.getX() - mob.getX(), striker.getZ() - mob.getZ()) || !riposte.parry()) {
            return false;
        }
        mob.playSound(SoundEvents.TRIDENT_HIT_GROUND, 1.2F, 1.6F);
        mob.setTarget(striker);
        return true;
    }

    double share(DamageSource source) {
        double share = riposte == null ? 1 : riposte.admits();
        if (disc != null && disc.isFlying()) {
            share *= UNARMED;
        }
        Optional<Studied.Style> style = styleOf(source);
        if (style.isEmpty()) {
            return share;
        }
        lastStyle = style.get();
        if (studied == null) {
            return share;
        }
        share *= studied.admits(lastStyle);
        if (studied.known() == lastStyle) {
            mob.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 1.3F);
        } else {
            studied.learn(lastStyle);
            notes.look(noteOf(lastStyle));
            mob.playSound(SoundEvents.UI_LOOM_SELECT_PATTERN, 1.5F, 1);
        }
        return share;
    }

    private static String noteOf(Studied.Style style) {
        return READS + style.name().toLowerCase(Locale.ROOT);
    }

    private static Optional<Studied.Style> styleOf(DamageSource source) {
        if (source.getEntity() == null) {
            return Optional.empty();
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return Optional.of(Studied.Style.BLAST);
        }
        if (source.is(SPELL)) {
            return Optional.of(Studied.Style.SPELL);
        }
        return Optional.of(source.getDirectEntity() == source.getEntity() ? Studied.Style.BLADE : Studied.Style.SHOT);
    }

    private Vec3 towards(LivingEntity target) {
        Vec3 way = target == null ? mob.getLookAngle() : target.position().subtract(mob.position());
        return way.multiply(1, 0, 1).normalize();
    }

    private void stand() {
        mob.getNavigation().stop();
        if (mob.getTarget() != null) {
            BossDriver.turn(mob, mob.getTarget().position());
        }
    }

    private Stream<LivingEntity> inSight(ServerLevel level, double reach) {
        return AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(reach)).stream()
                .filter(foe -> mob.distanceTo(foe) <= reach && mob.hasLineOfSight(foe));
    }

    private void duel(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        riposte.tick();
        if (riposte.stance() == Riposte.Stance.GUARD) {
            stand();
            return;
        }
        if (heading == Vec3.ZERO) {
            heading = towards(mob.getTarget());
            show(ability, true);
            mob.playSound(SoundEvents.TRIDENT_THROW.value(), 0.8F, 1.7F);
        }
        if (riposte.thrusts()) {
            thrust(level, ability);
        } else if (riposte.stance() == Riposte.Stance.OPEN && elapsed % LIGHT_PARTICLES_EVERY == 0) {
            level.sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getEyeY() + 0.4, mob.getZ(), 2, 0.3, 0.1, 0.3, 0.02);
        }
    }

    private void show(Ability ability, boolean drawsBack) {
        if (mob instanceof CrawlCreature creature) {
            if (drawsBack) {
                creature.showWindup(ability.kind(), Riposte.LUNGE);
            } else {
                creature.showRest();
            }
        }
    }

    private void thrust(ServerLevel level, Ability ability) {
        show(ability, false);
        mob.setDeltaMovement(heading.scale(LUNGE_SPEED).add(0, mob.getDeltaMovement().y, 0));
        for (LivingEntity victim : inSight(level, ability.maxRange()).toList()) {
            Vec3 way = victim.position().subtract(mob.position()).multiply(1, 0, 1);
            double ahead = way.dot(heading);
            if (ahead > 0 && way.subtract(heading.scale(ahead)).length() <= BLADE_HALF_WIDTH) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), THRUST_PUSH);
            }
        }
        for (double ahead = 1; ahead <= ability.maxRange(); ahead += 0.5) {
            AbilityStrikes.particles(level, ability, mob.position().add(heading.scale(ahead)).add(0, 1.1, 0), 1, 0.05, 0.01);
        }
        mob.playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1, 1.4F);
    }

    private Vec3 danceFloor(ServerLevel level, int tick) {
        Vector step = waltz.floor(tick);
        return AbilityStrikes.groundBelow(level, mob, mob.position().add(step.x(), 0.8, step.z()), DEEPEST_FLOOR);
    }

    private void dance(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        Vec3 floor = danceFloor(level, elapsed);
        mark.setPos(floor);
        if (Waltz.isBeat(elapsed)) {
            boolean one = elapsed % Waltz.BAR == 0;
            mob.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 1.6F, one ? 0.7F : 1.05F);
        }
        AABB room = new AABB(floor, floor).inflate(0.3, 0, 0.3).setMaxY(floor.y + 1.8).move(0, 0.1, 0);
        if (!Waltz.isLastOfTheBar(elapsed) || !level.noCollision(room)) {
            return;
        }
        for (LivingEntity victim : inSight(level, ability.maxRange()).toList()) {
            double off = victim.position().subtract(floor).horizontalDistance();
            if (Waltz.isOutOfStep(mob.distanceTo(victim), off - victim.getBbWidth() / 2, ability.maxRange(), ability.radius())) {
                AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage());
                AbilityStrikes.particles(level, ability, victim.getBoundingBox().getCenter(), 14, 0.4, 0.1);
            }
        }
        mob.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.8F);
        AbilityStrikes.particles(level, ability, mob.position().add(0, 1, 0), 40, ability.maxRange() / 3, 0.1);
    }

    private Optional<Mob> bareFaced(ServerLevel level, Ability ability) {
        return allies(level, ability).filter(ally -> !SecondMask.isWornBy(level, ally))
                .min(Comparator.comparingDouble(ally -> mob.getTarget() == null ? 0 : ally.distanceTo(mob.getTarget())));
    }

    private Optional<Mob> weakest(ServerLevel level, Ability ability) {
        return allies(level, ability).filter(ally -> ally.getHealth() < ally.getMaxHealth() && mob.hasLineOfSight(ally))
                .min(Comparator.comparingDouble(ally -> ally.getHealth() / ally.getMaxHealth()));
    }

    private Stream<Mob> allies(ServerLevel level, Ability ability) {
        List<Mob> found = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(ability.radius()),
                ally -> ally != mob && ally.isAlive() && Allegiance.sameFaction(mob, ally));
        return found.stream();
    }

    private void blaze(ServerLevel level, Ability ability) {
        mob.getNavigation().stop();
        mob.setDeltaMovement(heading.x * ability.speed(), mob.getDeltaMovement().y, heading.z * ability.speed());
        BossDriver.turn(mob, mob.position().add(heading));
        if (elapsed % TRAIL_EVERY == 0) {
            AbilityPuddle.spill(level, mob, ability, mob.position());
        }
    }

    private void shine(ServerLevel level, Ability ability) {
        LivingEntity target = mob.getTarget();
        if (target != null) {
            Vector next = HotLight.follow(new Vector(light.x, 0, light.z), new Vector(target.getX(), 0, target.getZ()), ability.speed());
            light = AbilityStrikes.groundBelow(level, mob, new Vec3(next.x(), target.getY() + 0.8, next.z()), DEEPEST_FLOOR);
        }
        mark.setPos(light);
        List<LivingEntity> lit = AbilityStrikes.foesIn(level, mob, new AABB(light, light).inflate(ability.radius(), 0, ability.radius()).expandTowards(0, PILLAR, 0))
                .stream().filter(foe -> foe.position().subtract(light).horizontalDistance() <= ability.radius() && mob.hasLineOfSight(foe)).toList();
        boolean flares = heat.shine(!lit.isEmpty());
        mark.heat(heat.heat());
        if (flares) {
            lit.forEach(victim -> AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage()));
            for (double up = 0.2; up < PILLAR; up += 0.4) {
                AbilityStrikes.particles(level, ability, light.add(0, up, 0), 8, ability.radius() / 3, 0.03);
            }
            mob.playSound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.8F);
        } else if (elapsed % LIGHT_PARTICLES_EVERY == 0) {
            Vec3 beam = light.subtract(mob.getEyePosition());
            for (double share = 0.1; share < 1; share += 0.15) {
                Vec3 at = mob.getEyePosition().add(beam.scale(share));
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
            }
        }
    }

    private void mend(ServerLevel level, Ability ability) {
        stand();
        if (protege == null || !protege.isAlive()) {
            rest();
            return;
        }
        Vec3 way = mob.position().subtract(protege.position());
        if (elapsed <= YANKS && way.horizontalDistance() > YANK_STOPS) {
            Vec3 pull = way.multiply(1, 0, 1).normalize().scale(YANK_SPEED);
            protege.setDeltaMovement(pull.x, Math.max(protege.getDeltaMovement().y, 0.1), pull.z);
        } else if (elapsed % MENDS_EVERY == 0) {
            protege.heal((float) ability.damage());
            level.sendParticles(ParticleTypes.HEART, protege.getX(), protege.getEyeY() + 0.5, protege.getZ(), 2, 0.3, 0.2, 0.3, 0);
            mob.playSound(SoundEvents.WOOL_HIT, 1, 1.2F);
        }
    }
}
