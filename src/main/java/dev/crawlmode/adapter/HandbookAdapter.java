package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.handbook.HandbookPage;
import dev.crawlmode.engine.handbook.HandbookPart;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class HandbookAdapter {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final String ID = "handbook";
    private static final String TITLE = "Contestant's Handbook";
    private static final String AUTHOR = "the Host";
    private static final int TITLES_ON_A_PAGE = 12;

    private static final DeferredItem<Item> BOOK =
            DeferredItem.createItem(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, ID));

    private HandbookAdapter() {}

    static void register(IEventBus modBus, Consumer<Event> events) {
        ITEMS.registerItem(ID, properties -> new HandbookItem(events, properties.stacksTo(1).rarity(Rarity.UNCOMMON)));
        ITEMS.register(modBus);
    }

    private static final class HandbookItem extends Item {
        private final Consumer<Event> events;

        HandbookItem(Consumer<Event> events, Item.Properties properties) {
            super(properties);
            this.events = events;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer reader) {
                events.accept(new Event.HandbookOpened(reader.getUUID()));
            }
            return InteractionResult.SUCCESS;
        }
    }

    static void give(MinecraftServer server, Effect.GiveHandbook give) {
        ServerPlayer player = server.getPlayerList().getPlayer(give.crawler());
        if (player != null && !player.getInventory().contains(held -> held.is(BOOK))) {
            Inventories.giveOrDrop(player, BOOK.toStack());
        }
    }

    static void show(MinecraftServer server, Effect.ShowHandbook show) {
        ServerPlayer reader = server.getPlayerList().getPlayer(show.crawler());
        if (reader == null) {
            return;
        }
        Stream.of(InteractionHand.values()).filter(hand -> reader.getItemInHand(hand).is(BOOK)).findFirst().ifPresent(hand -> {
            ItemStack held = reader.getItemInHand(hand);
            held.set(DataComponents.WRITTEN_BOOK_CONTENT, content(show.pages()));
            reader.containerMenu.broadcastChanges();
            reader.openItemGui(held, hand);
        });
    }

    static WrittenBookContent content(List<HandbookPage> pages) {
        int contentsPages = Math.ceilDiv(pages.size(), TITLES_ON_A_PAGE);
        List<Component> written = new ArrayList<>();
        for (int first = 0; first < pages.size(); first += TITLES_ON_A_PAGE) {
            MutableComponent contents = title("Contents");
            for (int i = first; i < Math.min(pages.size(), first + TITLES_ON_A_PAGE); i++) {
                int number = contentsPages + i + 1;
                contents.append("\n").append(Component.literal(pages.get(i).title()).withStyle(style -> style
                        .withColor(ChatFormatting.DARK_BLUE).withClickEvent(new ClickEvent.ChangePage(number))));
            }
            written.add(contents);
        }
        pages.forEach(page -> {
            MutableComponent text = title(page.title());
            page.paragraphs().forEach(paragraph -> {
                text.append("\n");
                paragraph.forEach(part -> text.append(component(part)));
            });
            written.add(text);
        });
        return new WrittenBookContent(Filterable.passThrough(TITLE), AUTHOR, 0,
                written.stream().map(Filterable::passThrough).toList(), true);
    }

    private static MutableComponent title(String title) {
        return Component.empty().append(Component.literal(title).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD))
                .append("\n");
    }

    private static Component component(HandbookPart part) {
        return switch (part) {
            case HandbookPart.Words words -> Component.literal(words.text());
            case HandbookPart.Key key -> Component.keybind(key.key()).withStyle(ChatFormatting.DARK_BLUE);
            case HandbookPart.Name name -> Component.translatable(name.key()).withStyle(ChatFormatting.DARK_PURPLE);
        };
    }
}
