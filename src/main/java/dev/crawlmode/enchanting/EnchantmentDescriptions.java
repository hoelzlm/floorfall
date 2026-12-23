package dev.crawlmode.enchanting;

import dev.crawlmode.CrawlMode;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

final class EnchantmentDescriptions {
    private static final String SUFFIX = ".desc";

    private EnchantmentDescriptions() {}

    static void describe(ItemTooltipEvent event) {
        List<Component> lines = event.getToolTip();
        EnchantmentHelper.getEnchantmentsForCrafting(event.getItemStack()).entrySet().stream()
                .filter(entry -> isOurs(entry.getKey()))
                .forEach(entry -> {
                    int named = lines.indexOf(Enchantment.getFullname(entry.getKey(), entry.getIntValue()));
                    if (named >= 0 && entry.getKey().value().description().getContents() instanceof TranslatableContents name) {
                        lines.add(named + 1, CommonComponents.space().append(
                                Component.translatable(name.getKey() + SUFFIX)).withStyle(ChatFormatting.DARK_AQUA));
                    }
                });
    }

    private static boolean isOurs(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().filter(key -> key.identifier().getNamespace().equals(CrawlMode.MOD_ID)).isPresent();
    }
}
