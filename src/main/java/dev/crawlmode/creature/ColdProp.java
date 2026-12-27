package dev.crawlmode.creature;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class ColdProp extends Entity {
    public enum Form { CRATE, SNOWBALL, CLEAVER, STATUE }

    private static final int GLIDES_FOR = 2;
    private static final int LEFT_ALONE_FOR = 3;
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ColdProp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ColdProp.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(ColdProp.class, EntityDataSerializers.FLOAT);

    private int leftAlone;
    private float rolled;
    private float rolledBefore;

    public ColdProp(EntityType<? extends ColdProp> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static ColdProp show(ServerLevel level, Form form, Vec3 at, double size, double turn) {
        ColdProp prop = new ColdProp(CreatureTypes.COLD_PROP.get(), level);
        prop.getEntityData().set(FORM, form.ordinal());
        prop.moveTo(at, size, turn);
        level.addFreshEntity(prop);
        return prop;
    }

    public void moveTo(Vec3 at, double size, double turn) {
        setPos(at);
        getEntityData().set(SIZE, (float) size);
        getEntityData().set(TURN, (float) turn);
        leftAlone = 0;
    }

    public Form form() {
        return Form.values()[getEntityData().get(FORM)];
    }

    public float size() {
        return getEntityData().get(SIZE);
    }

    public float turn() {
        return getEntityData().get(TURN);
    }

    public float rolled(float partialTicks) {
        return Mth.lerp(partialTicks, rolledBefore, rolled);
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, GLIDES_FOR);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FORM, 0);
        builder.define(SIZE, 1F);
        builder.define(TURN, 0F);
    }

    @Override
    public void tick() {
        double x = getX();
        double z = getZ();
        super.tick();
        rolledBefore = rolled;
        rolled += (float) Math.hypot(getX() - x, getZ() - z);
        if (!level().isClientSide() && ++leftAlone > LEFT_ALONE_FOR) {
            discard();
        }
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
