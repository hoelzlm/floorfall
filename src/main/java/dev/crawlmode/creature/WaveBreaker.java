package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Breaker;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class WaveBreaker extends Signature {
    private static final double COVER_WITHIN = 3;
    private static final double PUSH = 0.9;
    private static final int ROARS_EVERY = 8;

    private final Set<UUID> struck = new HashSet<>();
    private final List<GroundMark> crests = new ArrayList<>();
    private Breaker breaker;

    WaveBreaker(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            Random random = new Random(mob.getRandom().nextLong());
            List<Integer> strips = new ArrayList<>(IntStream.range(0, Breaker.STRIPS).boxed().toList());
            Collections.shuffle(strips, random);
            Lair lair = Territory.lairOf(mob).orElseThrow();
            breaker = Breaker.over(lair, random.nextBoolean(), random.nextBoolean(), strips.subList(0, ability.specials().count()), ability.active());
            breaker.dangers().forEach(lane -> mark(GroundMark.lane(level, lane, boss.floorHeight(), ability.windup() + ability.active())));
            crests.clear();
        }
        if (tick % ROARS_EVERY == 0) {
            mob.playSound(SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 2.5F, 0.5F + 0.01F * tick);
        }
        for (Lane lane : breaker.dangers()) {
            level.sendParticles(ParticleTypes.SPLASH, lane.x() + lane.towardsX(), boss.floorHeight() + 1.5, lane.z() + lane.towardsZ(), 6,
                    0.8, 0.8, 0.8, 0);
        }
    }

    @Override
    void strike(ServerLevel level) {
        for (Lane lane : breaker.dangers()) {
            crests.add(mark(GroundMark.crest(level, lane, boss.floorHeight(), ability.active())));
        }
        mob.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, 0.5F);
        roll(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        roll(level, tick);
    }

    private void roll(ServerLevel level, int tick) {
        double covered = Math.abs(breaker.frontAt(tick) - breaker.frontAt(0));
        List<Lane> lanes = breaker.dangers();
        for (int i = 0; i < crests.size(); i++) {
            Lane lane = lanes.get(i);
            Vec3 at = new Vec3(lane.x() + lane.towardsX() * covered, boss.floorHeight(), lane.z() + lane.towardsZ() * covered);
            crests.get(i).setPos(at);
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1.2, at.z, 8, 0.9, 0.9, 0.9, 0.1);
        }
        for (LivingEntity victim : foes(level)) {
            if (breaker.hits(tick, victim.getX(), victim.getZ()) && !isBehindCover(level, victim, lanes.getFirst()) && struck.add(victim.getUUID())
                    && hurt(level, victim)) {
                victim.knockback(PUSH, -lanes.getFirst().towardsX(), -lanes.getFirst().towardsZ(), level.damageSources().mobAttack(mob), (float) ability.damage());
            }
        }
    }

    private boolean isBehindCover(ServerLevel level, LivingEntity victim, Lane wave) {
        Vec3 chest = victim.getBoundingBox().getCenter();
        Vec3 upstream = chest.subtract(wave.towardsX() * COVER_WITHIN, 0, wave.towardsZ() * COVER_WITHIN);
        return boss.lairBox().contains(upstream) && level.clip(new ClipContext(chest, upstream, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, victim)).getType() != HitResult.Type.MISS;
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
