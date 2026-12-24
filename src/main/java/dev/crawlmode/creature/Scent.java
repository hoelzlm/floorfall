package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

record Scent(Mob sprayer, Ability ability, long until) {
    static void spray(ServerLevel level, Mob sprayer, LivingEntity victim, Ability ability) {
        int ticks = ability.specials().lasts();
        victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0), sprayer);
        victim.setData(CreatureCombat.SCENT, new Scent(sprayer, ability, level.getGameTime() + ticks));
        excited(level, sprayer, victim, ability).forEach(bug -> {
            AbilityStrikes.applyEffects(sprayer, bug, ability);
            bug.setTarget(victim);
        });
        if (victim instanceof ServerPlayer crawler) {
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.hothouse.scented"));
        }
    }

    private static Iterable<Mob> excited(ServerLevel level, Mob sprayer, LivingEntity victim, Ability ability) {
        return level.getEntitiesOfClass(Mob.class, victim.getBoundingBox().inflate(ability.radius()),
                bug -> bug != sprayer && bug.isAlive() && Allegiance.sameFaction(sprayer, bug));
    }

    void tick(ServerLevel level, LivingEntity victim) {
        if (victim.isInWater()) {
            victim.removeEffect(MobEffects.GLOWING);
            excited(level, sprayer, victim, ability).forEach(bug ->
                    ability.effects().forEach(effect -> AbilityStrikes.effect(effect).ifPresent(bug::removeEffect)));
            level.sendParticles(ParticleTypes.SPLASH, victim.getX(), victim.getY() + 1, victim.getZ(), 30, 0.4, 0.5, 0.4, 0.1);
            if (victim instanceof ServerPlayer crawler) {
                crawler.sendOverlayMessage(Component.translatable("message.crawlmode.hothouse.washed"));
            }
            victim.removeData(CreatureCombat.SCENT);
        } else if (level.getGameTime() >= until) {
            victim.removeData(CreatureCombat.SCENT);
        }
    }
}
