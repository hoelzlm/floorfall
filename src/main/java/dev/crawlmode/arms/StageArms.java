package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.StageAbility;
import dev.crawlmode.engine.boss.Lane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class StageArms {
    private static final double AT_ARMS_LENGTH = 0.8;

    private StageArms() {}

    static boolean perform(StageAbility ability, ServerLevel level, ServerPlayer crawler) {
        switch (ability) {
            case StageAbility.Replay replay -> Take.roll(level, crawler, replay);
            case StageAbility.Front front -> raise(front, level, crawler);
        }
        return true;
    }

    private static void raise(StageAbility.Front front, ServerLevel level, ServerPlayer crawler) {
        Vec3 ahead = Vec3.directionFromRotation(0, crawler.getYRot());
        Vec3 foot = crawler.position().add(ahead.scale(AT_ARMS_LENGTH));
        Lane falls = new Lane(foot.x, foot.z, ahead.x, ahead.z, front.reach(), front.halfWidth());
        int ticks = Clock.ticks(StageAbility.Front.FALLS_FOR);
        GroundMark.facade(level, falls, crawler.getY(), ticks);
        crawler.setData(Arms.FALLING_FRONT, new FallingFront(front, falls, crawler.getEyePosition(), level, level.getGameTime() + ticks));
        Show.sound(crawler, SoundEvents.WOODEN_DOOR_OPEN, 1.4F, 0.5F);
    }
}
