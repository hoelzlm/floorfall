package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.AbilityKind;
import dev.crawlmode.engine.faction.Veil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class GhostCreature extends CrawlCreature {
    private static final EntityDataAccessor<Boolean> FADED =
            SynchedEntityData.defineId(GhostCreature.class, EntityDataSerializers.BOOLEAN);
    private static final float SOLID = 0.88F;
    private static final float FAINT = 0.14F;
    private static final float FADING_SPEED = 0.12F;

    private final Veil veil = new Veil();
    private float opacity = SOLID;
    private float opacityBefore = SOLID;

    public GhostCreature(EntityType<? extends CrawlCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FADED, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new FadedWalkGoal(this, traits().keepsDistance()));
    }

    void fade(int ticks) {
        veil.fade(ticks);
        getEntityData().set(FADED, true);
    }

    public boolean isFaded() {
        return getEntityData().get(FADED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            opacityBefore = opacity;
            boolean flickers = isWindingUp() && act().filter(AbilityKind.FADE::equals).isPresent() && tickCount / 2 % 2 == 0;
            opacity = Mth.approach(opacity, isFaded() || flickers ? FAINT : SOLID, flickers ? 1 : FADING_SPEED);
        } else {
            veil.tick();
            getEntityData().set(FADED, veil.isFaded());
        }
    }

    @Override
    public float opacity(float partialTicks) {
        return Mth.lerp(partialTicks, opacityBefore, opacity);
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return isFaded() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }

    @Override
    public boolean isPickable() {
        return !isFaded() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !isFaded() && super.isPushable();
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return veil.mayHit() && super.isWithinMeleeAttackRange(target);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}
}
