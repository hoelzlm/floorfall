package dev.crawlmode.enchanting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

record ConfettiEffect(LevelBasedValue damage, double radius) implements EnchantmentEntityEffect {
    static final MapCodec<ConfettiEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LevelBasedValue.CODEC.fieldOf("damage").forGetter(ConfettiEffect::damage),
            Codec.DOUBLE.fieldOf("radius").forGetter(ConfettiEffect::radius)
    ).apply(instance, ConfettiEffect::new));

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity victim, Vec3 position) {
        Vec3 centre = Targets.middle(victim);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, centre, radius)) {
            if (monster != victim) {
                monster.hurtServer(level, level.damageSources().thrown(victim, item.owner()), damage.calculate(enchantmentLevel));
            }
        }
        Show.puff(level, ParticleTypes.FIREWORK, centre, 25, 0.3, 0.15);
        Show.puff(level, ParticleTypes.CHERRY_LEAVES, centre, 25, radius / 3, 0.05);
        Show.sound(victim, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 1.6F);
    }

    @Override
    public MapCodec<ConfettiEffect> codec() {
        return CODEC;
    }
}
