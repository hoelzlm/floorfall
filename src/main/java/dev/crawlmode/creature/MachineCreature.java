package dev.crawlmode.creature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class MachineCreature extends CrawlCreature {
    private static final int SMOKE_EVERY = 4;

    public MachineCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && !effect.is(MobEffects.HUNGER) && super.canBeAffected(effect);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COPPER_STEP, 0.4F, 1.4F * traits().pitch());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && getHealth() < getMaxHealth() / 2 && tickCount % SMOKE_EVERY == 0) {
            level().addParticle(ParticleTypes.SMOKE, getRandomX(0.4), getY(0.8), getRandomZ(0.4), 0, 0.05, 0);
        }
    }
}
