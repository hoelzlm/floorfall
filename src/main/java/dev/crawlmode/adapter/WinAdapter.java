package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.feat.Credits;
import dev.crawlmode.finale.Celebration;
import dev.crawlmode.network.CreditsPayload;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class WinAdapter {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrawlMode.MOD_ID);
    private static final DeferredItem<Item> CUP = ITEMS.registerSimpleItem("winners_cup",
            properties -> properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    private static final int BOWS_UNHARMED_FOR = 900;
    private static final int UNTOUCHABLE = 4;

    private WinAdapter() {}

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        Celebration.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(CrawlMode.PROTOCOL_VERSION)
                .playToClient(CreditsPayload.TYPE, CreditsPayload.CODEC));
    }

    static void showWinScreen(MinecraftServer server, Effect.ShowWinScreen win) {
        ServerPlayer winner = server.getPlayerList().getPlayer(win.crawler());
        if (winner == null) {
            return;
        }
        title(winner, Component.translatable("message.crawlmode.win.title"),
                Component.translatable("message.crawlmode.win.subtitle", win.credits().place()));
        Inventories.giveOrDrop(winner, engraved(winner, win.credits()));
        winner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, BOWS_UNHARMED_FOR, UNTOUCHABLE, false, false));
        Celebration.start(winner);
        PacketDistributor.sendToPlayer(winner, new CreditsPayload(win.credits()));
    }

    private static ItemStack engraved(ServerPlayer winner, Credits credits) {
        ItemStack cup = CUP.toStack();
        cup.set(DataComponents.LORE, new ItemLore(Stream.<Component>of(
                Component.translatable("item.crawlmode.winners_cup.name", winner.getName()),
                Component.translatable("item.crawlmode.winners_cup.place", credits.place(), credits.level()),
                Component.translatable("item.crawlmode.winners_cup.kills", credits.kills(), credits.bosses()))
                .<Component>map(line -> line.copy().withStyle(style -> style.withColor(ChatFormatting.GOLD).withItalic(false))).toList()));
        return cup;
    }

    private static void title(ServerPlayer player, Component title, Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        player.connection.send(new ClientboundSetTitleTextPacket(title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
    }

    static void tell(MinecraftServer server, Effect.TellOfAWin told) {
        ServerPlayer winner = server.getPlayerList().getPlayer(told.winner());
        if (winner != null) {
            HostLine line = new HostLine(told.line().topic(), told.line().text().replace(Effect.TellOfAWin.NAME, winner.getScoreboardName()));
            present(server, told.hearers()).forEach(hearer -> HostChat.announce(hearer, line));
        }
    }

    static void endTheSeason(MinecraftServer server, Effect.EndTheSeason end) {
        present(server, end.winners()).forEach(Celebration::startTheGrandFinale);
    }

    private static Stream<ServerPlayer> present(MinecraftServer server, List<UUID> crawlers) {
        return crawlers.stream().map(server.getPlayerList()::getPlayer).filter(player -> player != null);
    }
}
