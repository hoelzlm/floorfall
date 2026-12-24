package dev.crawlmode.engine.npc;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.save.Saved;
import dev.crawlmode.engine.trade.ShopRules;
import dev.crawlmode.engine.trade.Trading;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NpcService implements Saved<NpcService.Snapshot> {
    public record Snapshot(Tips.Snapshot tips, Trading.Snapshot trading) {
        public static final Snapshot NONE = new Snapshot(new Tips.Snapshot(Map.of()), new Trading.Snapshot(Map.of()));
    }

    private final Npcs npcs;
    private final Tips tips;
    private final Trading trading;

    public NpcService(Npcs npcs, Tips tips, ShopRules shops) {
        this.npcs = npcs;
        this.tips = tips;
        this.trading = new Trading(shops);
    }

    public List<Effect> talk(UUID crawler, String npcId, Situation situation, double discount) {
        return npcs.npc(npcId).map(npc -> switch (npc.role()) {
            case GUIDE -> List.<Effect>of(new Effect.NpcSays(crawler, npc.id(), tips.next(crawler, situation)));
            case TRADER -> trading.open(crawler, npc.id(), situation.floor(), discount);
        }).orElse(List.of());
    }

    public Trading trading() {
        return trading;
    }

    public List<Effect> end(UUID crawler) {
        tips.forget(crawler);
        return trading.end(crawler);
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(tips.snapshot(), trading.snapshot());
    }

    @Override
    public void restore(Snapshot snapshot) {
        tips.restore(snapshot.tips());
        trading.restore(snapshot.trading());
    }
}
