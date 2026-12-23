package dev.crawlmode.gametest;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class Crawls {
    private Crawls() {}

    public static void apocalypse(MinecraftServer server) {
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

    public static void walkIntoFactionArea(ServerPlayer crawler, int floor) {
        FloorSpec spec = FloorSpec.forFloor(floor).orElseThrow();
        long seed = spec.seedFor(crawler.level().getServer().overworld().getSeed());
        CellPos cell = FloorLayout.generate(seed, templates(spec), spec).cells().stream()
                .filter(candidate -> candidate.area() > 0 && candidate.template().role() == FloorTemplate.Role.ROOM
                        && candidate.template().stairwellMarker().isEmpty())
                .findFirst().orElseThrow().pos();
        crawler.teleportTo(cell.originX() + FloorTemplate.SIZE / 2.0, FloorLayout.FLOOR_Y + 1, cell.originZ() + FloorTemplate.SIZE / 2.0);
    }

    private static TemplateLibrary templates(FloorSpec spec) {
        try (InputStream in = Crawls.class.getResourceAsStream(spec.templatesResource())) {
            return TemplateLibrary.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void end(MinecraftServer server) {
        ServerPlayer last = MockCrawlers.join(server.overworld());
        if (last.level().dimension().identifier().getNamespace().equals(CrawlMode.MOD_ID)) {
            die(last);
            fresh(last);
        }
        MockCrawlers.leaveAll(server);
    }

    private static void run(CommandSourceStack source, String command) {
        source.getServer().getCommands().performPrefixedCommand(source, command);
    }
}
