package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.rail.Burrow;
import dev.crawlmode.engine.rail.CarriageDoor;
import dev.crawlmode.engine.rail.LiveWire;
import dev.crawlmode.engine.rail.RedSignal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RailActs {
    private static final int REMINDS_EVERY = 10;
    private static final int CROSSED_EVERY = 20;
    private static final int HUNTS_EVERY = 4;
    private static final double UNDERGROUND_SPEED = 1.5;
    private static final double BURST_HEIGHT = 2.5;
    private static final double BURST_LIFT = 0.55;
    private static final double GROUND_BELOW = 6;
    private static final double ARRIVES_WITHIN = 0.9;
    private static final double AWAY_FROM_THE_TARGET = 2.6;
    private static final double WIRE_HEIGHT = 1.1;
    private static final double SHOVE_ARC = 0.35;
    private static final double SHOVE_PUSH = 1.4;
    private static final int POLES = 2;
    private static final int UNHURT = 99;
    private static final int HURT_TICKS = 10;

    private final Mob mob;
    private final Set<UUID> struck = new HashSet<>();
    private final List<Vec3> places = new ArrayList<>();
    private int elapsed;
    private int issuedAt;
    private LivingEntity debtor;
    private double yaw;

    RailActs(Mob mob) {
        this.mob = mob;
    }

    void windUp(ServerLevel level, Ability ability, boolean first) {
        switch (ability.kind()) {
            case RAIL_HALT -> {
                if (first) {
                    crawlersInSight(level, ability).forEach(crawler -> tell(crawler, "halt", ChatFormatting.RED));
                }
            }
            case RAIL_WIRE -> spark(level, ability);
            default -> {}
        }
    }

    void strike(ServerLevel level, Ability ability) {
        elapsed = 0;
        struck.clear();
        places.clear();
        LivingEntity target = mob.getTarget();
        switch (ability.kind()) {
            case RAIL_PENALTY -> {
                debtor = target;
                issuedAt = mob.tickCount;
                if (target instanceof ServerPlayer crawler) {
                    tell(crawler, "penalty", ChatFormatting.GOLD);
                }
            }
            case RAIL_REGROUP -> {
                if (target != null) {
                    callTogether(level, ability, target);
                }
            }
            case RAIL_BURROW -> {
                if (mob instanceof BlindCreature digger) {
                    digger.hold(true);
                    digger.goUnder(true);
                    mob.playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.6F, 0.6F);
                }
            }
            case RAIL_SINKHOLE -> {
                if (target != null) {
                    AbilityPuddle.spill(level, mob, ability, target.position());
                }
            }
            case RAIL_TRAP -> {
                if (target != null) {
                    layTraps(level, ability, target);
                }
            }
            case RAIL_GUARD -> {
                yaw = mob.getYHeadRot();
                hold(true);
            }
            default -> {}
        }
        sustain(level, ability);
    }

    void sustain(ServerLevel level, Ability ability) {
        switch (ability.kind()) {
            case RAIL_PENALTY -> collect(level, ability);
            case RAIL_HALT -> watch(level, ability);
            case RAIL_REGROUP -> regroup(level, ability);
            case RAIL_BURROW -> dig(level, ability);
            case RAIL_GUARD -> guard(level, ability);
            case RAIL_WIRE -> {
                spark(level, ability);
                shock(level, ability);
            }
            default -> {}
        }
        elapsed++;
    }

    private static void tell(ServerPlayer crawler, String what, ChatFormatting colour) {
        crawler.sendOverlayMessage(Component.translatable("crawlmode.floor_4.notice." + what).withStyle(colour, ChatFormatting.BOLD));
    }

    private List<ServerPlayer> crawlersInSight(ServerLevel level, Ability ability) {
        return AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.maxRange())).stream()
                .filter(foe -> foe instanceof ServerPlayer && mob.distanceTo(foe) <= ability.maxRange() && mob.getSensing().hasLineOfSight(foe))
                .map(ServerPlayer.class::cast).toList();
    }

    private void hold(boolean held) {
        if (mob instanceof CrawlCreature creature) {
            creature.hold(held);
        }
    }

    private void collect(ServerLevel level, Ability ability) {
        if (debtor == null) {
            return;
        }
        boolean refused = mob.getLastHurtByMobTimestamp() > issuedAt && mob.getLastHurtByMob() != null;
        boolean slippedAway = !debtor.isAlive() || mob.distanceTo(debtor) > ability.maxRange() || !mob.getSensing().hasLineOfSight(debtor);
        if (refused || slippedAway) {
            if (debtor instanceof ServerPlayer crawler) {
                tell(crawler, "penalty_waived", ChatFormatting.GREEN);
            }
            mob.playSound(SoundEvents.VILLAGER_NO, 1, 0.6F);
            debtor = null;
            return;
        }
        if (elapsed % REMINDS_EVERY == 0) {
            float due = (float) elapsed / ability.active();
            level.playSound(null, debtor, SoundEvents.NOTE_BLOCK_HAT.value(), mob.getSoundSource(), 1, 0.7F + due);
            AbilityStrikes.particles(level, ability, debtor.position().add(0, debtor.getBbHeight() + 0.5, 0), 1 + (int) (due * 6), 0.2, 0.01);
        }
        if (elapsed == ability.active() - 1) {
            AbilityStrikes.hurt(level, mob, debtor, level.damageSources().mobAttack(mob), ability, ability.damage());
            level.playSound(null, debtor, SoundEvents.ANVIL_LAND, mob.getSoundSource(), 0.6F, 1.3F);
            debtor = null;
        }
    }

    private void watch(ServerLevel level, Ability ability) {
        for (ServerPlayer crawler : crawlersInSight(level, ability)) {
            int sinceHurt = crawler.hurtTime == 0 ? UNHURT : HURT_TICKS - crawler.hurtTime;
            if (walks(crawler) && RedSignal.catches(Footsteps.stepOf(crawler).horizontalDistance(), sinceHurt) && struck.add(crawler.getUUID())) {
                AbilityStrikes.push(level, mob, ability, crawler, ability.damage(), 0.3);
                AbilityStrikes.particles(level, ability, crawler.getBoundingBox().getCenter(), 20, 0.4, 0.1);
                level.playSound(null, crawler, SoundEvents.FIREWORK_ROCKET_BLAST, mob.getSoundSource(), 1, 0.7F);
            }
        }
        AbilityStrikes.particles(level, ability, AbilityDriver.muzzle(mob), 3, 0.25, 0.02);
    }

    private static boolean walks(ServerPlayer crawler) {
        Input input = crawler.getLastClientInput();
        return input.forward() || input.backward() || input.left() || input.right() || input.jump();
    }

    private void callTogether(ServerLevel level, Ability ability, LivingEntity target) {
        double turn = mob.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < ability.specials().count(); i++) {
            double at = turn + 2 * Math.PI * i / ability.specials().count();
            Vec3 place = AbilityStrikes.groundBelow(level, target,
                    target.position().add(Math.cos(at) * AWAY_FROM_THE_TARGET, 0, Math.sin(at) * AWAY_FROM_THE_TARGET), GROUND_BELOW);
            places.add(place);
            GroundMark.circle(level, GroundMark.Form.CIRCLE, place, ARRIVES_WITHIN, ability.active());
        }
    }

    private void regroup(ServerLevel level, Ability ability) {
        if (elapsed != ability.active() - 1) {
            return;
        }
        List<Mob> mates = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(ability.radius()),
                        mate -> mate != mob && mate.isAlive() && Allegiance.sameFaction(mob, mate) && !(mate instanceof StillCreature)
                                && mob.getSensing().hasLineOfSight(mate)
                                && !(mate instanceof CrawlCreature creature && creature.isBoss())).stream()
                .sorted(Comparator.comparingDouble(mob::distanceToSqr)).toList();
        int next = 0;
        for (Vec3 place : places) {
            if (next < mates.size() && arrives(level, ability, mates.get(next), place)) {
                next++;
            }
        }
    }

    private boolean arrives(ServerLevel level, Ability ability, Mob mate, Vec3 place) {
        boolean fits = level.noCollision(mate, mate.getDimensions(mate.getPose()).makeBoundingBox(place).deflate(0.05))
                && !(mate instanceof CrawlCreature creature && !creature.mayChase(place));
        if (fits) {
            AbilityStrikes.particles(level, ability, mate.getBoundingBox().getCenter(), 20, 0.4, 0.05);
            mate.getNavigation().stop();
            mate.teleportTo(place.x, place.y, place.z);
            mate.setTarget(mob.getTarget());
            AbilityStrikes.particles(level, ability, mate.getBoundingBox().getCenter(), 30, 0.4, 0.05);
            mate.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 0.7F);
        }
        return fits;
    }

    private void dig(ServerLevel level, Ability ability) {
        Burrow burrow = new Burrow(ability.active());
        Vec3 here = mob.position();
        LivingEntity target = mob.getTarget();
        if (burrow.travels(elapsed)) {
            if (elapsed % HUNTS_EVERY == 0 && target != null) {
                Vec3 noise = Footsteps.lastNoiseOf(target);
                mob.getNavigation().moveTo(noise.x, noise.y, noise.z, UNDERGROUND_SPEED);
            }
            AbilityStrikes.particles(level, ability, here.add(0, 0.1, 0), 5, 0.3, 0.05);
        }
        if (elapsed == burrow.settlesAt()) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(Vec3.ZERO);
            GroundMark.circle(level, GroundMark.Form.CIRCLE, here, ability.radius(), ability.active() - 1 - elapsed);
            mob.playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.6F, 0.8F);
        }
        if (!burrow.isUnder(elapsed) && mob instanceof BlindCreature digger) {
            digger.goUnder(false);
            digger.hold(false);
            burst(level, mob, ability, here);
        }
    }

    static boolean burst(ServerLevel level, Mob mob, Ability ability, Vec3 place) {
        boolean hit = false;
        AABB column = new AABB(place, place).inflate(ability.radius(), 0, ability.radius()).expandTowards(0, BURST_HEIGHT, 0);
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, column)) {
            Vec3 way = victim.position().subtract(place).horizontal();
            if (way.length() <= ability.radius() + victim.getBbWidth() / 3
                    && ServerExplosion.getSeenPercent(place.add(0, 0.2, 0), victim) > 0
                    && AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage())) {
                RuinActs.fling(victim, way.normalize().scale(0.35).add(0, BURST_LIFT, 0));
                hit = true;
            }
        }
        for (double height = 0.2; height < BURST_HEIGHT; height += 0.5) {
            AbilityStrikes.particles(level, ability, place.add(0, height, 0), 14, ability.radius() / 3, 0.1);
        }
        mob.playSound(SoundEvents.MACE_SMASH_GROUND, 1.2F, 0.8F);
        return hit;
    }

    private void layTraps(ServerLevel level, Ability ability, LivingEntity target) {
        Vec3 step = Footsteps.stepOf(target).horizontal();
        double ahead = step.length() > 0.05 ? Math.atan2(step.z, step.x) : mob.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < ability.specials().count(); i++) {
            double at = ahead + (i - (ability.specials().count() - 1) / 2.0) * 0.9;
            Vec3 aim = target.position().add(Math.cos(at) * AWAY_FROM_THE_TARGET, 0.4, Math.sin(at) * AWAY_FROM_THE_TARGET);
            Vec3 place = level.clip(new ClipContext(target.position().add(0, 0.4, 0), aim,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getLocation();
            AbilityPuddle.spill(level, mob, ability, place.subtract(0, 0.35, 0));
        }
    }

    private void guard(ServerLevel level, Ability ability) {
        LivingEntity target = mob.getTarget();
        if (target != null) {
            yaw = CarriageDoor.turn(yaw, Math.toDegrees(Math.atan2(mob.getX() - target.getX(), target.getZ() - mob.getZ())));
        }
        mob.setYRot((float) yaw);
        mob.yBodyRot = (float) yaw;
        mob.yHeadRot = (float) yaw;
        Vec3 ahead = Vec3.directionFromRotation(0, (float) yaw);
        boolean arrived = target != null && mob.distanceTo(target) < mob.getBbWidth() + 0.6;
        mob.setDeltaMovement(ahead.scale(arrived ? 0 : ability.speed()).add(0, mob.getDeltaMovement().y, 0));
        if (elapsed == ability.active() - 1) {
            hold(false);
            for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(ability.radius()))) {
                Vec3 way = victim.position().subtract(mob.position()).horizontal().normalize();
                if (way.dot(ahead) >= SHOVE_ARC && mob.getSensing().hasLineOfSight(victim)) {
                    AbilityStrikes.push(level, mob, ability, victim, ability.damage(), SHOVE_PUSH);
                }
            }
            AbilityStrikes.particles(level, ability, mob.position().add(ahead).add(0, 1, 0), 16, 0.5, 0.1);
            mob.playSound(SoundEvents.IRON_DOOR_CLOSE, 2, 0.5F);
        }
    }

    private List<Mob> poles(ServerLevel level, Ability ability) {
        return level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(ability.radius()),
                        mate -> mate != mob && mate.isAlive() && Allegiance.sameFaction(mob, mate) && mob.getSensing().hasLineOfSight(mate)).stream()
                .sorted(Comparator.<Mob, Boolean>comparing(mate -> !(mate instanceof StillCreature)).thenComparingDouble(mob::distanceToSqr))
                .limit(POLES).toList();
    }

    private void spark(ServerLevel level, Ability ability) {
        for (Mob pole : poles(level, ability)) {
            Vec3 from = mob.position().add(0, WIRE_HEIGHT, 0);
            Vec3 way = pole.position().add(0, Math.min(WIRE_HEIGHT, pole.getBbHeight()), 0).subtract(from);
            int points = (int) (way.length() * (elapsed % 2 == 0 ? 2 : 3));
            for (int i = 0; i <= points; i++) {
                AbilityStrikes.particles(level, ability, from.add(way.scale((double) i / Math.max(1, points))), 1, 0.05, 0);
            }
        }
    }

    private void shock(ServerLevel level, Ability ability) {
        if (elapsed % CROSSED_EVERY == 0) {
            struck.clear();
        }
        for (Mob pole : poles(level, ability)) {
            AABB span = mob.getBoundingBox().minmax(pole.getBoundingBox()).inflate(1, 0, 1);
            for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, span)) {
                if (LiveWire.touches(mob.getX(), mob.getZ(), pole.getX(), pole.getZ(), victim.getX(), victim.getZ())
                        && struck.add(victim.getUUID())) {
                    AbilityStrikes.push(level, mob, ability, victim, ability.damage(), 0.2);
                    level.playSound(null, victim, SoundEvents.TRIDENT_THUNDER.value(), mob.getSoundSource(), 0.5F, 1.8F);
                }
            }
        }
        if (elapsed % REMINDS_EVERY == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mob.getX(), mob.getY() + WIRE_HEIGHT, mob.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
            mob.playSound(SoundEvents.BEE_LOOP, 0.6F, 1.8F);
        }
    }
}
