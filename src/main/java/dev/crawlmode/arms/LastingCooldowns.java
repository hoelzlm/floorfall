package dev.crawlmode.arms;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class LastingCooldowns {
    private static final String TAG = Arms.id("cooldowns").toString();

    private LastingCooldowns() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(LastingCooldowns::onLogin);
    }

    static void remember(ServerPlayer crawler, ItemStack stack, int ticks) {
        CompoundTag until = crawler.getPersistentData().getCompoundOrEmpty(TAG);
        until.putLong(crawler.getCooldowns().getCooldownGroup(stack).toString(), now(crawler) + ticks);
        crawler.getPersistentData().put(TAG, until);
    }

    static void forget(ServerPlayer crawler, ItemStack stack) {
        remember(crawler, stack, 0);
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer crawler) {
            CompoundTag until = crawler.getPersistentData().getCompoundOrEmpty(TAG);
            for (String group : until.keySet()) {
                int left = (int) (until.getLongOr(group, 0) - now(crawler));
                if (left > 0) {
                    crawler.getCooldowns().addCooldown(Identifier.parse(group), left);
                }
            }
        }
    }

    private static long now(ServerPlayer crawler) {
        return crawler.level().getServer().overworld().getGameTime();
    }
}
