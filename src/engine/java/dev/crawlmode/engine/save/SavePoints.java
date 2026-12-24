package dev.crawlmode.engine.save;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.Effect;
import java.util.List;

public final class SavePoints {
    public static final long TICKS_BETWEEN = CrawlConfig.TICKS_PER_MINUTE;

    private SavePoints() {}

    public static boolean isDueAfter(List<Effect> effects) {
        return effects.stream().anyMatch(SavePoints::isWorthSaving);
    }

    private static boolean isWorthSaving(Effect effect) {
        return switch (effect) {
            case Effect.Spectate ignored -> true;
            case Effect.PullToFloor ignored -> true;
            case Effect.EnterSafeRoom ignored -> true;
            case Effect.ExitSafeRoom ignored -> true;
            case Effect.DeleteSafeRoom ignored -> true;
            case Effect.DiscardFloor ignored -> true;
            case Effect.OpenStairwells ignored -> true;
            case Effect.RestoreWorld ignored -> true;
            case Effect.TimerSkipped ignored -> true;
            case Effect.GiveLootBox ignored -> true;
            case Effect.LootBoxOpening ignored -> true;
            case Effect.LootBoxBursts ignored -> true;
            case Effect.HandOutPrizes ignored -> true;
            case Effect.GrantLoot ignored -> true;
            case Effect.HandGoods ignored -> true;
            case Effect.ServeBuffet ignored -> true;
            case Effect.TomeStudied ignored -> true;
            case Effect.CallingBegins ignored -> true;
            case Effect.ConsumePetEgg ignored -> true;
            default -> false;
        };
    }
}
