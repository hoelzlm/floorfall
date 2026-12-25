package dev.crawlmode.mercy;

import dev.crawlmode.magic.Hexes;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;

public final class Culprits {
    private static final String TAG = "crawlmode.culprit.";
    private static final int LONGEST_CHAIN = 4;

    private Culprits() {}

    public static Optional<UUID> behind(Entity entity) {
        return behind(entity, LONGEST_CHAIN);
    }

    static void mark(Entity entity, UUID crawler) {
        entity.addTag(TAG + crawler);
    }

    private static Optional<UUID> behind(Entity entity, int links) {
        if (entity == null || links == 0) {
            return Optional.empty();
        }
        if (entity instanceof Player) {
            return Optional.of(entity.getUUID());
        }
        return Hexes.hiredBy(entity)
                .or(() -> owner(entity, links))
                .or(() -> entity.entityTags().stream().filter(tag -> tag.startsWith(TAG))
                        .map(tag -> UUID.fromString(tag.substring(TAG.length()))).findFirst());
    }

    private static Optional<UUID> owner(Entity entity, int links) {
        return switch (entity) {
            case OwnableEntity owned when owned.getOwnerReference() != null -> Optional.of(owned.getOwnerReference().getUUID());
            case TraceableEntity traced -> behind(traced.getOwner(), links - 1);
            case LightningBolt bolt -> behind(bolt.getCause(), links - 1);
            default -> Optional.empty();
        };
    }
}
