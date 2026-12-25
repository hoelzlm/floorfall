package dev.crawlmode.adapter;

import com.mojang.logging.LogUtils;
import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.save.CrawlClock;
import dev.crawlmode.engine.save.CrawlSave;
import dev.crawlmode.engine.save.FloorTraces;
import dev.crawlmode.engine.save.SaveFormat;
import dev.crawlmode.engine.save.SavePoints;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.IOUtilities;
import org.slf4j.Logger;

final class SaveAdapter {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = "crawl.save";

    private final MinecraftServer server;
    private final Supplier<CrawlEngine.Snapshot> crawl;
    private final Supplier<Map<Integer, FloorTraces>> floors;
    private final Runnable safeRooms;
    private final Path file;
    private final String edition;
    private Clock clock;
    private String written = "";
    private long pointAt;
    private boolean due = true;
    private boolean savingEverything;
    private final Supplier<List<ServerPlayer>> resting;
    private boolean roomsOwed;
    private final Deque<UUID> unsaved = new ArrayDeque<>();
    private final Set<UUID> handedOn = new HashSet<>();
    private boolean startedOver;

    SaveAdapter(MinecraftServer server, String groundPlan, Supplier<CrawlEngine.Snapshot> crawl,
            Supplier<Map<Integer, FloorTraces>> floors, Runnable safeRooms, Supplier<List<ServerPlayer>> resting) {
        this.server = server;
        this.clock = clockFrom(0);
        this.floors = floors;
        this.crawl = crawl;
        this.safeRooms = safeRooms;
        this.resting = resting;
        this.file = fileOf(server);
        this.edition = String.join("/", ModList.get().getModContainerById(CrawlMode.MOD_ID).orElseThrow().getModInfo().getVersion().toString(),
                String.valueOf(server.overworld().getSeed()), SaveFormat.checksum(groundPlan));
    }

    private Clock clockFrom(long savedTicks) {
        return new CrawlClock(server::getTickCount, savedTicks);
    }

    void continueAt(long savedTicks) {
        clock = clockFrom(savedTicks);
    }

    Clock clock() {
        return clock;
    }

    static Path fileOf(MinecraftServer server) {
        return server.getWorldPath(LevelResource.DATA).resolve(CrawlMode.MOD_ID).resolve(FILE);
    }

    Optional<SaveFormat.Reading> read() {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(SaveFormat.read(new String(Files.readAllBytes(file), StandardCharsets.UTF_8), edition));
        } catch (IOException e) {
            return Optional.of(new SaveFormat.Reading.Unusable("it cannot be read: " + e.getMessage()));
        }
    }

    void setAside(String reason) {
        Path aside = file.resolveSibling(FILE + "-unusable");
        LOGGER.warn("The saved Crawl cannot go on, {}. A new one begins; the old save is kept as {}", reason, aside);
        try {
            Files.move(file, aside, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("Could not keep the unusable save: {}", e.getMessage());
        }
    }

    void noticed(List<Effect> effects) {
        due = due || SavePoints.isDueAfter(effects);
    }

    void handedOn(UUID from, UUID to) {
        if (unsaved.isEmpty()) {
            due = due || !from.equals(to);
        } else {
            handedOn.add(from);
            handedOn.add(to);
        }
    }

    void tick() {
        boolean running = !unsaved.isEmpty();
        if (running ? due && !startedOver : due || server.getTickCount() - pointAt >= SavePoints.TICKS_BETWEEN) {
            startedOver = running;
            begin();
            server.getPlayerList().getPlayers().forEach(player -> unsaved.add(player.getUUID()));
            saveNextPlayer();
        } else if (running) {
            saveNextPlayer();
        }
    }

    private void begin() {
        due = false;
        pointAt = server.getTickCount();
        unsaved.clear();
        handedOn.clear();
        savingEverything = true;
        try {
            writeCrawl();
        } finally {
            savingEverything = false;
        }
    }

    private void saveNextPlayer() {
        PlayerList players = server.getPlayerList();
        savingEverything = true;
        try {
            Optional<ServerPlayer> next = Optional.ofNullable(unsaved.poll()).map(players::getPlayer);
            next.ifPresent(players::save);
            if (unsaved.isEmpty()) {
                Set<ServerPlayer> again = new HashSet<>(resting.get());
                handedOn.stream().map(players::getPlayer).filter(Objects::nonNull).forEach(again::add);
                next.ifPresent(again::remove);
                again.forEach(players::save);
                safeRooms.run();
                roomsOwed = false;
            }
        } finally {
            savingEverything = false;
        }
    }

    void saveEverything() {
        begin();
        savingEverything = true;
        try {
            server.getPlayerList().saveAll();
            safeRooms.run();
            roomsOwed = false;
        } finally {
            savingEverything = false;
        }
    }

    void playerSaved() {
        if (!savingEverything && !roomsOwed) {
            writeCrawl();
            roomsOwed = true;
        }
    }

    void allPlayersSaved() {
        if (roomsOwed) {
            roomsOwed = false;
            safeRooms.run();
        }
    }

    private void writeCrawl() {
        try {
            String text = SaveFormat.write(new CrawlSave(clock.nowTicks(), crawl.get(), floors.get()), edition);
            if (!text.equals(written)) {
                Files.createDirectories(file.getParent());
                IOUtilities.atomicWrite(file, stream -> stream.write(text.getBytes(StandardCharsets.UTF_8)));
                written = text;
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Could not save the Crawl", e);
        }
    }
}
