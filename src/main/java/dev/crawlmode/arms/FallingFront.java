package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.StageAbility;
import dev.crawlmode.engine.boss.Lane;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

record FallingFront(StageAbility.Front terms, Lane falls, Vec3 from, ServerLevel level, long landsAt) {
    private static final double TALL = 3;
    private static final int SPLINTERS = 80;

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getExistingData(Arms.FALLING_FRONT).filter(front -> front.level.getGameTime() >= front.landsAt)
                        .ifPresent(front -> front.land(crawler));
            }
        });
    }

    private void land(ServerPlayer crawler) {
        crawler.removeData(Arms.FALLING_FRONT);
        if (crawler.level() != level) {
            return;
        }
        double wide = Math.hypot(falls.length(), falls.halfWidth());
        for (LivingEntity monster : Targets.monstersInTheOpen(level, from, wide + 1)) {
            if (falls.covers(monster.getX(), monster.getZ(), monster.getBbWidth() / 2) && Math.abs(monster.getY() - from.y) <= TALL) {
                WeaponAbilities.strike(level, monster, crawler, crawler, terms.power());
                GlassJar.hold(monster, crawler, Clock.ticks(terms.seconds()));
            }
        }
        Vec3 middle = new Vec3(falls.x() + falls.towardsX() * falls.length() / 2, from.y - 1.3, falls.z() + falls.towardsZ() * falls.length() / 2);
        Show.puff(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), middle, SPLINTERS, falls.length() / 3, 0.2);
        Show.puff(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, middle, 20, falls.length() / 3, 0.02);
        Show.sound(crawler, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.4F, 0.6F);
    }
}
