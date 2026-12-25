package dev.crawlmode.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import dev.crawlmode.CrawlMode;
import java.lang.annotation.ElementType;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = CrawlMode.MOD_ID)
public final class GameTestRegistry {
    private static final Identifier ARENA = id("arena");
    private static final int VIEW_DISTANCE = 6;
    private static final Map<Identifier, Method> TESTS = discover();

    private GameTestRegistry() {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, path);
    }

    private static Map<Identifier, Method> discover() {
        Map<Identifier, Method> tests = new LinkedHashMap<>();
        ModList.get().getModFileById(CrawlMode.MOD_ID).getFile().getScanResult()
                .getAnnotatedBy(CrawlGameTest.class, ElementType.METHOD)
                .map(found -> method(found.clazz().getClassName(), found.memberName()))
                .forEach(test -> tests.put(id(snakeCase(test.getDeclaringClass().getSimpleName()) + "/" + snakeCase(test.getName())), test));
        TestPart part = TestPart.parse(System.getProperty(TestPart.PROPERTY, TestPart.ALL));
        Map<Identifier, Method> chosen = new LinkedHashMap<>();
        part.of(tests.keySet().stream().sorted().toList()).forEach(id -> chosen.put(id, tests.get(id)));
        if (chosen.isEmpty()) {
            throw new IllegalStateException("No @CrawlGameTest methods found");
        }
        LogUtils.getLogger().info("Part {} of the game tests: {} of {}", part, chosen.size(), tests.size());
        return chosen;
    }

    private static Method method(String className, String nameAndDescriptor) {
        try {
            Method test = Class.forName(className)
                    .getDeclaredMethod(nameAndDescriptor.substring(0, nameAndDescriptor.indexOf('(')), GameTestHelper.class);
            if (!Modifier.isStatic(test.getModifiers())) {
                throw new IllegalStateException("@CrawlGameTest method must be static: " + test);
            }
            test.setAccessible(true);
            return test;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("@CrawlGameTest method must take one GameTestHelper: " + className + "." + nameAndDescriptor, e);
        }
    }

    private static String snakeCase(String name) {
        return name.replaceAll("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", "_").toLowerCase(Locale.ROOT);
    }

    private static Consumer<GameTestHelper> function(Method test) {
        return helper -> {
            FinishedTests.forget(helper);
            try {
                test.invoke(null, helper);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException failure) {
                    throw failure;
                }
                throw new IllegalStateException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    @SubscribeEvent
    static void onRegister(RegisterEvent event) {
        TESTS.forEach((id, test) -> event.register(Registries.TEST_FUNCTION, id, () -> function(test)));
    }

    @SubscribeEvent
    static void onRegisterGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> shared = event.registerEnvironment(id("shared"), new CrawlEnvironment());
        TESTS.forEach((id, test) -> {
            CrawlGameTest settings = test.getAnnotation(CrawlGameTest.class);
            Holder<TestEnvironmentDefinition<?>> environment =
                    settings.ownCrawl() ? event.registerEnvironment(id, new CrawlEnvironment()) : shared;
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(environment, ARENA, settings.maxTicks(), 0, true)));
        });
    }

    @SubscribeEvent
    static void onServerAboutToStart(ServerAboutToStartEvent event) {
        event.getServer().setSingleplayerProfile(new GameProfile(UUID.randomUUID(), "game-tests"));
    }

    @SubscribeEvent
    static void onServerStarting(ServerStartingEvent event) {
        event.getServer().getPlayerList().setViewDistance(VIEW_DISTANCE);
        event.getServer().getPlayerList().setSimulationDistance(VIEW_DISTANCE);
    }
}
