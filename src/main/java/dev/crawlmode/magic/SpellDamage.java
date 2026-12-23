package dev.crawlmode.magic;

import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.arms.Sight;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

final class SpellDamage {
    private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, Magic.id("spell"));

    private SpellDamage() {}

    static Optional<LivingEntity> aimedAt(LivingEntity caster, ServerLevel level, double range) {
        return Targets.aimedAt(caster, Targets.monstersInTheOpen(level, caster.getEyePosition(), range), range, Sight.SPELL);
    }

    static void hurt(ServerLevel level, Entity direct, LivingEntity caster, LivingEntity victim, double amount) {
        victim.hurtServer(level, level.damageSources().source(TYPE, direct, caster), (float) amount);
    }
}
