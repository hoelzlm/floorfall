package dev.crawlmode.client.ending;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

record Dust(ClientLevel level, RandomSource random) {
    void trickle(BlockPos under, BlockState from) {
        if (from.getRenderShape() == RenderShape.MODEL) {
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, from), under.getX() + random.nextDouble(), under.getY() + 0.95,
                    under.getZ() + random.nextDouble(), 0, 0, 0);
        }
    }

    void burst(BlockState of, double x, double y, double z, int grains, double spread) {
        if (of.getRenderShape() != RenderShape.MODEL) {
            return;
        }
        BlockParticleOption grain = new BlockParticleOption(ParticleTypes.BLOCK, of);
        for (int i = 0; i < grains; i++) {
            level.addParticle(grain, x + spread * (random.nextDouble() - 0.5), y + 0.2 * random.nextDouble(), z + spread * (random.nextDouble() - 0.5),
                    0.3 * (random.nextDouble() - 0.5), 0.15 + 0.3 * random.nextDouble(), 0.3 * (random.nextDouble() - 0.5));
        }
    }

    void cloud(double x, double y, double z, int puffs, double spread) {
        for (int i = 0; i < puffs; i++) {
            double turn = random.nextDouble() * Math.TAU;
            level.addParticle(ParticleTypes.DUST_PLUME, x + spread * Math.cos(turn) * random.nextDouble(), y + 0.2, z + spread * Math.sin(turn) * random.nextDouble(),
                    0.08 * Math.cos(turn), 0.06 + 0.06 * random.nextDouble(), 0.08 * Math.sin(turn));
        }
    }
}
