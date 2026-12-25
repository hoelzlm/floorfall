package dev.crawlmode.calling;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.calling.Passive;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class Variety {
    private static final AttributeModifier READY = new AttributeModifier(
            Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "quick_change"), 100, AttributeModifier.Operation.ADD_VALUE);
    private static final double FINALE_REACH = 4.5;

    private static final class Drawer {
        private Item last;
        private Item held;
        private int changes;
        private long at = Long.MIN_VALUE;
    }

    private final Crew crew;
    private final Memory<Drawer> drawers;

    private Variety(Crew crew) {
        this.crew = crew;
        this.drawers = crew.memory(Drawer::new);
    }

    static void register(Crew crew) {
        Variety variety = new Variety(crew);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, variety::onBlow);
        NeoForge.EVENT_BUS.addListener(variety::onTick);
    }

    private void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer crawler)) {
            return;
        }
        crew.passive(crawler, Passive.Variety.class).filter(Passive.Variety::quick).ifPresentOrElse(variety -> {
            Drawer drawer = drawers.of(crawler);
            Item held = crawler.getMainHandItem().getItem();
            if (drawer.held != null && held != drawer.held) {
                crawler.getAttribute(Attributes.ATTACK_SPEED).addOrUpdateTransientModifier(READY);
            }
            drawer.held = held;
        }, () -> crawler.getAttribute(Attributes.ATTACK_SPEED).removeModifier(READY.id()));
    }

    private void onBlow(LivingIncomingDamageEvent event) {
        Crew.striker(event).ifPresent(crawler -> crew.passive(crawler, Passive.Variety.class).ifPresent(variety -> {
            Drawer drawer = drawers.of(crawler);
            long now = crawler.level().getGameTime();
            if (now != drawer.at) {
                count(drawer, crawler.getMainHandItem().getItem(), now, variety);
                crawler.getAttribute(Attributes.ATTACK_SPEED).removeModifier(READY.id());
            }
            event.setAmount((float) (event.getAmount() * variety.times(drawer.changes)));
            if (drawer.changes > 0) {
                show(crawler, event.getEntity(), drawer.changes);
            }
            if (variety.isFinale(drawer.changes)) {
                drawer.changes = 0;
                finish(crawler, event.getEntity(), event.getAmount());
            }
        }));
    }

    private static void count(Drawer drawer, Item weapon, long now, Passive.Variety variety) {
        boolean inTime = drawer.last != null && now - drawer.at <= Clock.ticks(variety.seconds());
        drawer.changes = inTime && weapon != drawer.last ? drawer.changes + 1 : 0;
        drawer.last = weapon;
        drawer.at = now;
    }

    private static void show(ServerPlayer crawler, LivingEntity monster, int changes) {
        Show.puff(crawler.level(), ParticleTypes.ENCHANTED_HIT, Targets.middle(monster), Math.min(40, 8 * changes), 0.3, 0.3);
        Show.sound(crawler, SoundEvents.ARMOR_EQUIP_CHAIN, 1.2F, Math.min(2, 0.9F + 0.15F * changes));
        crawler.sendOverlayMessage(Component.translatable("message.crawlmode.calling." + (changes == 1 ? "change" : "changes"), changes).withStyle(ChatFormatting.AQUA));
    }

    private void finish(ServerPlayer crawler, LivingEntity hit, double damage) {
        crew.later().in(1, () -> {
            Passives.hurtOthers(crawler, hit, Targets.middle(crawler), FINALE_REACH, damage);
            Show.puff(crawler.level(), ParticleTypes.SWEEP_ATTACK, Targets.middle(crawler), 12, 1.5, 0);
            Show.sound(crawler, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
        });
    }
}
