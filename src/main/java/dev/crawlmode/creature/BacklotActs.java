package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.Flash;
import dev.crawlmode.engine.backlot.Keyboard;
import dev.crawlmode.engine.backlot.Limelight;
import dev.crawlmode.engine.backlot.Squibs;
import dev.crawlmode.engine.backlot.Swing;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

final class BacklotActs {
    static final String NOTICE = "crawlmode.floor_8.notice.";
    private static final double GROUND_BELOW = 6;
    private static final double POSING_SHARE = 2;
    private static final double SWING_PUSH = 0.9;
    private static final double SPRING_PUSH = 0.6;
    private static final double KEY_HEIGHT = 2;
    private static final int COUNTS_EVERY = 10;
    private static final int MENDS_EVERY = 10;
    private static final double MENDS_SHARE = 0.08;
    private static final double INSIDE = 0.5;
    private static final double ENCORE_SHARE = 0.25;

    private final Mob mob;
    private final Set<UUID> struck = new HashSet<>();
    private final List<GroundMark> marks = new ArrayList<>();
    private final List<Vec3> places = new ArrayList<>();
    private List<Lane> keys = List.of();
    private Vec3 start = Vec3.ZERO;
    private Vec3 way = Vec3.ZERO;
    private Mob patient;
    private LivingEntity star;
    private boolean swinging;
    private int elapsed;

    BacklotActs(Mob mob) {
        this.mob = mob;
    }

    static double share(Optional<AbilityKind> act) {
        return act.filter(AbilityKind.BACKLOT_POSE::equals).isPresent() ? POSING_SHARE : 1;
    }

