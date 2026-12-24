package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.arms.Explosive;
import dev.crawlmode.engine.arms.Payload;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

final class ExplosiveItem extends Item {
    private static final int STACK = 16;
    private static final float ARM_COOLDOWN_SECONDS = 0.8F;
    private static final float THROW_SPEED = 0.9F;
    private static final float THROW_LIFT_DEGREES = -8.0F;

    private final Explosive explosive;

    ExplosiveItem(Explosive explosive, Item.Properties properties) {
        super(properties.stacksTo(STACK).rarity(Rarity.UNCOMMON).useCooldown(ARM_COOLDOWN_SECONDS));
        this.explosive = explosive;
    }

    Explosive explosive() {
        return explosive;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer thrower && explosive.payload() instanceof Payload.Cue cue
                && ThrownExplosive.waitingForTheCueOf(thrower) >= cue.most()) {
            thrower.sendOverlayMessage(Component.translatable("message.crawlmode.enough_cues", cue.most()));
            thrower.inventoryMenu.sendAllDataToRemote();
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            Projectile.spawnProjectileFromRotation((l, owner, item) -> new ThrownExplosive(server, owner, item),
                    server, stack, player, THROW_LIFT_DEGREES, THROW_SPEED, 0.5F);
            Show.sound(player, SoundEvents.SNOWBALL_THROW, 0.8F, 0.6F);
        }
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        ArmsTooltip.describe(this, explosive.figures(), lines);
        lines.accept(explosive.selfShare() > 0 ? Component.translatable("tooltip.crawlmode.own_blast").withStyle(ChatFormatting.RED)
                : Component.translatable("tooltip.crawlmode.no_own_blast").withStyle(ChatFormatting.BLUE));
    }
}
