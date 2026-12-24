package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Charm;
import dev.crawlmode.engine.arms.Draught;
import dev.crawlmode.engine.arms.Sip;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class DraughtItem extends Item {
    private static final int STACK = 8;
    private static final float DRINK_SECONDS = 1.2F;

    private final Draught draught;
    private final int cooldownSeconds;
    private final CrawlHooks hooks;

    DraughtItem(Draught draught, int cooldownSeconds, CrawlHooks hooks, Item.Properties properties) {
        super(properties.stacksTo(STACK)
                .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().consumeSeconds(DRINK_SECONDS).build())
                .component(DataComponents.USE_COOLDOWN, new UseCooldown(cooldownSeconds, Optional.of(Arms.id("draughts")))));
        this.draught = draught;
        this.cooldownSeconds = cooldownSeconds;
        this.hooks = hooks;
    }

    private double restored(ServerPlayer crawler) {
        return switch (draught.sip()) {
            case Sip.Health health -> Sip.restored(health.percent(), crawler.getHealth(), crawler.getMaxHealth());
            case Sip.Mana mana -> Sip.restored(mana.percent(), hooks.mana(crawler.getUUID()), hooks.maxMana(crawler.getUUID()));
            case Sip.Lasting ignored -> 0;
        };
    }

    private void workOn(ServerPlayer crawler) {
        switch (draught.sip()) {
            case Sip.Health ignored -> crawler.heal((float) restored(crawler));
            case Sip.Mana ignored -> hooks.restoreMana(crawler.getUUID(), restored(crawler));
            case Sip.Lasting lasting -> Sips.begin(crawler, lasting);
        }
        Show.puff(crawler.level(), draught.sip() instanceof Sip.Health ? ParticleTypes.HEART : ParticleTypes.ENCHANT,
                crawler.getBoundingBox().getCenter(), 14, 0.5, 0.1);
        Show.sound(crawler, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
    }

    private void share(ServerPlayer crawler, Charm.Straw straw) {
        Vec3 middle = Targets.middle(crawler);
        crawler.level().players().stream().filter(friend -> friend != crawler && friend.isAlive() && !friend.isSpectator()
                && Targets.distance(friend, middle) <= straw.reach() && Targets.isOpen(crawler.level(), middle, friend)
                && restored(friend) > 0).forEach(this::workOn);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer crawler && !(draught.sip() instanceof Sip.Lasting) && restored(crawler) <= 0) {
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.already_full"));
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer crawler) {
            workOn(crawler);
            if (!(draught.sip() instanceof Sip.Lasting)) {
                TrinketSlot.charm(crawler, Charm.Straw.class).ifPresent(straw -> share(crawler, straw));
            }
            LastingCooldowns.remember(crawler, stack, Clock.ticks(cooldownSeconds));
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        ArmsTooltip.describe(this, draught.sip().figures(), lines);
        lines.accept(Component.translatable("tooltip.crawlmode.shared_cooldown", cooldownSeconds)
                .withStyle(ChatFormatting.BLUE));
    }
}
