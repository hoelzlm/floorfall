package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.PointBlank;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

abstract class ArmProjectile extends ThrowableItemProjectile {
    private static final int LIFETIME_TICKS = 200;

    private final double power;
    private final double reach;
    private Vec3 start;

    ArmProjectile(EntityType<? extends ArmProjectile> type, Level level) {
        super(type, level);
        this.power = 0;
        this.reach = 0;
        this.start = position();
    }

    ArmProjectile(EntityType<? extends ArmProjectile> type, ServerLevel level, LivingEntity owner, ItemStack shown,
            double power, double reach) {
        super(type, owner, level, shown);
        this.power = power;
        this.reach = reach;
        this.start = position();
    }

    @Override
    protected Item getDefaultItem() {
        return Items.GOLD_NUGGET;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return Monsters.isMonster(entity) && super.canHitEntity(entity);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel) {
            PointBlank.hit(this, this::canHitEntity).ifPresent(this::hitTargetOrDeflectSelf);
        }
        if (isRemoved()) {
            return;
        }
        super.tick();
        if (level() instanceof ServerLevel server && !isRemoved()) {
            trail(server);
            if (position().distanceTo(start) >= reach) {
                reachedItsEnd();
            }
            if (tickCount > LIFETIME_TICKS) {
                discard();
            }
        }
    }

    abstract void trail(ServerLevel level);

    void reachedItsEnd() {
        discard();
    }

    boolean strike(ServerLevel level, LivingEntity monster) {
        return WeaponAbilities.strike(level, monster, this, getOwner(), power);
    }
}
