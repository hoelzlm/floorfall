package dev.crawlmode.creature;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class SendOff {
    public static final int TICKS = 60;
    private static final int BURSTS_EVERY = 8;
    private static final byte DEATH_POOF = 60;

    private SendOff() {}

    static void tick(ServerLevel level, CrawlCreature boss) {
        Vec3 heart = boss.getBoundingBox().getCenter();
        if (boss.deathTime >= TICKS) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, heart.x, heart.y, heart.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, heart.x, heart.y, heart.z, 120, 0.8, 1, 0.8, 0.5);
            level.playSound(null, heart.x, heart.y, heart.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2, 0.7F);
            level.playSound(null, heart.x, heart.y, heart.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.HOSTILE, 1, 1);
            level.broadcastEntityEvent(boss, DEATH_POOF);
            boss.remove(Entity.RemovalReason.KILLED);
        } else if (boss.deathTime % BURSTS_EVERY == 0) {
            Vec3 at = new Vec3(boss.getRandomX(0.6), boss.getRandomY(), boss.getRandomZ(0.6));
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.7F, 1.4F);
        }
    }
}
