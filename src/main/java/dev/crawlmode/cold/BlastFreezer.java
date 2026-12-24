package dev.crawlmode.cold;

import dev.crawlmode.creature.CrawlCreature;
import dev.crawlmode.creature.GroundMark;
import dev.crawlmode.engine.cold.BlastFreeze;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BlastFreezer {
    private static final String NAMESPACE = "crawlmode_floor_7";
    private static final SoundEvent ALARM = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(NAMESPACE, "freeze_alarm"));
    private static final SoundEvent BLAST = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(NAMESPACE, "freeze_blast"));
    private static final int MIDDLE = FloorTemplate.SIZE / 2;
    private static final int ROOM_HEIGHT = 12;
    private static final int WORTH_IT = 24;
    private static final int SECOND = 20;
    private static final int NUMBNESS = 2;
    private static final int FROSTED = 240;
    private static final int LEFT_AT_LEAST = 1;
    private static final double OVERHEAD = 4.5;

    private final ServerLevel level;
    private final CellPos cell;
    private final List<FloorTemplate.Marker> heaters;
    private final Vec3 centre;

    private BlastFreezer(ServerLevel level, CellPos cell, List<FloorTemplate.Marker> heaters) {
        this.level = level;
        this.cell = cell;
        this.heaters = heaters;
        this.centre = new Vec3(cell.originX() + MIDDLE, FloorLayout.FLOOR_Y + 1, cell.originZ() + MIDDLE);
    }

    public static void tick(ServerLevel level, CellPos cell, List<FloorTemplate.Marker> heaters) {
        int left = BlastFreeze.ticksUntilNext(cell, level.getGameTime());
        if (left > BlastFreeze.NOTICE) {
            return;
        }
        BlastFreezer freezer = new BlastFreezer(level, cell, heaters);
        if (level.hasNearbyAlivePlayer(freezer.centre.x, freezer.centre.y, freezer.centre.z, WORTH_IT)) {
            if (left == 0) {
                freezer.blast();
            } else {
                freezer.warn(left);
            }
        }
    }

    private void warn(int left) {
        if (left == BlastFreeze.NOTICE) {
            heaters.forEach(heater -> GroundMark.circle(level, GroundMark.Form.REFUGE,
                    new Vec3(cell.originX() + heater.x() + 0.5, centre.y, cell.originZ() + heater.z() + 0.5), BlastFreeze.WARMS_WITHIN, left));
        }
        if (left % SECOND == 0) {
            level.playSound(null, centre.x, centre.y + 2, centre.z, ALARM, SoundSource.BLOCKS, 1.2F, 1);
            eachCrawler(crawler -> crawler.sendOverlayMessage(isWarm(crawler.position())
                    ? Component.translatable("crawlmode.floor_7.notice.warm", left / SECOND).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                    : Component.translatable("crawlmode.floor_7.notice.freeze", left / SECOND).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, centre.x, centre.y + OVERHEAD, centre.z, 3, MIDDLE / 2.0, 0.3, MIDDLE / 2.0, 0.02);
    }

    private void blast() {
        level.playSound(null, centre.x, centre.y + 2, centre.z, BLAST, SoundSource.BLOCKS, 1.6F, 1);
        level.sendParticles(ParticleTypes.SNOWFLAKE, centre.x, centre.y + OVERHEAD, centre.z, 160, MIDDLE / 2.0, 0.8, MIDDLE / 2.0, 0.1);
        eachCrawler(crawler -> {
            if (!isWarm(crawler.position()) && !crawler.hasInfiniteMaterials()) {
                chill(crawler);
            }
        });
        level.getEntitiesOfClass(CrawlCreature.class, room(), monster -> !isWarm(monster.position()))
                .forEach(monster -> monster.freeze(BlastFreeze.MONSTERS_STAND_FOR));
    }

    private void chill(ServerPlayer crawler) {
        double harm = Math.min(BlastFreeze.SHARE_OF_HEALTH * crawler.getMaxHealth(), crawler.getHealth() - LEFT_AT_LEAST);
        if (harm > 0 && !crawler.hurtServer(level, level.damageSources().freeze(), (float) harm)) {
            return;
        }
        crawler.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, BlastFreeze.CRAWLERS_ARE_NUMB_FOR, NUMBNESS));
        crawler.setTicksFrozen(Math.max(crawler.getTicksFrozen(), FROSTED));
        level.playSound(null, crawler, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1, 0.8F);
    }

    private AABB room() {
        return new AABB(cell.originX(), FloorLayout.FLOOR_Y, cell.originZ(), cell.originX() + FloorTemplate.SIZE,
                FloorLayout.FLOOR_Y + ROOM_HEIGHT, cell.originZ() + FloorTemplate.SIZE);
    }

    private void eachCrawler(Consumer<ServerPlayer> what) {
        AABB room = room();
        level.players().stream().filter(crawler -> crawler.isAlive() && !crawler.isSpectator() && room.contains(crawler.position())).toList()
                .forEach(what);
    }

    private boolean isWarm(Vec3 at) {
        return BlastFreeze.isWarm(cell, heaters, at.x, at.y - FloorLayout.FLOOR_Y, at.z);
    }
}
