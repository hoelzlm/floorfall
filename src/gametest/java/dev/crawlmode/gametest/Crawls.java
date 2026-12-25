package dev.crawlmode.gametest;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class Crawls {
    private Crawls() {}

    public static void apocalypse(MinecraftServer server) {
        run(server.createCommandSourceStack(), "crawl apocalypse now");
    }

    public static void callTheApocalypse(MinecraftServer server) {
        run(server.createCommandSourceStack(), "crawl apocalypse");
    }

    public static void die(ServerPlayer crawler) {
        MockCrawlers.arrive(crawler);
        crawler.hurtServer(crawler.level(), crawler.damageSources().genericKill(), Float.MAX_VALUE);
    }

    public static void fresh(ServerPlayer crawler) {
        run(crawler.createCommandSourceStack(), "crawlgame fresh");
    }

    public static void skipTimer(MinecraftServer server, int minutesLeft) {
        run(server.createCommandSourceStack(), "crawlgame skip " + minutesLeft);
    }

    public static void useStairwell(ServerPlayer crawler) {
        run(crawler.level().getServer().createCommandSourceStack().withEntity(crawler), "stairwell");
    }

    public static void visitFloor(ServerPlayer crawler, int floor) {
        run(crawler.level().getServer().createCommandSourceStack().withEntity(crawler), "crawl floor " + floor);
    }

    public static void call(ServerPlayer crawler, String calling) {
        run(crawler.level().getServer().createCommandSourceStack().withEntity(crawler), "crawl calling " + calling);
    }

    public static void walkIntoFactionArea(ServerPlayer crawler, int floor) {
        CellPos cell = layout(crawler.level().getServer(), FloorSpec.forFloor(floor).orElseThrow()).cells().stream()
                .filter(candidate -> candidate.area() > 0 && candidate.template().role() == FloorTemplate.Role.ROOM
                        && candidate.template().stairwellMarker().isEmpty())
                .findFirst().orElseThrow().pos();
        crawler.teleportTo(cell.originX() + FloorTemplate.SIZE / 2.0, FloorLayout.FLOOR_Y + 1, cell.originZ() + FloorTemplate.SIZE / 2.0);
    }

    public static FloorLayout layout(MinecraftServer server, FloorSpec spec) {
        return FloorLayout.generate(spec.seedFor(server.overworld().getSeed()), templates(spec), spec);
    }

    private static TemplateLibrary templates(FloorSpec spec) {
        return TemplateLibrary.shipped(spec);
    }

    public static void callOff(MinecraftServer server) {
        run(server.createCommandSourceStack(), "crawl end");
        run(server.createCommandSourceStack(), "crawl end");
    }

    static void end(MinecraftServer server) {
        ServerPlayer last = MockCrawlers.join(server.overworld());
        apocalypse(server);
        die(last);
        fresh(last);
        MockCrawlers.leaveAll(server);
    }

    private static void run(CommandSourceStack source, String command) {
        source.getServer().getCommands().performPrefixedCommand(source, command);
    }
}
