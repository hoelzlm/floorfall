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

    static int left(ServerPlayer crawler, ItemStack stack) {
        CompoundTag until = crawler.getPersistentData().getCompoundOrEmpty(TAG);
        return (int) Math.max(0, until.getLongOr(crawler.getCooldowns().getCooldownGroup(stack).toString(), 0) - now(crawler));
    }

    static boolean shorten(ServerPlayer crawler, ItemStack stack, int ticks) {
        int left = left(crawler, stack);
        if (left <= 0) {
            return false;
        }
        int then = Math.max(0, left - ticks);
        remember(crawler, stack, then);
        if (then > 0) {
            crawler.getCooldowns().addCooldown(stack, then);
        } else {
            crawler.getCooldowns().removeCooldown(crawler.getCooldowns().getCooldownGroup(stack));
        }
        return true;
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
