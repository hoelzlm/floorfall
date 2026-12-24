package dev.crawlmode.enchanting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

record HealthCondition(LootContext.EntityTarget entity, double least, double most) implements LootItemCondition {
    static final MapCodec<HealthCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            LootContext.EntityTarget.CODEC.fieldOf("entity").forGetter(HealthCondition::entity),
            Codec.DOUBLE.optionalFieldOf("least", 0.0).forGetter(HealthCondition::least),
            Codec.DOUBLE.optionalFieldOf("most", 1.0).forGetter(HealthCondition::most)
    ).apply(instance, HealthCondition::new));

    @Override
    public boolean test(LootContext context) {
        if (!(context.getOptional(entity.contextParam()) instanceof LivingEntity living)) {
            return false;
        }
        double share = living.getHealth() / living.getMaxHealth();
        return share >= least && share <= most;
    }

    @Override
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of(entity.contextParam());
    }

    @Override
    public MapCodec<HealthCondition> codec() {
        return CODEC;
    }
}
