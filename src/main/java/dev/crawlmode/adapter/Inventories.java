package dev.crawlmode.adapter;

import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class Inventories {
    private Inventories() {}

    static void giveAsideOrDrop(ServerPlayer player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        if (inventory.getFreeSlot() == inventory.getSelectedSlot() && inventory.getSlotWithRemainingSpace(stack) < 0) {
            List<ItemStack> slots = inventory.getNonEquipmentItems();
            OptionalInt aside = IntStream.range(0, slots.size())
                    .filter(slot -> slot != inventory.getSelectedSlot() && slots.get(slot).isEmpty()).findFirst();
            if (aside.isPresent()) {
                inventory.setItem(aside.getAsInt(), stack);
                return;
            }
        }
        giveOrDrop(player, stack);
    }

    static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && player.level() instanceof ServerLevel level) {
            player.spawnAtLocation(level, stack);
        }
    }
}
