package dev.crawlmode.combat;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class Show {
    private static final double LINE_STEP = 0.35;

    private Show() {}

    public static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void sound(Entity at, Holder<SoundEvent> sound, float volume, float pitch) {
        sound(at, sound.value(), volume, pitch);
    }

    public static void puff(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    public static void drift(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 velocity) {
        level.sendParticles(particle, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
    }

    public static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to) {
        line(level, particle, from, to, LINE_STEP, 0);
    }

    public static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step, double spread) {
        Vec3 path = to.subtract(from);
        int steps = Math.max(1, (int) Math.ceil(path.length() / step));
        for (int i = 0; i <= steps; i++) {
            puff(level, particle, from.add(path.scale((double) i / steps)), 1, spread, 0);
        }
    }

    public static void ring(ServerLevel level, ParticleOptions particle, Vec3 centre, double radius) {
        int points = (int) Math.ceil(2 * Math.PI * radius / LINE_STEP);
        for (int i = 0; i < points; i++) {
            puff(level, particle, centre.add(onCircle(i, points).scale(radius)), 1, 0, 0);
        }
    }

    public static Vec3 onCircle(int index, int of) {
        double angle = 2 * Math.PI * index / of;
        return new Vec3(Math.cos(angle), 0, Math.sin(angle));
    }

    public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
