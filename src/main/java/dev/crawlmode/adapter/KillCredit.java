package dev.crawlmode.adapter;

import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class KillCredit {
    private KillCredit() {}

    static Optional<ServerPlayer> of(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            return Optional.of(player);
        }
        return event.getEntity().getKillCredit() instanceof ServerPlayer player ? Optional.of(player) : Optional.empty();
    }
}
