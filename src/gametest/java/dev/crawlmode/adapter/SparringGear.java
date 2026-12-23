package dev.crawlmode.adapter;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.Progression;
import dev.crawlmode.engine.progression.Stat;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

enum SparringGear {
    BARE_HANDS(1),
    IRON(1, Items.IRON_SWORD, 0, Items.IRON_CHESTPLATE, 0, Items.IRON_LEGGINGS),
    FLOOR_1(5, Items.IRON_SWORD, 2, Items.IRON_CHESTPLATE, 2, Items.IRON_LEGGINGS),
    FLOOR_2(10, Items.DIAMOND_SWORD, 3, Items.DIAMOND_CHESTPLATE, 3, Items.IRON_LEGGINGS),
    FLOOR_2_LATE(14, Items.DIAMOND_SWORD, 3, Items.DIAMOND_CHESTPLATE, 3, Items.IRON_LEGGINGS),
    FLOOR_3(19, Items.DIAMOND_SWORD, 3, Items.DIAMOND_CHESTPLATE, 3, Items.IRON_LEGGINGS),
    FLOOR_3_LATE(24, Items.NETHERITE_SWORD, 5, Items.DIAMOND_CHESTPLATE, 3, Items.DIAMOND_LEGGINGS);

    private static final Map<Stat, Double> POINTS = Map.of(Stat.MIGHT, 0.35, Stat.VIGOR, 0.35, Stat.AGILITY, 0.15);

    private final int level;
    private final Item sword;
    private final int sharpness;
    private final Item chestplate;
    private final int protection;
    private final Item leggings;

    SparringGear(int level) {
        this(level, Items.AIR, 0, Items.AIR, 0, Items.AIR);
    }

    SparringGear(int level, Item sword, int sharpness, Item chestplate, int protection, Item leggings) {
        this.level = level;
        this.sword = sword;
        this.sharpness = sharpness;
        this.chestplate = chestplate;
        this.protection = protection;
        this.leggings = leggings;
    }

    void equip(GameTestHelper helper, ServerPlayer crawler) {
        crawler.setItemSlot(EquipmentSlot.MAINHAND, enchanted(helper, sword, Enchantments.SHARPNESS, sharpness));
        crawler.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, chestplate, Enchantments.PROTECTION, protection));
        crawler.setItemSlot(EquipmentSlot.LEGS, new ItemStack(leggings));
        if (sword != Items.AIR) {
            crawler.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            crawler.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        }
        ProgressionAdapter.show(helper.getLevel().getServer(), new Effect.ShowCharacterSheet(crawler.getUUID(), sheet(crawler)));
    }

    private CharacterSheet sheet(ServerPlayer crawler) {
        Progression progression = new Progression(ProgressionAdapter.loadRules());
        progression.begin(crawler.getUUID());
        while (progression.sheet(crawler.getUUID()).orElseThrow().level() < level) {
            progression.achieved(crawler.getUUID(), LootTier.COPPER);
        }
        int points = progression.sheet(crawler.getUUID()).orElseThrow().unspentPoints();
        POINTS.forEach((stat, share) -> progression.spendPoints(crawler.getUUID(), stat.key(), (int) Math.round(points * share)));
        return progression.sheet(crawler.getUUID()).orElseThrow();
    }

    private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment> enchantment, int level) {
        ItemStack stack = new ItemStack(item);
        if (level > 0) {
            stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
        }
        return stack;
    }
}
