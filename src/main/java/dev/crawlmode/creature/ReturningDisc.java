package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class ReturningDisc implements FinaleProp.Part {
    private static final String LOOK = "disc";
    private static final double SIZE = 1.1;
    private static final double REACH = 0.35;
    private static final double CATCHES_WITHIN = 1;
    private static final int LONGEST_FLIGHT = 160;
    private static final int WHIRRS_EVERY = 4;

    private final Mob thrower;
    private final Ability ability;
    private final Vec3 heading;
    private final Set<Entity> cut = new HashSet<>();
    private boolean returns;
    private double flown;
    private int ticks;
    private boolean caught;

    private ReturningDisc(Mob thrower, Ability ability, Vec3 heading) {
        this.thrower = thrower;
        this.ability = ability;
        this.heading = heading;
    }

    static ReturningDisc cast(ServerLevel level, Mob thrower, Ability ability, LivingEntity target) {
        Vec3 from = AbilityDriver.muzzle(thrower).add(0, -0.4, 0);
        Vec3 heading = target.getBoundingBox().getCenter().subtract(from).normalize();
        ReturningDisc disc = new ReturningDisc(thrower, ability, heading);
        FinaleProp.bring(level, LOOK, SIZE, from, disc).spinning();
        return disc;
    }

    boolean isFlying() {
        return !caught;
    }

    @Override
    public boolean play(ServerLevel level, FinaleProp prop) {
        Vec3 hand = thrower.getBoundingBox().getCenter();
        if (!thrower.isAlive() || ++ticks > LONGEST_FLIGHT || returns && prop.position().distanceTo(hand) <= CATCHES_WITHIN) {
            caught = true;
            prop.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.8F, 1.4F);
            return false;
        }
        Vec3 step = (returns ? hand.subtract(prop.position()).normalize() : heading).scale(ability.speed());
        if (!returns) {
            flown += ability.speed();
            boolean wall = level.clip(new ClipContext(prop.position(), prop.position().add(step), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, prop)).getType() != HitResult.Type.MISS;
            if (wall || flown >= ability.maxRange()) {
                returns = true;
                cut.clear();
                prop.playSound(SoundEvents.SHIELD_BLOCK.value(), 0.6F, 1.8F);
                return true;
            }
        }
        for (LivingEntity victim : AbilityStrikes.foesIn(level, thrower, prop.getBoundingBox().inflate(REACH).expandTowards(step))) {
            if (cut.add(victim)) {
                AbilityStrikes.hurt(level, thrower, victim, level.damageSources().mobProjectile(prop, thrower), ability, ability.damage());
            }
        }
        prop.setPos(prop.position().add(step));
        AbilityStrikes.particles(level, ability, prop.position(), 1, 0.05, 0.01);
        if (ticks % WHIRRS_EVERY == 0) {
            prop.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.4F, returns ? 1.8F : 1.4F);
        }
        return true;
    }
}
