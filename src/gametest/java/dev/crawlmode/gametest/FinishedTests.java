package dev.crawlmode.gametest;

import java.lang.reflect.Field;
import java.util.Map;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;

final class FinishedTests implements GameTestListener {
    private static final String CALLBACKS = "runAtTickTimeMap";

    private FinishedTests() {}

    static void forget(GameTestHelper helper) {
        helper.testInfo.addListener(new FinishedTests());
    }

    private static void release(GameTestInfo test) {
        test.sequences.clear();
        try {
            Field callbacks = GameTestInfo.class.getDeclaredField(CALLBACKS);
            callbacks.setAccessible(true);
            ((Map<?, ?>) callbacks.get(test)).clear();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void testStructureLoaded(GameTestInfo test) {}

    @Override
    public void testPassed(GameTestInfo test, GameTestRunner runner) {
        release(test);
    }

    @Override
    public void testFailed(GameTestInfo test, GameTestRunner runner) {
        release(test);
    }

    @Override
    public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
}
