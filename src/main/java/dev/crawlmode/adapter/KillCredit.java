package dev.crawlmode.adapter;

import dev.crawlmode.creature.Allegiance;
import dev.crawlmode.engine.party.Parties;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class KillCredit {
    private KillCredit() {}

    static Set<UUID> near(LivingEntity victim) {
        return victim.level().players().stream()
                .filter(player -> !player.isSpectator() && player.distanceTo(victim) <= Parties.SHARING_BLOCKS)
                .map(Player::getUUID).collect(Collectors.toSet());
    }

    static Optional<ServerPlayer> of(LivingDeathEvent event) {
        if (Allegiance.isUnpaid(event.getEntity())) {
            return Optional.empty();
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            return Optional.of(player);
        }
        return event.getEntity().getKillCredit() instanceof ServerPlayer player ? Optional.of(player) : Optional.empty();
    }
}
