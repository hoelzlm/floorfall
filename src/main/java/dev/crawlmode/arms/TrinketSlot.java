package dev.crawlmode.arms;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Charm;
import dev.crawlmode.engine.arms.Trinket;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

public final class TrinketSlot {
    private TrinketSlot() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(TrinketSlot::dropWithTheRest);
    }

    public static ItemStack worn(Player crawler) {
        return crawler.getData(Arms.TRINKET);
    }

    static ItemStack exchange(ServerPlayer crawler, ItemStack trinket) {
        ItemStack before = worn(crawler);
        crawler.setData(Arms.TRINKET, trinket);
        if (!trinket.isEmpty()) {
            coolDown(crawler, trinket, Math.max(LastingCooldowns.left(crawler, trinket), Clock.ticks(Trinket.SETTLE_SECONDS)));
        }
        return before;
    }

    public static void takeOff(ServerPlayer crawler) {
        ItemStack before = exchange(crawler, ItemStack.EMPTY);
        if (!before.isEmpty() && !crawler.getInventory().add(before)) {
            crawler.spawnAtLocation(crawler.level(), before);
        }
    }

    static <T extends Charm> Optional<T> charm(Player crawler, Class<T> kind) {
        ItemStack worn = worn(crawler);
        return worn.getItem() instanceof TrinketItem item && kind.isInstance(item.trinket().charm())
                && crawler.isAlive() && !crawler.isSpectator() && !crawler.getCooldowns().isOnCooldown(worn)
                ? Optional.of(kind.cast(item.trinket().charm())) : Optional.empty();
    }

    static void coolDown(ServerPlayer crawler, double seconds) {
        coolDown(crawler, worn(crawler), Clock.ticks(seconds));
    }

    private static void coolDown(ServerPlayer crawler, ItemStack trinket, int ticks) {
        crawler.getCooldowns().addCooldown(trinket, ticks);
        LastingCooldowns.remember(crawler, trinket, ticks);
    }

    private static void dropWithTheRest(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer crawler && !worn(crawler).isEmpty()
                && !crawler.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
            ItemEntity dropped = new ItemEntity(crawler.level(), crawler.getX(), crawler.getY(), crawler.getZ(), worn(crawler));
            dropped.setDefaultPickUpDelay();
            crawler.setData(Arms.TRINKET, ItemStack.EMPTY);
            event.getDrops().add(dropped);
        }
    }
}
