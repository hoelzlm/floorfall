package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.arms.WeaponAbility;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class BoomerangProjectile extends ArmProjectile {
    private static final double RETURN_SPEED = 1.1;
    private static final double CATCH_DISTANCE = 1.4;
    private static final double RETURN_MARGIN = 0.4;
    private static final int LONGEST_RETURN_TICKS = 100;

    private final Set<Integer> struckThisLeg = new HashSet<>();
    private boolean returning;
    private int returnTicks;

    BoomerangProjectile(EntityType<? extends BoomerangProjectile> type, Level level) {
        super(type, level);
    }

    BoomerangProjectile(ServerLevel level, LivingEntity owner, ItemStack weapon, WeaponAbility.Boomerang boomerang) {
        super(Arms.BOOMERANG.get(), level, owner, weapon, boomerang.power(), boomerang.reach());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !struckThisLeg.contains(entity.getId()) && super.canHitEntity(entity);
    }

    @Override
    public void tick() {
        if (returning && level() instanceof ServerLevel server) {
            flyHome(server);
        } else {
            super.tick();
        }
    }

    private void flyHome(ServerLevel level) {
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level || ++returnTicks > LONGEST_RETURN_TICKS) {
            discard();
            return;
        }
        Vec3 home = owner.getBoundingBox().getCenter().subtract(position());
        if (home.length() <= CATCH_DISTANCE) {
            Show.sound(owner, SoundEvents.CHAIN_PLACE, 1.0F, 1.6F);
            discard();
            return;
        }
        setDeltaMovement(home.normalize().scale(RETURN_SPEED));
        setPos(position().add(getDeltaMovement()));
        needsSync = true;
        for (LivingEntity monster : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RETURN_MARGIN), this::canHitEntity)) {
            hit(level, monster);
        }
        trail(level);
    }

    @Override
    void trail(ServerLevel level) {
        Show.puff(level, ParticleTypes.CRIT, position(), 2, 0.1, 0);
    }

    @Override
    void reachedItsEnd() {
        turnBack();
    }

    private void turnBack() {
        if (!returning) {
            returning = true;
            struckThisLeg.clear();
            Show.sound(this, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.7F);
        }
    }

    private void hit(ServerLevel level, LivingEntity monster) {
        struckThisLeg.add(monster.getId());
        strike(level, monster);
        Show.sound(monster, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.4F);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity monster) {
            hit(server, monster);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide()) {
            turnBack();
        }
    }
}
