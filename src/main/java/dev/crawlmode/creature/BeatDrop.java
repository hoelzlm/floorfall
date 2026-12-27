package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.rail.FourBeats;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class BeatDrop extends Signature {
    private static final double WIDE_AS_THE_LAIR = 10;
    private static final double TOSS = 0.25;

    private FourBeats song;
    private boolean struck;

    BeatDrop(BossDriver boss, Ability ability) {
        super(boss, ability);
    }

    @Override
    void windUp(ServerLevel level, int tick) {
        if (tick == 0) {
            song = FourBeats.of(ability);
        }
        song.countedAt(tick).ifPresent(count -> {
            say(level, Component.translatable("crawlmode.boss.beats.count", count + 1));
            mob.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 3, 1);
        });
        ahead(level, tick);
    }

    @Override
    void strike(ServerLevel level) {
        play(level, ability.windup());
    }

    @Override
    void sustain(ServerLevel level, int tick) {
        play(level, ability.windup() + tick);
        if (tick == ability.active() - 1 && !struck) {
            boss.stagger(ability.specials().stun());
        }
    }

    private void ahead(ServerLevel level, int tick) {
        for (int beat = 0; beat < song.beats(); beat++) {
            if (tick == song.fallsAt(beat) - song.spacing()) {
                mark(GroundMark.circle(level, GroundMark.Form.CIRCLE, floorCentre(), WIDE_AS_THE_LAIR, song.spacing()));
            }
        }
    }

    private void play(ServerLevel level, int tick) {
        ahead(level, tick);
        song.beatAt(tick).ifPresent(beat -> drop(level, beat));
    }

    private void drop(ServerLevel level, int beat) {
        say(level, Component.translatable("crawlmode.boss.beats.jump"));
        mob.playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, 0.6F);
        mob.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.6F);
        for (ServerPlayer crawler : crawlers(level)) {
            if (FourBeats.isSpared(crawler.onGround(), crawler.getY() - boss.floorHeight())) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, crawler.getX(), crawler.getY(), crawler.getZ(), 6, 0.4, 0.1, 0.4, 0);
            } else if (hurt(level, crawler)) {
                struck = true;
                RuinActs.fling(crawler, new Vec3(0, TOSS, 0));
            }
        }
        for (var spot : boss.openSpots(level)) {
            if ((spot.x() + spot.z() + beat) % 2 == 0) {
                burst(level, on(spot).add(0, 0.2, 0), 2, 0.3);
            }
        }
    }

    private Vec3 floorCentre() {
        Lair lair = boss.lair();
        return new Vec3(lair.centreX(), boss.floorHeight(), lair.centreZ());
    }

    private void say(ServerLevel level, Component notice) {
        crawlers(level).forEach(crawler -> crawler.sendOverlayMessage(notice));
    }

    private List<ServerPlayer> crawlers(ServerLevel level) {
        return foes(level).stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
    }

    @Override
    boolean turnsWithItsTarget() {
        return true;
    }
}
