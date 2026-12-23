package dev.crawlmode.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;

final class TintedParticle extends SimpleAnimatedParticle {
    private boolean shrinks;

    private TintedParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, ColorParticleOption option,
            float size, int lifetime) {
        super(level, x, y, z, sprites, 0);
        setColor(option.getRed(), option.getGreen(), option.getBlue());
        this.quadSize = size * (0.8F + 0.4F * random.nextFloat());
        this.lifetime = lifetime + random.nextInt(lifetime / 2);
        this.hasPhysics = false;
    }

    static ParticleProvider<ColorParticleOption> runes(SpriteSet sprites) {
        return (option, level, x, y, z, xSpeed, ySpeed, zSpeed, random) -> {
            TintedParticle particle = new TintedParticle(level, x, y, z, sprites, option, 0.14F, 22);
            particle.setSprite(sprites.get(random));
            particle.setParticleSpeed(xSpeed, ySpeed, zSpeed);
            return particle;
        };
    }

    static ParticleProvider<ColorParticleOption> motes(SpriteSet sprites) {
        return (option, level, x, y, z, xSpeed, ySpeed, zSpeed, random) -> {
            TintedParticle particle = new TintedParticle(level, x, y, z, sprites, option, 0.08F, 14);
            particle.shrinks = true;
            particle.setParticleSpeed(xSpeed, ySpeed, zSpeed);
            return particle;
        };
    }

    @Override
    public void setSpriteFromAge(SpriteSet sprites) {
        if (shrinks) {
            super.setSpriteFromAge(sprites);
        }
    }
}
