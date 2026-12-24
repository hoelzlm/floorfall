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
import net.minecraft.world.phys.Vec3;

public final class RicochetProjectile extends ArmProjectile {
    private final WeaponAbility.Ricochet ricochet;
    private int walls;

    RicochetProjectile(EntityType<? extends RicochetProjectile> type, Level level) {
        super(type, level);
        this.ricochet = null;
    }

    RicochetProjectile(ServerLevel level, LivingEntity owner, WeaponAbility.Ricochet ricochet) {
        super(Arms.RICOCHET.get(), level, owner, new ItemStack(Items.ENDER_PEARL), ricochet.power(), ricochet.reach());
        this.ricochet = ricochet;
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    protected float getAirDrag() {
        return 1;
    }

    @Override
    void trail(ServerLevel level) {
        Show.puff(level, ParticleTypes.END_ROD, position(), 1 + walls, 0.05, 0);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server && ricochet != null && hit.getEntity() instanceof LivingEntity monster) {
            WeaponAbilities.strike(server, monster, this, getOwner(), ricochet.powerAfter(walls));
            Show.sound(monster, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.9F + walls * 0.15F);
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide() || ricochet == null) {
            return;
        }
        if (++walls > ricochet.bounces()) {
            discard();
            return;
        }
        Vec3 normal = hit.getDirection().getUnitVec3();
        Vec3 way = getDeltaMovement();
        setPos(hit.getLocation().add(normal.scale(getBbWidth() / 2)));
        setDeltaMovement(way.subtract(normal.scale(2 * way.dot(normal))));
        needsSync = true;
        Show.sound(this, SoundEvents.AMETHYST_BLOCK_HIT, 1.0F, 1.0F + walls * 0.2F);
    }
}
