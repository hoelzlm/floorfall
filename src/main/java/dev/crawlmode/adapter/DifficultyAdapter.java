package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.creature.Allegiance;
import dev.crawlmode.engine.settings.Difficulty;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class DifficultyAdapter {
    private static final Identifier HEALTH = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "difficulty");

    private DifficultyAdapter() {}

    static void register(Supplier<Optional<Difficulty>> difficulty) {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob && ofTheCrawl(mob)) {
                difficulty.get().ifPresent(chosen -> toughen(mob, chosen));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            difficulty.get().ifPresent(chosen -> event.setAmount(
                    taken(event.getEntity(), dealt(event.getSource(), event.getAmount(), chosen))));
        });
    }

    static float dealt(DamageSource source, float amount, Difficulty difficulty) {
        Entity attacker = source.getEntity();
        return attacker != null && ofTheCrawl(attacker) ? amount * (float) difficulty.damageFactor() : amount;
    }

    static float taken(LivingEntity victim, float amount) {
        AttributeInstance health = victim.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier factor = health == null || !ofTheCrawl(victim) ? null : health.getModifier(HEALTH);
        double wanted = factor == null ? 0 : health.getBaseValue() * (1 + factor.amount());
        return wanted > health.getValue() ? (float) (amount * health.getValue() / wanted) : amount;
    }

    private static boolean ofTheCrawl(Entity entity) {
        return Allegiance.factionOf(entity).isPresent();
    }

    static void toughen(Mob mob, Difficulty difficulty) {
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health == null || health.hasModifier(HEALTH)) {
            return;
        }
        float share = mob.getHealth() / mob.getMaxHealth();
        health.addPermanentModifier(new AttributeModifier(HEALTH, difficulty.healthFactor() - 1,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        mob.setHealth(share * mob.getMaxHealth());
    }
}
