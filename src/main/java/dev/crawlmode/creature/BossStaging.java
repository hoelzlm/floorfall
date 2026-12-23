package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.BossMoment;
import java.util.Collection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

public interface BossStaging {
    Collection<ServerPlayer> audience(ServerLevel level, Mob boss, String factionId);

    void staged(String factionId, BossMoment moment, Collection<ServerPlayer> audience);
}
