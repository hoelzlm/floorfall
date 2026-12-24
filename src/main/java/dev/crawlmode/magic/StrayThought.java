package dev.crawlmode.magic;

import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.PointBlank;
import dev.crawlmode.combat.Show;
import dev.crawlmode.engine.magic.SpellDef;
import dev.crawlmode.engine.magic.SpellStrength;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class StrayThought extends ThrowableProjectile {
    private static final double SPEED = 0.85;
    private static final int SAME_MONSTER_EVERY = 10;
    private static final double OFF_THE_WALL = 0.2;

    private final Map<UUID, Integer> struck = new HashMap<>();
    private ServerPlayer thinker;
    private int colour;
    private double damage;
    private int life;

    public StrayThought(EntityType<? extends StrayThought> type, Level level) {
        super(type, level);
    }

    static boolean think(ServerLevel level, ServerPlayer caster, SpellDef spell, SpellStrength strength) {
        StrayThought thought = new StrayThought(Magic.STRAY_THOUGHT.get(), level);
        thought.colour = spell.colour();
        thought.damage = strength.power();
        thought.life = strength.ticks();
        thought.thinker = caster;
        thought.setOwner(caster);
        Vec3 heading = caster.getLookAngle();
        thought.setPos(caster.getEyePosition().add(heading.scale(0.3)).add(0, -0.2, 0));
        thought.setDeltaMovement(heading.scale(SPEED));
        level.addFreshEntity(thought);
        return true;
    }

    static void leaveWith(ServerLevel level, ServerPlayer caster) {
        List.copyOf(level.getEntities(Magic.STRAY_THOUGHT.get(), thought -> thought.thinker == caster)).forEach(StrayThought::discard);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    protected float getAirDrag() {
        return 1;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && Monsters.isMonster(entity)
                && tickCount - struck.getOrDefault(entity.getUUID(), -SAME_MONSTER_EVERY) >= SAME_MONSTER_EVERY;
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
        if (level() instanceof ServerLevel level && !isRemoved()) {
            if (tickCount > life || thinker == null || thinker.isRemoved() || thinker.level() != level || thinker.isSpectator()) {
                Show.puff(level, SpellShow.mote(colour), position(), 20, 0.1, 0.12);
                discard();
            } else {
                Show.puff(level, SpellShow.mote(colour), position().subtract(getDeltaMovement().scale(0.5)), 1, 0.08, 0.01);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel level && hit.getEntity() instanceof LivingEntity victim && thinker != null) {
            struck.put(victim.getUUID(), tickCount);
            SpellDamage.hurt(level, this, thinker, victim, damage);
            Show.sound(level, position(), SoundEvents.SLIME_BLOCK_HIT, 0.8F, 1.6F);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        Vec3 wall = hit.getDirection().getUnitVec3();
        Vec3 way = getDeltaMovement();
        setDeltaMovement(way.subtract(wall.scale(2 * way.dot(wall))));
        setPos(hit.getLocation().add(wall.scale(OFF_THE_WALL)));
        needsSync = true;
        if (level() instanceof ServerLevel level) {
            Show.sound(level, position(), SoundEvents.SLIME_BLOCK_STEP, 0.6F, 1.8F);
        }
    }
}
