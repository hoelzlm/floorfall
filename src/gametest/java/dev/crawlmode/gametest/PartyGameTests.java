package dev.crawlmode.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;

public final class PartyGameTests {
    private PartyGameTests() {}

    @CrawlGameTest
    public static void twoCrawlersFormAPartyThroughTheCommands(GameTestHelper helper) {
        ServerPlayer founder = MockCrawlers.join(helper);
        ServerPlayer friend = MockCrawlers.join(helper);
        String name = "Act " + founder.getGameProfile().name().substring(5);

        command(founder, "party create " + name);
        command(founder, "party invite " + friend.getGameProfile().name());
        command(friend, "party accept");
        command(friend, "p hello there");

        helper.assertTrue(heard(founder, "[Party] <" + friend.getGameProfile().name() + "> hello there"),
                Component.literal("The founder hears their mate"));
        command(founder, "party list");
        helper.assertTrue(heard(founder, name + " (2/10)"), Component.literal("Both are in the Party"));
        command(friend, "party leave");
        command(founder, "party leave");
        helper.succeed();
    }

    private static void command(ServerPlayer crawler, String command) {
        crawler.level().getServer().getCommands().performPrefixedCommand(crawler.createCommandSourceStack(), command);
    }

    private static boolean heard(ServerPlayer crawler, String line) {
        return MockCrawlers.packets(crawler, ClientboundSystemChatPacket.class).stream()
                .anyMatch(packet -> packet.content().getString().equals(line));
    }
}
