package dev.crawlmode.enchanting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.crawlmode.engine.homing.Homing;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

record SeekEffect(LevelBasedValue degreesPerBlock, double coneDegrees, double reach) implements EnchantmentEntityEffect {
    static final MapCodec<SeekEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LevelBasedValue.CODEC.fieldOf("degrees_per_block").forGetter(SeekEffect::degreesPerBlock),
            Codec.DOUBLE.fieldOf("cone_degrees").forGetter(SeekEffect::coneDegrees),
            Codec.DOUBLE.fieldOf("reach").forGetter(SeekEffect::reach)
    ).apply(instance, SeekEffect::new));

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        if (entity instanceof Projectile projectile) {
            projectile.setData(Enchanting.HOMING, new Homing(degreesPerBlock.calculate(enchantmentLevel), coneDegrees, reach));
        }
    }

    @Override
    public MapCodec<SeekEffect> codec() {
        return CODEC;
    }
}
