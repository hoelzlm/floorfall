package dev.crawlmode.hothouse;

import dev.crawlmode.combat.LoadedBlocks;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class SpringLeaves {
    public static final double THROW = 1.02;
    private static final double TOUCHES = 0.1;
    private static final int RESTS_TICKS = 12;

    private final Predicate<Level> grown;
    private final Map<UUID, Integer> thrownAt = new HashMap<>();

    private SpringLeaves(Predicate<Level> grown) {
        this.grown = grown;
    }

    public static void register(Predicate<Level> grown) {
        SpringLeaves leaves = new SpringLeaves(grown);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                leaves.tick(crawler);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> leaves.thrownAt.remove(event.getEntity().getUUID()));
    }

    private void tick(ServerPlayer crawler) {
        ServerLevel level = crawler.level();
        if (!grown.test(level) || crawler.isSpectator() || crawler.isShiftKeyDown() || crawler.getAbilities().flying) {
            return;
        }
        int now = level.getServer().getTickCount();
        BlockPos below = BlockPos.containing(crawler.getX(), crawler.getY() - TOUCHES, crawler.getZ());
        if (now - thrownAt.getOrDefault(crawler.getUUID(), now - RESTS_TICKS) < RESTS_TICKS
                || crawler.getY() - (below.getY() + 1) > TOUCHES || !LoadedBlocks.at(level, below).is(Blocks.SLIME_BLOCK)) {
            return;
        }
        thrownAt.put(crawler.getUUID(), now);
        crawler.setIgnoreFallDamageFromCurrentImpulse(true, crawler.position());
        crawler.setDeltaMovement(crawler.getDeltaMovement().multiply(1, 0, 1).add(0, THROW, 0));
        crawler.syncVelocity = true;
        level.playSound(null, below, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 1, 1.4F);
        level.sendParticles(ParticleTypes.COMPOSTER, crawler.getX(), crawler.getY() + 0.1, crawler.getZ(), 12, 0.4, 0.1, 0.4, 0.05);
    }
}
