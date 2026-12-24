package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.rail.Hearing;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Footsteps {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CrawlMode.MOD_ID);
    private static final Supplier<AttachmentType<Footsteps>> FOOTSTEPS = ATTACHMENTS.register("footsteps",
            () -> AttachmentType.builder(holder -> new Footsteps(((LivingEntity) holder).position())).build());

    private final Hearing hearing = new Hearing();
    private Vec3 position;
    private Vec3 step = Vec3.ZERO;
    private Vec3 lastNoise;
    private boolean strikes;

    private Footsteps(Vec3 position) {
        this.position = position;
        this.lastNoise = position;
    }

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getData(FOOTSTEPS).listen(crawler);
            }
        });
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer crawler) {
                crawler.getData(FOOTSTEPS).strikes = true;
            }
        });
    }

    private void listen(ServerPlayer crawler) {
        long now = crawler.level().getGameTime();
        Vec3 way = crawler.position().subtract(position);
        double length = Hearing.step(way.x, way.z);
        step = length == 0 ? Vec3.ZERO : way;
        hearing.listen(now, length, crawler.isCrouching(), strikes || crawler.getCurrentSwing() != null);
        if (hearing.isLoudNow(now)) {
            lastNoise = crawler.position();
        }
        strikes = false;
        position = crawler.position();
    }

    static boolean isHeard(LivingEntity prey) {
        return !(prey instanceof ServerPlayer crawler) || crawler.hasEffect(MobEffects.GLOWING)
                || crawler.getData(FOOTSTEPS).hearing.hears(crawler.level().getGameTime());
    }

    static Vec3 lastNoiseOf(LivingEntity prey) {
        return prey instanceof ServerPlayer crawler && !crawler.hasEffect(MobEffects.GLOWING)
                ? crawler.getData(FOOTSTEPS).lastNoise : prey.position();
    }

    static Vec3 stepOf(LivingEntity prey) {
        return prey instanceof ServerPlayer crawler ? crawler.getData(FOOTSTEPS).step : prey.getDeltaMovement();
    }
}
