package dev.crawlmode.adapter;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import net.minecraft.world.phys.Vec3;

final class DynamicLevels {
    private DynamicLevels() {}

    static ResourceKey<Level> keyOf(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(namespace, path));
    }

    static ServerLevel create(MinecraftServer server, ResourceKey<Level> key, ServerLevel dimensionSource, long seed)
            throws ReflectiveOperationException {
        LevelStem stem = new LevelStem(dimensionSource.dimensionTypeRegistration(), dimensionSource.getChunkSource().getGenerator());
        ServerLevel level = new ServerLevel(server, executorOf(server), storageOf(server),
                new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), key, stem, false,
                seed, List.of(), false);
        levelsOf(server).put(key, level);
        return level;
    }

    static void evacuate(MinecraftServer server, ServerLevel level) {
        for (ServerPlayer inside : List.copyOf(level.players())) {
            sendToOverworldSpawn(server, inside);
        }
    }

    static void sendToOverworldSpawn(MinecraftServer server, ServerPlayer player) {
        ServerLevel overworld = server.overworld();
        player.teleport(new TeleportTransition(overworld, Vec3.atBottomCenterOf(overworld.getRespawnData().pos()), Vec3.ZERO, 0f, 0f,
                TeleportTransition.DO_NOTHING));
    }

    static void remove(MinecraftServer server, ServerLevel level) throws ReflectiveOperationException, IOException {
        levelsOf(server).remove(level.dimension());
        level.close();
        deleteFolder(server, level.dimension());
    }

    static void deleteFolder(MinecraftServer server, ResourceKey<Level> key) throws ReflectiveOperationException, IOException {
        deleteRecursively(storageOf(server).getDimensionPath(key));
    }

    static Path namespaceFolder(MinecraftServer server, ResourceKey<Level> sample) throws ReflectiveOperationException {
        return storageOf(server).getDimensionPath(sample).getParent();
    }

    static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    private static Object field(MinecraftServer server, String name) throws ReflectiveOperationException {
        Field field = MinecraftServer.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(server);
    }

    private static Executor executorOf(MinecraftServer server) throws ReflectiveOperationException {
        return (Executor) field(server, "executor");
    }

    private static LevelStorageAccess storageOf(MinecraftServer server) throws ReflectiveOperationException {
        return (LevelStorageAccess) field(server, "storageSource");
    }

    @SuppressWarnings("unchecked")
    private static Map<ResourceKey<Level>, ServerLevel> levelsOf(MinecraftServer server)
            throws ReflectiveOperationException {
        return (Map<ResourceKey<Level>, ServerLevel>) field(server, "levels");
    }
}
