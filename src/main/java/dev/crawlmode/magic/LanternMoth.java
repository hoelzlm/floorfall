package dev.crawlmode.magic;

import dev.crawlmode.combat.Show;
import dev.crawlmode.combat.Targets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

public final class LanternMoth extends Entity {
    private static final int DUST_EVERY = 30;
    private static final int DUST_LASTS = 50;
    private static final double AS_GOOD_AS_LOST = 12;

    private ServerPlayer owner;
    private int colour;
    private int life;
    private double radius;
    private BlockPos lit;

    public LanternMoth(EntityType<? extends LanternMoth> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void follow(ServerLevel level, ServerPlayer owner, int colour, int life, double radius) {
        of(level, owner).forEach(LanternMoth::discard);
        LanternMoth moth = new LanternMoth(Magic.MOTH.get(), level);
        moth.owner = owner;
        moth.colour = colour;
        moth.life = life;
        moth.radius = radius;
        moth.setPos(moth.perch());
        level.addFreshEntity(moth);
    }

    private static List<? extends LanternMoth> of(ServerLevel level, ServerPlayer owner) {
        return level.getEntities(Magic.MOTH.get(), moth -> moth.owner == owner);
    }

    static void leaveWith(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer owner && event.getLevel() instanceof ServerLevel level) {
            of(level, owner).forEach(LanternMoth::discard);
        }
    }

    private Vec3 perch() {
        Vec3 ahead = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 aside = ahead.cross(new Vec3(0, 1, 0));
        double flutter = tickCount * 0.11;
        Vec3 wish = owner.getEyePosition().add(ahead.scale(2)).add(aside.scale(0.8 + 0.25 * Math.sin(flutter)))
                .add(0, 0.2 + 0.15 * Math.sin(flutter * 2.3), 0);
        Vec3 eye = owner.getEyePosition();
        return eye.add(Targets.untilBlocked(owner, eye, wish).subtract(eye).scale(0.85));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (tickCount > life || owner.isRemoved() || owner.level() != level || !owner.isAlive() || owner.isSpectator()) {
            Show.puff(level, SpellShow.mote(colour), position(), 12, 0.1, 0.05);
            discard();
            return;
        }
        Vec3 way = perch().subtract(position());
        setPos(way.length() > AS_GOOD_AS_LOST ? perch() : position().add(way.scale(0.25)));
        shine(level);
        if (tickCount % 4 == 0) {
            Show.puff(level, SpellShow.mote(colour), position(), 1, 0.08, 0.005);
        }
        if (tickCount % DUST_EVERY == 1) {
            for (LivingEntity monster : Targets.monstersInTheOpen(level, position(), radius)) {
                monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, DUST_LASTS, 0, false, false), owner);
                Show.puff(level, SpellShow.mote(colour), Targets.middle(monster), 4, 0.3, 0.01);
            }
        }
    }

    private void shine(ServerLevel level) {
        BlockPos here = blockPosition();
        if (here.equals(lit)) {
            return;
        }
        if (level.getBlockState(here).isAir()) {
            goDark();
            level.setBlock(here, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LightBlock.MAX_LEVEL), Block.UPDATE_CLIENTS);
            lit = here;
        }
    }

    private void goDark() {
        if (lit != null && level().getBlockState(lit).is(Blocks.LIGHT)) {
            level().setBlock(lit, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        lit = null;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide()) {
            goDark();
        }
        super.remove(reason);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
