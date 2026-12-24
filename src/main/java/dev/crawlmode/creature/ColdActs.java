package dev.crawlmode.creature;

import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.cold.Carving;
import dev.crawlmode.engine.cold.CleaverFlight;
import dev.crawlmode.engine.cold.IceBlock;
import dev.crawlmode.engine.cold.Snowball;
import dev.crawlmode.engine.faction.Ability;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ColdActs {
    private static final double CLEAVER_HALF_WIDTH = 0.6;
    private static final double CLEAVER_REACH = 0.4;
    private static final double SLICE_HALF_WIDTH = 1.1;
    private static final double SLICE_PUSH = 0.35;
    private static final int BURSTS_EVERY = 8;
    private static final double SHARD_PUSH = 0.45;
    private static final double DELIVERY_RADIUS = 2;
    private static final double DELIVERY_ARC = 2.4;
    private static final double GROUND_BELOW = 6;
    private static final double SHARE_KEPT_FRESH = 0.6;
    private static final double TRACK_HALF_WIDTH = 0.9;
    private static final double RUN_OVER = 0.35;
    private static final double BALL_HEIGHT = 2;
    private static final double BALL_PUSH = 0.9;
    private static final double OFF_THE_WALL = 0.3;

    private final Mob mob;
    private final Set<UUID> struck = new HashSet<>();
    private final Map<CrawlCreature, GroundMark> team = new LinkedHashMap<>();
    private final Map<CrawlCreature, Lane> tracks = new LinkedHashMap<>();
    private Lane lane;
    private Carving carving;
    private ColdProp prop;
    private Vec3 place = Vec3.ZERO;
    private Vec3 start = Vec3.ZERO;
    private CrawlCreature parcel;
    private int elapsed;
    private boolean fragile;
    private boolean cracked;
    private int burstAt;

    ColdActs(Mob mob) {
        this.mob = mob;
    }

    void struckMeanwhile() {
        cracked = fragile;
    }

    void windUp(ServerLevel level, Ability ability, boolean first) {
        fragile = false;
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        switch (ability.kind()) {
            case COLD_BOOMERANG, COLD_SNOWBALL -> {
                if (first) {
                    double halfWidth = ability.radius() > 0 ? ability.radius() : CLEAVER_HALF_WIDTH;
                    lane = clear(level, laneTo(target.position(), ability.maxRange(), halfWidth));
                    GroundMark.lane(level, lane, mob.getY(), ability.windup() + ability.active() / 2);
                }
            }
            case COLD_CARVE -> {
                if (first) {
                    layOut(level, ability, target);
                }
            }
            case COLD_DELIVERY -> {
                if (first) {
                    place = AbilityStrikes.groundBelow(level, target, target.position(), GROUND_BELOW);
                    GroundMark.circle(level, GroundMark.Form.CIRCLE, place, DELIVERY_RADIUS, ability.windup() + ability.active());
                }
            }
            case COLD_MUSH -> harness(level, ability, target, first);
            default -> {}
        }
    }

    void strike(ServerLevel level, Ability ability) {
        elapsed = 0;
        struck.clear();
        switch (ability.kind()) {
            case COLD_BOOMERANG -> {
                if (lane != null) {
                    prop = ColdProp.show(level, ColdProp.Form.CLEAVER, hand(), CLEAVER_REACH, lane.yaw());
                }
            }
            case COLD_SNOWBALL -> {
                if (lane != null) {
                    double size = ball(ability).radius(0);
                    prop = ColdProp.show(level, ColdProp.Form.SNOWBALL, new Vec3(lane.x(), mob.getY(), lane.z()), size, lane.yaw());
                }
            }
            case COLD_CARVE -> carve(level, ability);
            case COLD_PRESERVE -> preserve(level, ability);
            case COLD_FRAGILE -> {
                fragile = true;
                cracked = false;
                burstAt = -BURSTS_EVERY;
            }
            case COLD_DELIVERY -> post(level, ability);
            default -> {}
        }
    }

    void sustain(ServerLevel level, Ability ability) {
        elapsed++;
        boolean last = elapsed >= ability.active() - 1;
        switch (ability.kind()) {
            case COLD_BOOMERANG -> spin(level, ability, last);
            case COLD_SNOWBALL -> roll(level, ability, last);
            case COLD_CARVE -> carve(level, ability);
            case COLD_FRAGILE -> {
                handleWithCare(level, ability);
                fragile = !last;
            }
            case COLD_DELIVERY -> fly(level, ability, last);
            case COLD_MUSH -> race(level, ability, last);
            default -> {}
        }
    }

    private Lane laneTo(Vec3 at, double length, double halfWidth) {
        return Lane.towards(mob.getX(), mob.getZ(), at.x, at.z, length, halfWidth);
    }

    private Lane clear(ServerLevel level, Lane wanted) {
        Vec3 from = mob.position().add(0, Math.min(1, mob.getBbHeight() / 2), 0);
        Vec3 to = from.add(wanted.towardsX() * wanted.length(), 0, wanted.towardsZ() * wanted.length());
        Vec3 end = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getLocation();
        double length = Math.max(1, end.distanceTo(from) - OFF_THE_WALL);
        return new Lane(wanted.x(), wanted.z(), wanted.towardsX(), wanted.towardsZ(), length, wanted.halfWidth());
    }

    private List<LivingEntity> seenWithin(ServerLevel level, double reach) {
        return AbilityStrikes.foesIn(level, mob, mob.getBoundingBox().inflate(reach)).stream()
                .filter(mob.getSensing()::hasLineOfSight).toList();
    }

    private void standBy() {
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
    }

    private void turnTo(double yaw) {
        mob.setYRot((float) yaw);
        mob.yBodyRot = (float) yaw;
        mob.yHeadRot = (float) yaw;
    }

    private Vec3 hand() {
        return mob.position().add(0, mob.getBbHeight() * 0.6, 0);
    }

    private void spin(ServerLevel level, Ability ability, boolean last) {
        if (prop == null) {
            return;
        }
        standBy();
        turnTo(lane.yaw());
        CleaverFlight flight = new CleaverFlight(ability.active() - 1);
        if (flight.comesBack(elapsed) && !flight.comesBack(elapsed - 1)) {
            struck.clear();
            mob.playSound(SoundEvents.TRIDENT_RETURN, 1, 0.8F);
        }
        Vec3 far = hand().add(lane.towardsX() * lane.length(), 0, lane.towardsZ() * lane.length());
        Vec3 at = hand().lerp(far, flight.shareOfTheWay(elapsed));
        prop.moveTo(at, CLEAVER_REACH, lane.yaw());
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, new AABB(at, at).inflate(CLEAVER_REACH, 0.8, CLEAVER_REACH))) {
            if (struck.add(victim.getUUID())) {
                AbilityStrikes.push(level, mob, ability, victim, ability.damage(), SLICE_PUSH);
            }
        }
        if (elapsed % 4 == 0) {
            mob.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F, 1.5F);
        }
        if (last) {
            prop.discard();
            prop = null;
        }
    }

    private static Snowball ball(Ability ability) {
        return new Snowball(ability.maxRange(), ability.radius());
    }

    private void roll(ServerLevel level, Ability ability, boolean last) {
        if (prop == null) {
            return;
        }
        double rolled = Math.min(lane.length(), elapsed * ability.speed());
        double size = ball(ability).radius(rolled);
        Vec3 at = new Vec3(lane.x() + lane.towardsX() * rolled, prop.getY(), lane.z() + lane.towardsZ() * rolled);
        prop.moveTo(at, size, lane.yaw());
        for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, new AABB(at, at).inflate(size, 0, size).expandTowards(0, BALL_HEIGHT, 0))) {
            if (Signature.isWithin(victim, at, size) && Targets.isOpen(level, at.add(0, Math.max(size, 0.6), 0), victim) && struck.add(victim.getUUID())
                    && AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ball(ability).damage(rolled, ability.damage()))) {
                RuinActs.fling(victim, new Vec3(lane.towardsX() * BALL_PUSH, 0.3, lane.towardsZ() * BALL_PUSH));
            }
        }
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y + 0.2, at.z, 2, size / 2, 0.1, size / 2, 0);
        if (last || rolled >= lane.length()) {
            level.sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y + size, at.z, 50, size / 2, size / 2, size / 2, 0.1);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SNOW_BREAK, mob.getSoundSource(), 2, 0.6F);
            prop.discard();
            prop = null;
        }
    }

    private void layOut(ServerLevel level, Ability ability, LivingEntity target) {
        int cuts = ability.specials().count();
        carving = new Carving(cuts, ability.active() / cuts, mob.getRandom().nextBoolean());
        lane = laneTo(target.position(), ability.radius(), SLICE_HALF_WIDTH);
        for (int cut = 0; cut < cuts; cut++) {
            GroundMark.lane(level, slice(cut), mob.getY(), ability.windup() + carving.fallsAt(cut));
        }
    }

    private Lane slice(int cut) {
        Vec3 way = new Vec3(lane.towardsX(), 0, lane.towardsZ()).yRot((float) Math.toRadians(carving.turn(cut)));
        return new Lane(lane.x(), lane.z(), way.x, way.z, lane.length(), lane.halfWidth());
    }

    private void carve(ServerLevel level, Ability ability) {
        if (carving == null) {
            return;
        }
        standBy();
        carving.cutAt(elapsed).ifPresent(cut -> {
            Lane slice = slice(cut);
            turnTo(slice.yaw());
            for (LivingEntity victim : seenWithin(level, slice.length())) {
                if (slice.covers(victim.getX(), victim.getZ(), victim.getBbWidth() / 3)) {
                    AbilityStrikes.push(level, mob, ability, victim, ability.damage(), SLICE_PUSH);
                }
            }
            for (double along = 1; along < slice.length(); along++) {
                AbilityStrikes.particles(level, ability, new Vec3(slice.x() + slice.towardsX() * along, mob.getY() + 0.8,
                        slice.z() + slice.towardsZ() * along), 1, 0.2, 0);
            }
            mob.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F + 0.15F * cut);
        });
    }

    private List<CrawlCreature> mates(ServerLevel level, double reach) {
        return level.getEntitiesOfClass(CrawlCreature.class, mob.getBoundingBox().inflate(reach),
                        mate -> mate != mob && mate.isAlive() && !mate.isBoss() && !mate.isInIce() && !(mate instanceof StillCreature)
                                && Allegiance.sameFaction(mob, mate) && mob.hasLineOfSight(mate)).stream()
                .sorted(Comparator.comparingDouble(mob::distanceToSqr)).toList();
    }

    private void preserve(ServerLevel level, Ability ability) {
        mates(level, ability.radius()).stream().filter(mate -> mate.getHealth() < mate.getMaxHealth())
                .min(Comparator.comparingDouble(mate -> mate.getHealth() / mate.getMaxHealth())).ifPresent(mate -> {
                    double missing = (mate.getMaxHealth() - mate.getHealth()) * SHARE_KEPT_FRESH;
                    mate.encase(IceBlock.keepingFresh(level.getGameTime(), ability.active(), ability.specials().breaks(), missing));
                    Vec3 way = mate.getBoundingBox().getCenter().subtract(hand());
                    for (double share = 0; share <= 1; share += 0.08) {
                        AbilityStrikes.particles(level, ability, hand().add(way.scale(share)), 1, 0.05, 0);
                    }
                    mate.playSound(SoundEvents.PLAYER_HURT_FREEZE, 1, 0.5F);
                });
    }

    private void handleWithCare(ServerLevel level, Ability ability) {
        if (cracked && elapsed - burstAt >= BURSTS_EVERY) {
            burstAt = elapsed;
            for (LivingEntity victim : seenWithin(level, ability.radius())) {
                if (mob.distanceTo(victim) <= ability.radius() + mob.getBbWidth() / 2) {
                    AbilityStrikes.push(level, mob, ability, victim, ability.damage(), SHARD_PUSH);
                }
            }
            AbilityStrikes.particles(level, ability, mob.getBoundingBox().getCenter(), 40, ability.radius() / 3, 0.25);
            mob.playSound(SoundEvents.GLASS_BREAK, 1.4F, 0.8F);
        }
        cracked = false;
    }

    private void post(ServerLevel level, Ability ability) {
        parcel = mates(level, ability.radius()).stream()
                .filter(mate -> mate.mayChase(place) && level.noCollision(mate, mate.getDimensions(mate.getPose()).makeBoundingBox(place).deflate(0.05)))
                .findFirst().orElse(null);
        if (parcel != null) {
            start = parcel.position();
            parcel.setTarget(mob.getTarget());
            parcel.playSound(SoundEvents.SLIME_BLOCK_PLACE, 1.2F, 0.7F);
        }
    }

    private void fly(ServerLevel level, Ability ability, boolean last) {
        if (parcel == null || !parcel.isAlive() || parcel.isInIce()) {
            parcel = null;
            return;
        }
        double share = Math.min(1, elapsed / (ability.active() - 1.0));
        parcel.getNavigation().stop();
        parcel.setDeltaMovement(Vec3.ZERO);
        parcel.resetFallDistance();
        parcel.setPos(start.lerp(place, share).add(0, DELIVERY_ARC * 4 * share * (1 - share), 0));
        AbilityStrikes.particles(level, ability, parcel.position(), 1, 0.1, 0);
        if (last) {
            boolean hit = false;
            for (LivingEntity victim : AbilityStrikes.foesIn(level, mob, new AABB(place, place).inflate(DELIVERY_RADIUS, 2, DELIVERY_RADIUS))) {
                if (Signature.isWithin(victim, place, DELIVERY_RADIUS) && parcel.hasLineOfSight(victim)
                        && AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage())) {
                    RuinActs.fling(victim, victim.position().subtract(place).horizontal().normalize().scale(0.4).add(0, 0.35, 0));
                    hit = true;
                }
            }
            AbilityStrikes.particles(level, ability, place.add(0, 0.3, 0), 30, DELIVERY_RADIUS / 3, 0.1);
            parcel.playSound(SoundEvents.WOOD_BREAK, 1.6F, 0.6F);
            if (!hit) {
                parcel.freeze(ability.specials().stun());
            }
            parcel = null;
        }
    }

    private void harness(ServerLevel level, Ability ability, LivingEntity target, boolean first) {
        if (first) {
            place = target.position();
            team.clear();
            tracks.clear();
            mates(level, ability.radius()).stream().filter(mate -> mate.hasLineOfSight(target)).limit(ability.specials().count())
                    .forEach(mate -> team.put(mate, GroundMark.lane(level, track(ability, mate), mate.getY(), ability.windup() + ability.active() / 2)));
        }
        team.forEach((mate, mark) -> {
            mate.getNavigation().stop();
            Lane track = track(ability, mate);
            tracks.put(mate, track);
            mark.aim(track, mate.getY());
            BossDriver.turn(mate, place);
        });
    }

    private Lane track(Ability ability, CrawlCreature mate) {
        return Lane.towards(mate.getX(), mate.getZ(), place.x, place.z, ability.speed() * ability.active(), TRACK_HALF_WIDTH);
    }

    private void race(ServerLevel level, Ability ability, boolean last) {
        tracks.forEach((mate, track) -> {
            if (!mate.isAlive() || mate.isInIce()) {
                return;
            }
            mate.getNavigation().stop();
            mate.setDeltaMovement(track.towardsX() * ability.speed(), mate.getDeltaMovement().y, track.towardsZ() * ability.speed());
            for (LivingEntity victim : AbilityStrikes.foesIn(level, mate, mate.getBoundingBox().inflate(RUN_OVER))) {
                if (struck.add(victim.getUUID())) {
                    AbilityStrikes.push(level, mate, ability, victim, ability.damage(), BALL_PUSH);
                }
            }
            AbilityStrikes.particles(level, ability, mate.position().add(0, 0.2, 0), 2, 0.2, 0.02);
        });
        if (last) {
            tracks.keySet().forEach(mate -> mate.setDeltaMovement(0, mate.getDeltaMovement().y, 0));
            tracks.clear();
            team.clear();
        }
    }
}
