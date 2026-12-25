package dev.crawlmode.engine.ending;

public final class Curtain {
    public enum Act { GOES_ON, STARTS_OVER, COMES_DOWN }

    private Curtain() {}

    public static boolean goesOn(Show now, Show next, boolean sameLevel, boolean sameCrawler) {
        return sameLevel && sameCrawler && (next.scene() == now.scene() || next.scene() == Scene.FALL && now.scene() == Scene.CRUMBLING);
    }

    public static Act act(Show now, boolean sameLevel, boolean sameCrawler) {
        if (!sameLevel || now.scene() == Scene.FALL && (now.ticksLeft() == 0 || !sameCrawler)) {
            return Act.COMES_DOWN;
        }
        return sameCrawler ? Act.GOES_ON : Act.STARTS_OVER;
    }
}
