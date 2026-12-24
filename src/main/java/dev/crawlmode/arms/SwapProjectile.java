package dev.crawlmode.arms;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.creature.Territory;
import dev.crawlmode.engine.arms.TrickAbility;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class SwapProjectile extends ArmProjectile {
    SwapProjectile(EntityType<? extends SwapProjectile> type, Level level) {
        super(type, level);
    }

    SwapProjectile(ServerLevel level, LivingEntity owner, ItemStack weapon, TrickAbility.Swap swap) {
        super(Arms.SWAP.get(), level, owner, weapon, swap.power(), swap.reach());
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    void trail(ServerLevel level) {
        Show.puff(level, ParticleTypes.REVERSE_PORTAL, position(), 3, 0.05, 0.02);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel server && hit.getEntity() instanceof LivingEntity monster) {
            strike(server, monster);
            if (monster instanceof Mob mob && mob.isAlive() && getOwner() instanceof ServerPlayer crawler && mayTradePlaces(crawler, mob)) {
                tradePlaces(server, crawler, mob);
            }
            discard();
        }
    }

    private static boolean mayTradePlaces(ServerPlayer crawler, Mob monster) {
        return crawler.isAlive() && crawler.level() == monster.level() && !Monsters.isBoss(monster) && !crawler.isPassenger()
                && !monster.isPassenger() && Territory.mayBePutAt(monster, crawler.position())
                && fits(monster, crawler.position()) && fits(crawler, monster.position());
    }

    private static boolean fits(Entity who, Vec3 at) {
        return who.level().noBlockCollision(who, who.getBoundingBox().move(at.subtract(who.position())));
    }

    private static void tradePlaces(ServerLevel level, ServerPlayer crawler, Mob monster) {
        Vec3 there = monster.position();
        Vec3 here = crawler.position();
        Show.line(level, ParticleTypes.PORTAL, Targets.middle(crawler), Targets.middle(monster));
        monster.teleportTo(here.x, here.y, here.z);
        monster.setDeltaMovement(Vec3.ZERO);
        crawler.teleportTo(there.x, there.y, there.z);
        crawler.resetFallDistance();
        Show.puff(level, ParticleTypes.REVERSE_PORTAL, Targets.middle(monster), 25, 0.3, 0.1);
        Show.puff(level, ParticleTypes.REVERSE_PORTAL, Targets.middle(crawler), 25, 0.3, 0.1);
        Show.sound(crawler, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.0F, 1.3F);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide()) {
            Show.sound(this, SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 1.6F);
            discard();
        }
    }
}
