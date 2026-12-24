package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.GardenAbility;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

record GlassJar(GardenAbility.Jar terms, ServerPlayer crawler, long burstsAt) {
    private static final double ROOM = 0.6;
    private static final int FALLS_TICKS = 6;

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (event.getEntity() instanceof LivingEntity monster && monster.level() instanceof ServerLevel level) {
                monster.getExistingData(Arms.GLASS_JAR).filter(jar -> level.getGameTime() >= jar.burstsAt)
                        .ifPresent(jar -> jar.burst(level, monster));
            }
        });
    }

    static void hold(LivingEntity monster, ServerPlayer crawler, int ticks) {
        if (!Monsters.isBoss(monster)) {
            monster.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, GardenAbility.Jar.SLOWNESS_LEVEL - 1), crawler);
        }
    }

    static void over(ServerLevel level, LivingEntity monster, ServerPlayer crawler, GardenAbility.Jar terms) {
        int ticks = Monsters.isBoss(monster) ? 0 : Clock.ticks(terms.seconds());
        GlassJar jar = new GlassJar(terms, crawler, level.getGameTime() + ticks);
        if (ticks == 0) {
            jar.burst(level, monster);
            return;
        }
        monster.setData(Arms.GLASS_JAR, jar);
        hold(monster, crawler, ticks);
        monster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, GardenAbility.Jar.WEAKNESS_LEVEL - 1), crawler);
        GroundMark.jar(level, monster.position(), monster.getBbWidth() / 2 + ROOM, monster.getBbHeight() + ROOM, FALLS_TICKS, ticks);
        Show.sound(monster, SoundEvents.GLASS_PLACE, 1.2F, 0.7F);
        Show.sound(monster, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.6F);
    }

    private void burst(ServerLevel level, LivingEntity monster) {
        monster.removeData(Arms.GLASS_JAR);
        Vec3 middle = Targets.middle(monster);
        Targets.monstersInTheOpen(level, middle, terms.shards()).forEach(near ->
                WeaponAbilities.strike(level, near, crawler, crawler, terms.power()));
        Show.puff(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), middle, 70, 0.6, 0.3);
        Show.sound(monster, SoundEvents.GLASS_BREAK, 1.4F, 0.8F);
    }
}
