package dev.crawlmode.enchanting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import net.minecraft.world.phys.Vec3;

record ShoveAsideEffect(LevelBasedValue push, double reach) implements EnchantmentEntityEffect {
    static final MapCodec<ShoveAsideEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LevelBasedValue.CODEC.fieldOf("push").forGetter(ShoveAsideEffect::push),
            Codec.DOUBLE.fieldOf("reach").forGetter(ShoveAsideEffect::reach)
    ).apply(instance, ShoveAsideEffect::new));

    @Override
    public void apply(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position) {
        Vec3 ahead = Vec3.directionFromRotation(0, entity.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
        for (LivingEntity monster : Targets.monstersInTheOpen(level, Targets.middle(entity), reach)) {
            Vec3 towards = monster.position().subtract(entity.position());
            if (!Monsters.isBoss(monster) && towards.dot(ahead) >= 0) {
                double side = towards.dot(right) >= 0 ? 1 : -1;
                Targets.push(monster, right.scale(side * push.calculate(enchantmentLevel)));
                Show.puff(level, ParticleTypes.POOF, monster.position(), 2, 0.2, 0.02);
            }
        }
    }

    @Override
    public MapCodec<ShoveAsideEffect> codec() {
        return CODEC;
    }
}
