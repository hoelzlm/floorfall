package dev.crawlmode.magic;

import dev.crawlmode.combat.Show;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerLevel;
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

    public static void gesture(ServerLevel level, LivingEntity caster, int colour) {
        for (int i = 0; i < RUNES; i++) {
            Vec3 out = Show.onCircle(i, RUNES);
            Vec3 around = new Vec3(-out.z, 0, out.x);
            Show.drift(level, rune(colour), caster.position().add(out.scale(RUNE_RING)).add(0, 0.2, 0),
                    around.scale(0.06).add(0, 0.07, 0));
        }
        Show.puff(level, mote(colour), hand(caster), 6, 0.08, 0.03);
    }

    static Vec3 hand(LivingEntity caster) {
        Vec3 look = caster.getLookAngle();
        return caster.getEyePosition().add(look.scale(0.9)).add(look.cross(new Vec3(0, 1, 0)).scale(0.4)).add(0, -0.35, 0);
    }
}
