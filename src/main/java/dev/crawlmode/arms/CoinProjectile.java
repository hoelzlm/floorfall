package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.arms.WeaponAbility;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public final class CoinProjectile extends ArmProjectile {
    CoinProjectile(EntityType<? extends CoinProjectile> type, Level level) {
        super(type, level);
    }

    CoinProjectile(ServerLevel level, LivingEntity owner, WeaponAbility.Scatter scatter) {
        super(Arms.COIN.get(), level, owner, new ItemStack(Items.GOLD_NUGGET), scatter.power(), scatter.reach());
    }

    @Override
    void trail(ServerLevel level) {
        Show.puff(level, ParticleTypes.WAX_ON, position(), 1, 0, 0);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity monster) {
            strike(server, monster);
            clink();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide()) {
            clink();
        }
    }

    private void clink() {
        Show.sound(this, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 1.8F);
        discard();
    }
}
