package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.BossMoment;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

public interface BossStaging {
    Collection<ServerPlayer> audience(ServerLevel level, Mob boss, String factionId);

    boolean isPlacedByACrawler(ServerLevel level, BlockPos at);

    void staged(String factionId, BossMoment moment, int phase, Collection<ServerPlayer> audience);
}
