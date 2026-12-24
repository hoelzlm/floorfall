package dev.crawlmode.adapter;

import dev.crawlmode.CrawlMode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

final class Restart {
    private static final String HALF_WRITTEN = "-tmp";

    private Restart() {}

    record Disk(Map<Path, byte[]> files) {
        static Disk of(MinecraftServer server) {
            Map<Path, byte[]> files = new TreeMap<>();
            saved(server).forEach(root -> Restart.files(root).forEach(file -> files.put(file, read(file))));
            return new Disk(files);
        }

        private static List<Path> saved(MinecraftServer server) {
            try {
                return List.of(SaveAdapter.fileOf(server).getParent(), server.getWorldPath(LevelResource.PLAYER_DATA_DIR),
                        DynamicLevels.namespaceFolder(server, Floors.key(1)));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        private void putBack(MinecraftServer server) {
            saved(server).forEach(root -> Restart.files(root).forEach(Restart::delete));
            files.forEach(Restart::write);
        }

        byte[] crawl(MinecraftServer server) {
            return files.get(SaveAdapter.fileOf(server));
        }
    }

    static void cleanly(MinecraftServer server, Runnable done) {
        cleanly(server, disk -> {}, done);
    }

    static void cleanly(MinecraftServer server, Consumer<Disk> whileDown, Runnable done) {
        nextTick(server, () -> {
            CrawlAdapter.everyoneLeaves();
            everyoneDisconnects(server);
            ownLevels(server).forEach(level -> level.save(null, true, false));
            Disk disk = Disk.of(server);
            whileDown.accept(disk);
            startFrom(server, disk);
            done.run();
        });
    }

    static void afterACrash(MinecraftServer server, Disk disk, Runnable done) {
        nextTick(server, () -> {
            everyoneDisconnects(server);
            startFrom(server, disk);
            done.run();
        });
    }

    private static void nextTick(MinecraftServer server, Runnable task) {
        server.schedule(new TickTask(server.getTickCount(), task));
    }

    private static void everyoneDisconnects(MinecraftServer server) {
        List.copyOf(server.getPlayerList().getPlayers()).forEach(server.getPlayerList()::remove);
    }

    private static List<ServerLevel> ownLevels(MinecraftServer server) {
        return StreamSupport.stream(server.getAllLevels().spliterator(), false)
                .filter(level -> level.dimension().identifier().getNamespace().equals(CrawlMode.MOD_ID)).toList();
    }

    private static void startFrom(MinecraftServer server, Disk disk) {
        CrawlAdapter.stop();
        try {
            for (ServerLevel level : ownLevels(server)) {
                DynamicLevels.remove(server, level);
                if (Floors.numberOf(level).isPresent()) {
                    DynamicLevels.create(server, level.dimension(), level, level.getSeed());
                }
            }
        } catch (ReflectiveOperationException | IOException e) {
            throw new IllegalStateException(e);
        }
        disk.putBack(server);
        TemplateFloorAdapter.deleteLeftovers(server);
        CrawlAdapter.start(server);
    }

    private static List<Path> files(Path root) {
        if (!Files.exists(root)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(Files::isRegularFile).filter(file -> !file.toString().endsWith(HALF_WRITTEN)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] read(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete(Path file) {
        try {
            Files.delete(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(Path file, byte[] content) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
