package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Factions;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class Muster {
    private Muster() {}

    public static void outfit(Mob mob, String name, int health, int damage) {
        mob.setCustomName(Component.literal(name));
        mob.setCustomNameVisible(true);
        mob.setPersistenceRequired();
        stat(mob, Attributes.MAX_HEALTH, health);
        mob.setHealth(health);
        stat(mob, Attributes.ATTACK_DAMAGE, damage);
        mob.addTag(Factions.MOB_TAG);
    }

    private static void stat(Mob mob, Holder<Attribute> attribute, double value) {
        var instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }
}
