package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.rail.Express;
import dev.crawlmode.engine.train.Service;
import dev.crawlmode.train.NightTrain;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ExpressService extends Signature {
    private static final int TRACKS = 4;
    private static final double SPARES = 0.15;
    private static final double THROW = 0.7;
    private static final double LIFT = 0.35;

    private final Set<UUID> struck = new HashSet<>();
    private final List<Lane> lanes = new ArrayList<>();
    private final List<NightTrain> trains = new ArrayList<>();
    private Express express;

    ExpressService(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            plan();
        }
        run(level, tick);
    }

    @Override
    void strike(ServerLevel level) {
        run(level, ability.windup());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        run(level, ability.windup() + tick);
        if (tick == ability.active() - 1 && struck.isEmpty()) {
            boss.stagger(ability.specials().stun());
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        trains.forEach(NightTrain::discard);
    }

    private void plan() {
        AABB lair = boss.lairBox();
        int runs = ability.specials().count();
        express = Express.of(TRACKS, runs, ability.windup(), (ability.active() - Express.PASSES) / Math.max(1, runs - 1), mob.getRandom()::nextInt);
        boolean alongX = mob.getRandom().nextBoolean();
        double wide = (alongX ? lair.getZsize() : lair.getXsize()) / TRACKS;
        double length = alongX ? lair.getXsize() : lair.getZsize();
        for (int run = 0; run < runs; run++) {
            double across = (express.lanes().get(run) + 0.5) * wide;
            boolean back = run % 2 == 1;
            double x = alongX ? back ? lair.maxX : lair.minX : lair.minX + across;
            double z = alongX ? lair.minZ + across : back ? lair.maxZ : lair.minZ;
            int way = back ? -1 : 1;
            lanes.add(new Lane(x, z, alongX ? way : 0, alongX ? 0 : way, length, wide / 2 - SPARES));
        }
    }

    private void run(ServerLevel level, int tick) {
        for (int run = 0; run < lanes.size(); run++) {
            Lane lane = lanes.get(run);
            if (tick == express.showsAt(run)) {
                mark(GroundMark.lane(level, lane, boss.floorHeight(), express.notice()));
                level.playSound(null, lane.x(), boss.floorHeight() + 1, lane.z(), SoundEvents.BELL_BLOCK, mob.getSoundSource(), 2, 1.5F);
            }
            if (tick == express.departsAt(run)) {
                trains.add(NightTrain.appear(level, new Vec3(lane.x(), boss.floorHeight(), lane.z()), (float) lane.yaw(), lane.length(),
                        lane.halfWidth(), Service.EXPRESS));
                level.playSound(null, lane.x(), boss.floorHeight() + 1, lane.z(), SoundEvents.RAVAGER_STEP, mob.getSoundSource(), 3, 0.5F);
            }
            pass(level, lane, tick - express.departsAt(run));
        }
    }

    private void pass(ServerLevel level, Lane lane, int age) {
        if (age < 0 || age > Service.EXPRESS.lastTick(lane.length())) {
            return;
        }
        for (LivingEntity victim : foes(level)) {
            double along = (victim.getX() - lane.x()) * lane.towardsX() + (victim.getZ() - lane.z()) * lane.towardsZ();
            if (!struck.contains(victim.getUUID()) && lane.covers(victim.getX(), victim.getZ(), 0)
                    && Service.EXPRESS.isPassing(age, along, victim.getBbWidth() / 2) && hurt(level, victim)) {
                struck.add(victim.getUUID());
                RuinActs.fling(victim, new Vec3(lane.towardsX() * THROW, LIFT, lane.towardsZ() * THROW));
            }
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
