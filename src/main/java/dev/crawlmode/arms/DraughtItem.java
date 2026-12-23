package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.arms.Draught;
import java.util.List;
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

final class DraughtItem extends Item {
    private static final int STACK = 8;
    private static final float DRINK_SECONDS = 1.2F;

    private final Draught draught;
    private final int cooldownSeconds;
    private final Pool pool;

    interface Pool {
        double current(ServerPlayer crawler);

        double most(ServerPlayer crawler);

        void add(ServerPlayer crawler, double amount);
    }

    static final Pool HEALTH = new Pool() {
        @Override
        public double current(ServerPlayer crawler) {
            return crawler.getHealth();
        }

        @Override
        public double most(ServerPlayer crawler) {
            return crawler.getMaxHealth();
        }

        @Override
        public void add(ServerPlayer crawler, double amount) {
            crawler.heal((float) amount);
        }
    };

    DraughtItem(Draught draught, int cooldownSeconds, Pool pool, Item.Properties properties) {
        super(properties.stacksTo(STACK)
                .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().consumeSeconds(DRINK_SECONDS).build())
                .component(DataComponents.USE_COOLDOWN, new UseCooldown(cooldownSeconds, Optional.of(Arms.id("draughts")))));
        this.draught = draught;
        this.cooldownSeconds = cooldownSeconds;
        this.pool = pool;
    }

    private double amount(ServerPlayer crawler) {
        return draught.amount(pool.current(crawler), pool.most(crawler));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer crawler && amount(crawler) <= 0) {
            crawler.sendOverlayMessage(Component.translatable("message.crawlmode.already_full"));
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer crawler) {
            pool.add(crawler, amount(crawler));
            LastingCooldowns.remember(crawler, stack, Clock.ticks(cooldownSeconds));
            Show.puff(crawler.level(), draught.restores() == Draught.Restores.HEALTH ? ParticleTypes.HEART : ParticleTypes.ENCHANT,
                    crawler.getBoundingBox().getCenter(), 14, 0.5, 0.1);
            Show.sound(crawler, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        ArmsTooltip.describe(this, List.of((double) draught.percent()), lines);
        lines.accept(Component.translatable("tooltip.crawlmode.shared_cooldown", cooldownSeconds)
                .withStyle(ChatFormatting.BLUE));
    }
}
