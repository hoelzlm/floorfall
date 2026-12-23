package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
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
import net.minecraft.world.phys.Vec3;

public final class HookProjectile extends ArmProjectile {
    private static final double PULL_PER_BLOCK = 0.2;
    private static final double STRONGEST_PULL = 2.4;
    private static final double PULL_LIFT = 0.3;

    HookProjectile(EntityType<? extends HookProjectile> type, Level level) {
        super(type, level);
    }

    HookProjectile(ServerLevel level, LivingEntity owner, WeaponAbility.Hook hook) {
        super(Arms.HOOK.get(), level, owner, new ItemStack(Items.TRIPWIRE_HOOK), hook.power(), hook.reach());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    void trail(ServerLevel level) {
        Show.line(level, ParticleTypes.CRIT, position(), position().subtract(getDeltaMovement()));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity monster) {
            strike(server, monster);
            if (getOwner() != null) {
                Vec3 home = getOwner().position().subtract(monster.position());
                monster.setDeltaMovement(Vec3.ZERO);
                Targets.push(monster, home.normalize()
                        .scale(Math.min(STRONGEST_PULL, home.length() * PULL_PER_BLOCK)).add(0, PULL_LIFT, 0));
                Show.line(server, ParticleTypes.CRIT, position(), getOwner().getBoundingBox().getCenter());
            }
            Show.sound(monster, SoundEvents.CHAIN_HIT, 1.5F, 0.7F);
            Show.sound(monster, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0F, 0.6F);
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide()) {
            Show.sound(this, SoundEvents.CHAIN_HIT, 1.0F, 1.2F);
            discard();
        }
    }
}
