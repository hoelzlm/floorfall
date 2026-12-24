package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.lootbox.LootBoxShow;
import dev.crawlmode.lootbox.LootBoxShows;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class LootBoxAdapter {
    static final String TABLES_RESOURCE = "/data/crawlmode/loot/tables.txt";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final Map<LootTier, DeferredItem<Item>> BOXES = new EnumMap<>(LootTier.class);

    private LootBoxAdapter() {}

    static void register(IEventBus modBus, Consumer<Event> events) {
        for (LootTier tier : LootTier.values()) {
            BOXES.put(tier, ITEMS.registerItem(tier.key() + "_loot_box",
                    props -> new LootBoxItem(tier, events, props)));
        }
        ITEMS.register(modBus);
        LootBoxShows.register(modBus);
    }

    static ItemStack stack(LootTier tier) {
        return new ItemStack(BOXES.get(tier).get());
    }

    static void give(MinecraftServer server, Effect.GiveLootBox box) {
        ServerPlayer player = server.getPlayerList().getPlayer(box.crawler());
        if (player != null) {
            Inventories.giveAsideOrDrop(player, stack(box.tier()));
        }
    }

    static void consume(MinecraftServer server, Effect.ConsumeLootBox consume) {
        ServerPlayer player = server.getPlayerList().getPlayer(consume.crawler());
        if (player == null || player.getAbilities().instabuild) {
            return;
        }
        Item box = BOXES.get(consume.tier()).get();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(box)) {
                stack.shrink(1);
                return;
            }
        }
    }

    private static final class LootBoxItem extends Item {
        private final LootTier tier;
        private final Consumer<Event> events;

        LootBoxItem(LootTier tier, Consumer<Event> events, Item.Properties props) {
            super(props.stacksTo(64).component(DataComponents.LORE,
                    new ItemLore(List.of(Component.translatable("item.crawlmode.loot_box.desc")))));
            this.tier = tier;
            this.events = events;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide() || !(player instanceof ServerPlayer crawler)) {
                return InteractionResult.SUCCESS;
            }
            events.accept(new Event.LootBoxOpened(crawler.getUUID(), tier));
            return InteractionResult.SUCCESS;
        }

        @Override
        public Component getName(ItemStack stack) {
            return super.getName(stack).copy().withColor(tier.colour());
        }
    }

    static LootTables loadTables() {
        try (InputStream in = LootBoxAdapter.class.getResourceAsStream(TABLES_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + TABLES_RESOURCE);
            }
            return LootTables.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void open(MinecraftServer server, Effect.LootBoxOpening opening) {
        withPlayer(server, opening.crawler(), player -> LootBoxShow.open(player, opening.tier(), opening.ticksToFirstPrize()));
    }

    static void burst(MinecraftServer server, Effect.LootBoxBursts bursts) {
        withPlayer(server, bursts.crawler(), player -> LootBoxShow.burst(player, bursts.tier()));
    }

    static void reveal(MinecraftServer server, Effect.RevealPrize reveal) {
        withPlayer(server, reveal.crawler(), player -> {
            ItemStack prize = stackFor(server, reveal.prize());
            LootBoxShow.of(player).ifPresent(show -> show.reveal(prize, reveal.last()));
            handPrize(player, prize);
        });
    }

    static void handOut(MinecraftServer server, Effect.HandOutPrizes rest) {
        withPlayer(server, rest.crawler(), player -> {
            LootBoxShow.of(player).ifPresent(LootBoxShow::hurry);
            List<ItemStack> prizes = rest.prizes().stream().map(prize -> stackFor(server, prize)).toList();
            player.sendSystemMessage(Component.translatable("message.crawlmode.loot_box.rest", ComponentUtils.formatList(prizes,
                    prize -> Component.literal(prize.getCount() + "x ").append(prize.getStyledHoverName()))));
            prizes.forEach(prize -> handPrize(player, prize));
        });
    }

    private static void withPlayer(MinecraftServer server, UUID crawler, Consumer<ServerPlayer> action) {
        ServerPlayer player = server.getPlayerList().getPlayer(crawler);
        if (player != null) {
            action.accept(player);
        }
    }

    private static void handPrize(ServerPlayer player, ItemStack prize) {
        if (!prize.isEmpty() && !player.getInventory().add(prize)) {
            ItemEntity dropped = player.spawnAtLocation(player.level(), prize);
            if (dropped != null) {
                dropped.setUnlimitedLifetime();
                dropped.setTarget(player.getUUID());
            }
        }
    }

    static void grant(MinecraftServer server, Effect.GrantLoot grant) {
        handItems(server, grant.crawler(), grant.items());
    }

    static void handItems(MinecraftServer server, UUID crawler, List<LootItem> items) {
        ServerPlayer player = server.getPlayerList().getPlayer(crawler);
        if (player == null) {
            return;
        }
        for (LootItem item : items) {
            ItemStack stack = stackFor(server, item);
            if (!stack.isEmpty()) {
                Inventories.giveOrDrop(player, stack);
            }
        }
    }

    static ItemStack stackFor(MinecraftServer server, LootItem item) {
        if (item.kind() == LootItem.Kind.AID) {
            return AidAdapter.stack(item.id(), item.count());
        }
        ItemStack stack = ItemStacks.of(item.id(), item.count()).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) {
            return stack;
        }
        var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        item.enchants().forEach((enchantId, level) ->
                enchantments.get(ResourceKey.create(
                                Registries.ENCHANTMENT, Identifier.parse(enchantId)))
                        .ifPresent((Holder.Reference<Enchantment> e) -> stack.enchant(e, level)));
        return stack;
    }
}
