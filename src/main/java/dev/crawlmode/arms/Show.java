package dev.crawlmode.arms;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class Show {
    private static final double LINE_STEP = 0.35;

    private Show() {}

    static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    static void sound(Entity at, Holder<SoundEvent> sound, float volume, float pitch) {
        sound(at, sound.value(), volume, pitch);
    }

    static void puff(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        int steps = Math.max(1, (int) Math.ceil(path.length() / LINE_STEP));
        for (int i = 0; i <= steps; i++) {
            puff(level, particle, from.add(path.scale((double) i / steps)), 1, 0, 0);
        }
    }

    static void ring(ServerLevel level, ParticleOptions particle, Vec3 centre, double radius) {
        int points = (int) Math.ceil(2 * Math.PI * radius / LINE_STEP);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            puff(level, particle, centre.add(radius * Math.cos(angle), 0, radius * Math.sin(angle)), 1, 0, 0);
        }
    }
}
