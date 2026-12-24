package dev.crawlmode.creature;

import dev.crawlmode.engine.garden.Daylight;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public final class ShadeCreature extends StillCreature {
    private static final int WITHERS_EVERY = 10;
    private static final float WITHERS_BY = 0.15F;

    public ShadeCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % WITHERS_EVERY == 0 && Daylight.withers(level.getBrightness(LightLayer.SKY, blockPosition()))) {
            level.sendParticles(ParticleTypes.WHITE_SMOKE, getX(), getY() + getBbHeight(), getZ(), 6, 0.2, 0.1, 0.2, 0.02);
            damageCooldownTime = 0;
            hurtServer(level, level.damageSources().dryOut(), getMaxHealth() * WITHERS_BY);
        }
    }
}
