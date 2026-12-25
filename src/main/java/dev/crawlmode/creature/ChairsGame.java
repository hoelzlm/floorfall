package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.finale.MusicalChairs;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ChairsGame extends Signature {
    static final String CHAIR = "chair";
    static final String THRONE = "throne";
    private static final double RING = 4.6;
    private static final double WALL_AWAY = 1.6;
    private static final double SIZE = 1.5;
    private static final int NOTES_EVERY = 5;
    private static final float[] TUNE = {0.8F, 1, 1.2F, 1, 1.35F, 1.2F, 1, 0.9F};
    private static final Component RULES = Component.translatable("message.crawlmode.finale.chairs");
    private static final Component LAST = Component.translatable("message.crawlmode.finale.chairs_last");
    private static final Component SIT = Component.translatable("message.crawlmode.finale.chairs_sit");
    private static final Component TAKEN = Component.translatable("message.crawlmode.finale.chairs_taken");

    private final MusicalChairs game;
    private final List<FinaleProp> chairs = new ArrayList<>();
    private Vec3 middle = Vec3.ZERO;
    private int turned;

    ChairsGame(BossDriver boss, Ability ability) {
        super(boss, ability);
        game = MusicalChairs.play(ability.specials().count(), mob.getRandom()::nextInt);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            AABB hall = boss.lairBox();
            double away = RING + WALL_AWAY;
            middle = new Vec3(Mth.clamp(mob.getX(), Math.min(hall.minX + away, hall.getCenter().x), Math.max(hall.maxX - away, hall.getCenter().x)),
                    boss.floorHeight(), Mth.clamp(mob.getZ(), Math.min(hall.minZ + away, hall.getCenter().z), Math.max(hall.maxZ - away, hall.getCenter().z)));
            tell(level, RULES);
            setOut(level, 0);
        }
    }

    private void setOut(ServerLevel level, int round) {
        chairs.forEach(FinaleProp::discard);
        chairs.clear();
        int count = game.chairs(round, foes(level).size());
        for (int i = 0; i < count; i++) {
            Vec3 at = place(i, count);
            chairs.add(FinaleProp.bring(level, i == 0 && game.isLast(round) ? THRONE : CHAIR, SIZE, seat(at), (stage, prop) -> mob.isAlive()));
            level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.5, at.z, 5, 0.3, 0.3, 0.3, 0.02);
        }
    }

    private Vec3 place(int chair, int count) {
        double turn = MusicalChairs.turn(chair, count, turned);
        return middle.add(Math.cos(turn) * RING, 0, Math.sin(turn) * RING);
    }

    private static Vec3 seat(Vec3 at) {
        return at.add(0, SIZE / 2, 0);
    }

    @Override
    void strike(ServerLevel level) {
        play(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        play(level, tick);
    }

    private void play(ServerLevel level, int tick) {
        int round = game.round(tick);
        switch (game.at(tick)) {
            case MUSIC -> {
                turned++;
                for (int i = 0; i < chairs.size(); i++) {
                    chairs.get(i).setPos(seat(place(i, chairs.size())));
                }
                if (tick % NOTES_EVERY == 0) {
                    mob.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 3, TUNE[tick / NOTES_EVERY % TUNE.length]);
                    level.sendParticles(ParticleTypes.NOTE, mob.getX(), mob.getEyeY() + 1, mob.getZ(), 1, 0.6, 0.2, 0.6, 1);
                }
            }
            case STOP -> stop(level);
            case HUSH -> {}
            case SIT -> sit(level, round);
            case OVER -> boss.cutShort();
        }
    }

    private void stop(ServerLevel level) {
        List<Vec3> open = boss.openSpots(level).stream().map(this::on).toList();
        for (FinaleProp chair : chairs) {
            Vec3 at = boss.onFloor(chair.position());
            boolean free = level.noCollision(new AABB(at, at).inflate(0.4, 0, 0.4).move(0, 0.1, 0).setMaxY(at.y + 1.8));
            Vec3 stands = free ? at : open.stream().min(Comparator.comparingDouble(at::distanceToSqr)).orElse(at);
            chair.setPos(seat(stands));
            mark(GroundMark.circle(level, GroundMark.Form.REFUGE, stands, ability.radius(), MusicalChairs.GRACE - 1));
        }
        tell(level, SIT);
        mob.playSound(SoundEvents.ANVIL_LAND, 2, 1.6F);
        mob.playSound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 3, 0.6F);
    }

    private boolean sitsOn(LivingEntity somebody, FinaleProp chair) {
        return isWithin(somebody, chair.position(), ability.radius());
    }

    private void sit(ServerLevel level, int round) {
        boolean lostHisThrone = false;
        for (LivingEntity foe : foes(level)) {
            if (chairs.stream().noneMatch(chair -> sitsOn(foe, chair))) {
                hurt(level, foe);
                burst(level, foe.getBoundingBox().getCenter(), 24, 0.4);
            }
            lostHisThrone |= chairs.stream().anyMatch(chair -> chair.look().equals(THRONE) && sitsOn(foe, chair));
        }
        burst(level, middle.add(0, 0.6, 0), 60, RING / 2);
        mob.playSound(SoundEvents.FIRECHARGE_USE, 2, 0.7F);
        if (game.isLast(round)) {
            if (lostHisThrone) {
                tell(level, TAKEN);
            }
            boss.stagger(MusicalChairs.reels(lostHisThrone, ability.specials().stun()));
            return;
        }
        setOut(level, round + 1);
        if (game.isLast(round + 1)) {
            tell(level, LAST);
        }
    }

    @Override
    void end(ServerLevel level) {
        super.end(level);
        chairs.forEach(FinaleProp::discard);
        chairs.clear();
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
