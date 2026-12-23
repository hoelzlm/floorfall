package dev.crawlmode.magic;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class SpellShow {
    private static final int OPAQUE = 0xFF000000;
    private static final int RUNES = 10;
    private static final double RUNE_RING = 1.3;

    private SpellShow() {}

    static ParticleOptions rune(int colour) {
        return tinted(Magic.RUNE.get(), colour);
    }

    static ParticleOptions mote(int colour) {
        return tinted(Magic.MOTE.get(), colour);
    }

    private static ParticleOptions tinted(ParticleType<ColorParticleOption> type, int colour) {
        return ColorParticleOption.create(type, OPAQUE | colour);
    }

    public static void cloud(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    public static void drift(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 velocity) {
        level.sendParticles(particle, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1);
    }

    public static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        Vec3 path = to.subtract(from);
        int steps = Math.max(1, (int) Math.ceil(path.length() / step));
        for (int i = 0; i <= steps; i++) {
            cloud(level, particle, from.add(path.scale((double) i / steps)), 1, 0.05, 0);
        }
    }

    public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void gesture(ServerLevel level, LivingEntity caster, int colour) {
        for (int i = 0; i < RUNES; i++) {
            Vec3 out = onCircle(i, RUNES);
            Vec3 around = new Vec3(-out.z, 0, out.x);
            drift(level, rune(colour), caster.position().add(out.scale(RUNE_RING)).add(0, 0.2, 0),
                    around.scale(0.06).add(0, 0.07, 0));
        }
        cloud(level, mote(colour), hand(caster), 6, 0.08, 0.03);
    }

    static Vec3 hand(LivingEntity caster) {
        Vec3 look = caster.getLookAngle();
        return caster.getEyePosition().add(look.scale(0.9)).add(look.cross(new Vec3(0, 1, 0)).scale(0.4)).add(0, -0.35, 0);
    }

    public static Vec3 onCircle(int index, int of) {
        double angle = 2 * Math.PI * index / of;
        return new Vec3(Math.cos(angle), 0, Math.sin(angle));
    }
}
