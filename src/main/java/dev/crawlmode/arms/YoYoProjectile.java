package dev.crawlmode.arms;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.arms.HeldAbility;
import dev.crawlmode.engine.arms.Turns;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class YoYoProjectile extends ArmProjectile {
    private static final DustParticleOptions STRING = new DustParticleOptions(0xF4F0E0, 0.4F);
    private static final double STRING_STEP = 0.4;
    private static final double SPIN_RADIUS = 0.45;
    private static final double WALL_GAP = 0.25;

    private final Turns turns = new Turns(HeldAbility.YoYo.PAUSE_TICKS);
    private final double length;

    YoYoProjectile(EntityType<? extends YoYoProjectile> type, Level level) {
        super(type, level);
        this.length = 0;
    }

    YoYoProjectile(ServerLevel level, LivingEntity owner, ItemStack weapon, HeldAbility.YoYo yoyo) {
        super(Arms.YOYO.get(), level, owner, weapon, yoyo.power(), yoyo.reach());
        this.length = yoyo.reach();
        setPos(WeaponAbilities.muzzle(owner));
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) {
            super.tick();
        } else if (getOwner() instanceof ServerPlayer crawler && crawler.isAlive() && crawler.level() == level && crawler.isUsingItem()
                && SignatureWeaponItem.abilityOf(crawler.getUseItem()) instanceof HeldAbility.YoYo) {
            tickCount++;
            steer(level, crawler);
        } else {
            Show.sound(this, SoundEvents.FISHING_BOBBER_RETRIEVE, 0.8F, 1.4F);
            discard();
        }
    }

    private void steer(ServerLevel level, ServerPlayer crawler) {
        Vec3 eye = crawler.getEyePosition();
        Vec3 look = crawler.getLookAngle();
        Vec3 wanted = Targets.untilBlocked(crawler, eye, eye.add(look.scale(length))).subtract(look.scale(WALL_GAP));
        Vec3 way = wanted.subtract(position());
        Vec3 step = way.length() <= HeldAbility.YoYo.SPEED ? way : way.normalize().scale(HeldAbility.YoYo.SPEED);
        Vec3 ahead = position().add(step).add(step.normalize().scale(WALL_GAP));
        if (Targets.untilBlocked(this, position(), ahead).distanceTo(ahead) < 1.0e-3) {
            setDeltaMovement(step);
            setPos(position().add(step));
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        needsSync = true;
        for (LivingEntity monster : Targets.monstersInTheOpen(level, position(), SPIN_RADIUS)) {
            if (canHitEntity(monster) && turns.take(monster.getId(), level.getGameTime())) {
                strike(level, monster);
                Show.sound(monster, SoundEvents.PLAYER_ATTACK_STRONG, 0.6F, 1.8F);
            }
        }
        trail(level);
    }

    @Override
    void trail(ServerLevel level) {
        if (tickCount % 2 == 0 && getOwner() instanceof LivingEntity crawler) {
            Show.line(level, STRING, WeaponAbilities.muzzle(crawler), position(), STRING_STEP, 0);
        }
    }
}
