package dev.crawlmode.creature;

import dev.crawlmode.engine.backlot.ShotList;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class ShotCall extends Signature {
    private static final int LIT_TICKS = 5;
    private static final int GLINTS = 60;

    private ShotList list;
    private boolean spoiled;

    ShotCall(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            List<StandingRoom.Spot> open = boss.openSpots(level);
            list = ShotList.of(IntStream.range(0, 4).mapToObj(quarter -> (int) open.stream()
                    .filter(spot -> ShotList.quarter(boss.lair(), spot.x() + 0.5, spot.z() + 0.5) == quarter).count()).toList(), mob.getRandom()::nextInt);
        }
        for (int shot = 0; shot < list.shots().size(); shot++) {
            if (list.isShown(shot, tick, ability.windup())) {
                show(level, shot, ability.windup() / list.shots().size() - 2);
                mob.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, 0.7F + 0.25F * shot);
                tell(level, Component.translatable(BacklotActs.NOTICE + "shot_shown", shot + 1).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    private void show(ServerLevel level, int shot, int ticks) {
        mark(GroundMark.lane(level, ShotList.frame(boss.lair(), list.shots().get(shot)), boss.floorHeight(), ticks));
    }

    @Override
    void strike(ServerLevel level) {
        take(level, 0);
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        int shot = list.shotAt(tick);
        if (shot > 0) {
            take(level, shot);
        }
    }

    private void take(ServerLevel level, int shot) {
        int quarter = list.shots().get(shot);
        for (LivingEntity victim : foes(level)) {
            if (ShotList.quarter(boss.lair(), victim.getX(), victim.getZ()) == quarter) {
                spoiled |= hurt(level, victim);
            }
        }
        show(level, shot, LIT_TICKS);
        Lane frame = ShotList.frame(boss.lair(), quarter);
        burst(level, new Vec3(frame.x(), boss.floorHeight() + 1.5, frame.z() + frame.length() / 2), GLINTS, frame.halfWidth() / 2);
        mob.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 2, 0.6F);
        mob.playSound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 2, 1.4F);
        tell(level, Component.translatable(BacklotActs.NOTICE + "shot_taken", shot + 1).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        if (shot == list.shots().size() - 1 && !spoiled) {
            boss.stagger(ability.specials().stun());
        }
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
