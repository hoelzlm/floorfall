package dev.crawlmode.enchanting;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

record MendEffect(LevelBasedValue amount) implements EnchantmentEntityEffect {
    static final MapCodec<MendEffect> CODEC =
            LevelBasedValue.CODEC.fieldOf("amount").xmap(MendEffect::new, MendEffect::amount);

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        ItemStack stack = item.itemStack();
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - Math.round(amount.calculate(enchantmentLevel))));
    }

    @Override
    public MapCodec<MendEffect> codec() {
        return CODEC;
    }
}