    void windUp(ServerLevel level, Ability ability, boolean first) {
        if (first) {
            elapsed = 0;
        }
        LivingEntity target = mob.getTarget();
        if (first && target != null) {
            switch (ability.kind()) {
                case BACKLOT_SWING -> chalkTheSwing(level, ability, target);
                case BACKLOT_SQUIBS -> laySquibs(level, ability, target);
                case BACKLOT_SCALES -> {
                    keys = Keyboard.keys(Lane.towards(mob.getX(), mob.getZ(), target.getX(), target.getZ(), ability.maxRange(), ability.radius()),
                            ability.specials().count());
                    showKeys(level, true, ability.windup());
                }
                case BACKLOT_FLASH -> audience(level, ability).forEach(crawler -> tell(crawler, "flash", ChatFormatting.WHITE));
                default -> {}
            }
        }
        if (ability.kind() == AbilityKind.BACKLOT_FLASH && elapsed % COUNTS_EVERY == 0) {
            mob.playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 1.5F, 0.8F + 0.6F * elapsed / ability.windup());
        }
        elapsed++;
    }

    void strike(ServerLevel level, Ability ability) {
        elapsed = 0;
        struck.clear();
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case BACKLOT_SWING -> {
                swinging = true;
                mob.setNoGravity(true);
                busy(true);
            }
            case BACKLOT_ENCORE -> encore(level, ability);
            case BACKLOT_POSE -> {
                busy(true);
                hold(mob, true);
                mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, mob.position(), ability.radius() + mob.getBbWidth() / 2, ability.active()));
            }
            case BACKLOT_SCALES -> {
                play(level, ability, true);
                showKeys(level, false, ability.active());
            }
            case BACKLOT_FITTING -> takeIn(level, ability);
            case BACKLOT_LIMELIGHT -> {
                star = target;
                if (target != null) {
                    mark(GroundMark.circle(level, GroundMark.Form.LIMELIGHT,
                            AbilityStrikes.groundBelow(level, target, target.position(), GROUND_BELOW), ability.radius(), ability.active()));
                }
            }
            case BACKLOT_FLASH -> flash(level, ability);
            case BACKLOT_CONTINUITY -> {
                star = target;
                if (target != null) {
                    Vec3 place = AbilityStrikes.groundBelow(level, target, target.position(), GROUND_BELOW);
                    places.add(place);
                    mark(GroundMark.circle(level, GroundMark.Form.REFUGE, place, ability.radius(), ability.active()));
                    remind(ability, "continuity");
                }
            }
            default -> {}
        }
        sustain(level, ability);
    }

    void sustain(ServerLevel level, Ability ability) {
        boolean last = elapsed == ability.active() - 1;
        switch (ability.kind()) {
            case BACKLOT_SWING -> swing(level, ability);
            case BACKLOT_SQUIBS -> IntStream.range(0, places.size()).filter(squib -> Squibs.goesOff(squib, elapsed)).forEach(squib -> {
                if (RailActs.burst(level, mob, ability, places.get(squib))) {
                    mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.6F);
                }
                level.sendParticles(ParticleTypes.EXPLOSION, places.get(squib).x, places.get(squib).y + 0.5, places.get(squib).z, 1, 0, 0, 0, 0);
            });
            case BACKLOT_POSE -> {
                mob.getNavigation().stop();
                if (last) {
                    spring(level, ability);
                }
            }
            case BACKLOT_SCALES -> {
                if (last) {
                    play(level, ability, false);
                }
            }
            case BACKLOT_FITTING -> mend(level, ability);
            case BACKLOT_LIMELIGHT -> follow(level, ability);
            case BACKLOT_CONTINUITY -> {
                if (last) {
                    checkContinuity(level, ability);
                } else if (elapsed % COUNTS_EVERY == 0) {
                    remind(ability, "continuity");
                }
            }
            default -> {}
        }
        elapsed++;
    }

    void letGo(ServerLevel level) {
        if (swinging) {
            mob.setNoGravity(false);
            mob.setDeltaMovement(Vec3.ZERO);
        }
        if (patient != null) {
            hold(patient, false);
        }
        if (swinging || patient != null || !marks.isEmpty()) {
            hold(mob, false);
            busy(false);
        }
        marks.forEach(GroundMark::discard);
        marks.clear();
        places.clear();
        keys = List.of();
        patient = null;
        star = null;
        swinging = false;
    }

    private void mark(GroundMark mark) {
        marks.add(mark);
    }

    private void busy(boolean busy) {
        if (mob instanceof CrawlCreature creature) {
            creature.keepBusy(busy);
        }
    }

    private static void hold(Mob who, boolean held) {
        if (who instanceof CrawlCreature creature) {
            creature.hold(held);
        }
    }

    private static void tell(ServerPlayer crawler, String what, ChatFormatting colour, Object... with) {
        crawler.sendOverlayMessage(Component.translatable(NOTICE + what, with).withStyle(colour, ChatFormatting.BOLD));
    }

    private void remind(Ability ability, String what) {
        if (star instanceof ServerPlayer crawler) {
            tell(crawler, what, ChatFormatting.GREEN, (ability.active() - elapsed + 19) / 20);
        }
    }

    private List<ServerPlayer> audience(ServerLevel level, Ability ability) {
        return foesInSight(level, ability).stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
    }

    private List<LivingEntity> foesInSight(ServerLevel level, Ability ability) {
        return AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.maxRange())).stream()
                .filter(foe -> mob.distanceTo(foe) <= ability.maxRange() && mob.getSensing().hasLineOfSight(foe)).toList();
    }

    private Vec3 reachTowards(ServerLevel level, LivingEntity target, double length) {
        Vec3 from = mob.position().add(0, 1, 0);
        Vec3 ahead = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        Vec3 end = level.clip(new ClipContext(from, from.add(ahead.scale(length)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getLocation();
        return ahead.scale(Math.max(0, end.subtract(from).length() - mob.getBbWidth() / 2));
    }

    private void chalkTheSwing(ServerLevel level, Ability ability, LivingEntity target) {
        start = mob.position();
        way = reachTowards(level, target, ability.maxRange());
        Vec3 end = start.add(way);
        mark(GroundMark.lane(level, Lane.towards(start.x, start.z, end.x, end.z, way.length(), ability.radius()), start.y, ability.windup() + ability.active()));
    }

    private void swing(ServerLevel level, Ability ability) {
        int tick = elapsed + 1;
        Vec3 wanted = start.add(way.scale(Swing.along(tick, ability.active()))).add(0, Swing.lift(tick, ability.active()), 0);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.move(MoverType.SELF, wanted.subtract(mob.position()));
        if (Swing.turnsBackAt(tick, ability.active())) {
            struck.clear();
            mob.playSound(SoundEvents.LEAD_TIED, 1.4F, 0.6F);
        }
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.radius() - mob.getBbWidth() / 2, 0.4, ability.radius() - mob.getBbWidth() / 2))) {
            if (mob.getSensing().hasLineOfSight(victim) && struck.add(victim.getUUID())) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), SWING_PUSH);
            }
        }
        AbilityStrikes.particles(level, ability, mob.position().add(0, mob.getBbHeight() + 0.4, 0), 2, 0.1, 0.01);
    }

    private void laySquibs(ServerLevel level, Ability ability, LivingEntity target) {
        double length = Squibs.distance(ability.specials().count(), ability.radius());
        Vec3 row = reachTowards(level, target, length);
        for (int squib = 0; squib < ability.specials().count(); squib++) {
            double distance = Squibs.distance(squib, ability.radius());
            if (distance <= row.length()) {
                Vec3 place = AbilityStrikes.groundBelow(level, mob, mob.position().add(row.normalize().scale(distance)).add(0, 1, 0), GROUND_BELOW);
                places.add(place);
                mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, place, ability.radius(), ability.windup() + squib * Squibs.TICKS_APART));
            }
        }
    }

    private void encore(ServerLevel level, Ability ability) {
        for (Mob ally : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(ability.radius()),
                ally -> ally != mob && ally.isAlive() && Allegiance.sameFaction(mob, ally))) {
            if (!(ally instanceof PerformerCreature performer && performer.encore()) && ally.getHealth() < ally.getMaxHealth()) {
                ally.heal((float) (ally.getMaxHealth() * ENCORE_SHARE));
            }
            AbilityStrikes.applyEffects(mob, ally, ability);
            AbilityStrikes.particles(level, ability, ally.getBoundingBox().getCenter(), 8, 0.4, 0.05);
        }
    }

    private void spring(ServerLevel level, Ability ability) {
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.radius(), 1, ability.radius()))) {
            if (mob.getSensing().hasLineOfSight(victim) && mob.distanceTo(victim) <= ability.radius() + mob.getBbWidth() / 2 + victim.getBbWidth() / 3) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), SPRING_PUSH);
            }
        }
        AbilityStrikes.particles(level, ability, mob.getBoundingBox().getCenter(), 60, ability.radius() / 2, 0.15);
        mob.playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.5F, 0.7F);
    }

    private void showKeys(ServerLevel level, boolean white, int ticks) {
        IntStream.range(0, keys.size()).filter(key -> Keyboard.isWhite(key) == white)
                .forEach(key -> mark(GroundMark.lane(level, keys.get(key), mob.getY(), ticks)));
    }

    private void play(ServerLevel level, Ability ability, boolean white) {
        for (LivingEntity victim : foesInSight(level, ability)) {
            boolean onKey = IntStream.range(0, keys.size()).filter(key -> Keyboard.isWhite(key) == white)
                    .anyMatch(key -> keys.get(key).covers(victim.getX(), victim.getZ(), 0));
            if (onKey && Math.abs(victim.getY() - mob.getY()) <= KEY_HEIGHT) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), 0.2);
            }
        }
        for (int key = 0; key < keys.size(); key++) {
            if (Keyboard.isWhite(key) == white) {
                Lane lane = keys.get(key);
                for (double along = 1; along < lane.length(); along += 1.2) {
                    AbilityStrikes.particles(level, ability, new Vec3(lane.x() + lane.towardsX() * along, mob.getY() + 0.3, lane.z() + lane.towardsZ() * along), 1, 0.25, 1);
                }
            }
        }
        for (float pitch : white ? new float[] {0.5F, 0.63F, 0.75F} : new float[] {0.53F, 0.67F, 0.8F}) {
            mob.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2, pitch);
        }
    }

    private void takeIn(ServerLevel level, Ability ability) {
        patient = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(ability.radius()),
                        mate -> mate != mob && mate.isAlive() && mate.getHealth() < mate.getMaxHealth() && Allegiance.sameFaction(mob, mate)
                                && !(mate instanceof StillCreature) && !(mate instanceof CrawlCreature creature && creature.isBoss())
                                && mob.getSensing().hasLineOfSight(mate)).stream()
                .min(Comparator.comparingDouble(mate -> mate.getHealth() / mate.getMaxHealth())).orElse(null);
        if (patient != null) {
            hold(patient, true);
            hold(mob, true);
            AbilityStrikes.particles(level, ability, patient.getBoundingBox().getCenter(), 20, 0.4, 0.05);
            mob.playSound(SoundEvents.CHEST_OPEN, 1.4F, 0.7F);
        }
    }

    private void mend(ServerLevel level, Ability ability) {
        if (patient == null || !patient.isAlive()) {
            return;
        }
        Vec3 inside = mob.position().add(Vec3.directionFromRotation(0, mob.yBodyRot).scale(INSIDE));
        patient.setPos(inside.x, mob.getY(), inside.z);
        patient.setDeltaMovement(Vec3.ZERO);
        if (elapsed % MENDS_EVERY == 0) {
            patient.heal((float) (patient.getMaxHealth() * MENDS_SHARE));
            AbilityStrikes.particles(level, ability, patient.getBoundingBox().getCenter(), 4, 0.4, 0.02);
            mob.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 0.8F);
        }
    }

    private void follow(ServerLevel level, Ability ability) {
        if (star == null || marks.isEmpty()) {
            return;
        }
        GroundMark light = marks.getFirst();
        Vec3 path = star.position().subtract(light.position()).multiply(1, 0, 1);
        light.setPos(AbilityStrikes.groundBelow(level, star, light.position().add(path.scale(Limelight.step(path.length(), ability.speed()))).add(0, 0.8, 0), GROUND_BELOW));
        if (elapsed % 3 == 0) {
            Vec3 lamp = AbilityDriver.muzzle(mob);
            Vec3 beam = light.position().add(0, 0.3, 0).subtract(lamp);
            for (double share = 0.1; share < 1; share += 0.15) {
                AbilityStrikes.particles(level, ability, lamp.add(beam.scale(share)), 1, 0.05 + share * 0.3, 0);
            }
        }
    }

    private void flash(ServerLevel level, Ability ability) {
        Vec3 lens = mob.getEyePosition();
        for (LivingEntity victim : foesInSight(level, ability)) {
            Vec3 towards = lens.subtract(victim.getEyePosition()).normalize();
            if (Flash.blinds(victim.getViewVector(1).dot(towards))) {
                AbilityStrikes.hurt(level, mob, victim, level.damageSources().indirectMagic(mob, mob), ability, ability.damage());
            }
        }
        level.sendParticles(ParticleTypes.FIREWORK, lens.x, lens.y, lens.z, 40, 0.3, 0.3, 0.3, 0.25);
        AbilityStrikes.particles(level, ability, lens, 30, 0.5, 0.2);
    }

    private void checkContinuity(ServerLevel level, Ability ability) {
        if (star == null || !star.isAlive() || places.isEmpty() || !mob.getSensing().hasLineOfSight(star) || mob.distanceTo(star) > ability.maxRange() * 1.5) {
            return;
        }
        Vec3 place = places.getFirst();
        boolean onTheMark = star.position().subtract(place).horizontalDistance() <= ability.radius() + star.getBbWidth() / 2;
        if (!onTheMark) {
            AbilityStrikes.hurt(level, mob, star, level.damageSources().indirectMagic(mob, mob), ability, ability.damage());
            AbilityStrikes.particles(level, ability, star.getBoundingBox().getCenter(), 25, 0.4, 0.1);
        }
        mob.playSound(onTheMark ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, 1.2F, 0.8F);
        if (star instanceof ServerPlayer crawler) {
            tell(crawler, onTheMark ? "continuity_kept" : "continuity_broken", onTheMark ? ChatFormatting.GREEN : ChatFormatting.RED);
        }
    }
}
