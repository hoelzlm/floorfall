package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.engine.rail.Breach;
import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class Emergence extends Signature {
    private final Breach rhythm;
    private Vec3 place;
    private boolean hit;

    Emergence(BossDriver boss, Ability ability) {
        super(boss, ability);
        rhythm = Breach.of(ability.active(), ability.specials().count());
        place = mob.position();
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        burst(level, boss.onFloor(mob.position()), 6, 0.8);
        if (tick % 6 == 0) {
            mob.playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, 0.5F);
        }
    }

    @Override
    void strike(ServerLevel level) {
        dig(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        dig(level, tick);
        if (tick == ability.active() - 1) {
            if (hit) {
                boss.cutShort();
            } else {
                boss.stagger(ability.specials().stun());
            }
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        goUnder(false);
    }

    private void goUnder(boolean under) {
        if (mob instanceof BlindCreature digger) {
            digger.goUnder(under);
        }
    }

    private void dig(ServerLevel level, int tick) {
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        if (rhythm.picksAPlaceAt(tick)) {
            place = nearestRoom(level, mob.getTarget() == null ? mob.position() : Footsteps.lastNoiseOf(mob.getTarget()));
            mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, place, ability.radius(), rhythm.notice()));
        }
        goUnder(rhythm.isUnder(tick));
        if (rhythm.isUnder(tick)) {
            burst(level, place.add(0, 0.1, 0), 5, ability.radius() / 3);
        }
        if (rhythm.burstsAt(tick)) {
            mob.teleportTo(place.x, place.y, place.z);
            hit |= RailActs.burst(level, mob, ability, place);
        }
    }

    private Vec3 nearestRoom(ServerLevel level, Vec3 wanted) {
        return boss.openSpots(level).stream().map((StandingRoom.Spot spot) -> on(spot))
                .filter(at -> level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(at).deflate(0.05).move(0, 0.05, 0)))
                .min(Comparator.comparingDouble(at -> at.distanceToSqr(wanted))).orElse(boss.onFloor(mob.position()));
    }
}
