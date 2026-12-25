package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.PowderTrail;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.engine.space.Vector;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class PropsFuse extends Signature {
    private static final Component RULES = Component.translatable("message.crawlmode.finale.fuses");
    private static final double KEGS_APART = 6;
    private static final double KEG_AWAY = 5.5;
    private static final double KEG_SIZE = 1.5;
    private static final double SPARK_SIZE = 1;
    private static final double FUSE_HALF_WIDTH = 0.3;
    private static final int HISSES_EVERY = 8;

    private record Charge(PowderTrail trail, GroundMark circle, GroundMark fuse, FinaleProp keg, FinaleProp spark) {
        private void clear() {
            circle.discard();
            fuse.discard();
            keg.discard();
            spark.discard();
        }
    }

    private final List<Charge> charges = new ArrayList<>();

    PropsFuse(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            layFuses(level);
            tell(level, RULES);
        }
        double share = (double) tick / ability.windup();
        for (Charge charge : charges) {
            if (charge.trail().isOut()) {
                continue;
            }
            Vec3 spark = vec(charge.trail().spark(share));
            charge.spark().setPos(spark.add(0, 0.2, 0));
            level.sendParticles(ParticleTypes.FLAME, spark.x, spark.y + 0.3, spark.z, 2, 0.1, 0.1, 0.1, 0.03);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, spark.x, spark.y + 0.3, spark.z, 1, 0.05, 0.05, 0.05, 0.005);
            if (foes(level).stream().anyMatch(foe -> foe.getY() - boss.floorHeight() < 1.5
                    && charge.trail().stamp(new Vector(foe.getX(), foe.getY(), foe.getZ()), share))) {
                charge.clear();
                level.sendParticles(ParticleTypes.LARGE_SMOKE, spark.x, spark.y + 0.2, spark.z, 14, 0.3, 0.1, 0.3, 0.02);
                charge.spark().playSound(SoundEvents.FIRE_EXTINGUISH, 1.5F, 1);
            }
        }
        if (tick % HISSES_EVERY == 0) {
            mob.playSound(SoundEvents.CREEPER_PRIMED, 1, 0.7F + (float) share);
        }
        if (!charges.isEmpty() && charges.stream().allMatch(charge -> charge.trail().isOut())) {
            charges.clear();
            boss.stagger(ability.specials().stun());
        }
    }

    private void layFuses(ServerLevel level) {
        List<StandingRoom.Spot> far = boss.openSpots(level).stream()
                .filter(spot -> on(spot).subtract(mob.position()).horizontalDistance() >= KEG_AWAY).toList();
        for (StandingRoom.Spot spot : Scattered.over(far, ability.specials().count(), KEGS_APART, mob.getRandom()::nextInt)) {
            Vec3 at = on(spot);
            Vec3 from = boss.onFloor(mob.position());
            Lane lane = Lane.towards(from.x, from.z, at.x, at.z, at.distanceTo(from), FUSE_HALF_WIDTH);
            int ticks = ability.windup() + 1;
            charges.add(new Charge(new PowderTrail(new Vector(from.x, from.y, from.z), new Vector(at.x, at.y, at.z)),
                    mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, at, ability.radius(), ticks)),
                    mark(GroundMark.fuse(level, lane, boss.floorHeight(), ticks)),
                    FinaleProp.bring(level, "keg", KEG_SIZE, at.add(0, 0.55, 0), (stage, prop) -> prop.tickCount <= ticks),
                    FinaleProp.bring(level, FinaleProp.SPARK, SPARK_SIZE, from, (stage, prop) -> prop.tickCount <= ticks)));
        }
    }

    private static Vec3 vec(Vector at) {
        return new Vec3(at.x(), at.y(), at.z());
    }

    @Override
    void strike(ServerLevel level) {
        List<Vec3> blasts = charges.stream().filter(charge -> !charge.trail().isOut()).map(charge -> vec(charge.trail().keg())).toList();
        for (LivingEntity victim : foes(level)) {
            if (blasts.stream().anyMatch(keg -> isWithin(victim, keg, ability.radius()))) {
                hurt(level, victim);
            }
        }
        for (Vec3 keg : blasts) {
            level.sendParticles(ParticleTypes.EXPLOSION, keg.x, keg.y + 0.8, keg.z, 5, 1, 0.5, 1, 0);
            level.sendParticles(ParticleTypes.LAVA, keg.x, keg.y + 0.5, keg.z, 24, 0.8, 0.4, 0.8, 0);
            burst(level, keg.add(0, 0.6, 0), 40, ability.radius() / 2);
        }
        mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 3, 0.8F);
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        charges.forEach(Charge::clear);
        charges.clear();
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
