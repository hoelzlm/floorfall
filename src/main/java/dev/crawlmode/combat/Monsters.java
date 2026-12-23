package dev.crawlmode.combat;

import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Factions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class Monsters {
    private Monsters() {}

    public static boolean isMonster(Entity entity) {
        boolean pet = entity instanceof OwnableEntity ownable && ownable.getOwnerReference() != null;
        return entity instanceof LivingEntity && !(entity instanceof Player) && !pet
                && (entity instanceof Enemy || entity.entityTags().contains(Factions.MOB_TAG));
    }

    public static boolean isBoss(Entity entity) {
        return entity.entityTags().stream().anyMatch(tag -> tag.startsWith(Bosses.MOB_TAG));
    }
}
