package dev.crawlmode.magic;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SpellZone extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3fc> REACH = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.VECTOR3);
    private static final double VISIBLE_BLOCKS = 96;
    private static final double GOLDEN_ANGLE = 2.399963;

    public static final int FIRST_ROCK_LANDS = 22;
    public static final int ROCK_EVERY = 4;

    @FunctionalInterface
    interface Act {
        void tick(ServerLevel level, ServerPlayer caster, SpellZone zone);
    }

    private ServerPlayer caster;
    private Act act;

    public SpellZone(EntityType<? extends SpellZone> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static SpellZone show(ServerLevel level, ZoneKind kind, Vec3 at, int colour, double radius, int life) {
        SpellZone zone = new SpellZone(Magic.ZONE.get(), level);
        zone.setPos(at);
        SynchedEntityData data = zone.getEntityData();
        data.set(KIND, kind.ordinal());
        data.set(COLOUR, colour);
        data.set(RADIUS, (float) radius);
        data.set(LIFE, life);
        level.addFreshEntity(zone);
        return zone;
    }

    SpellZone reaching(Vec3 reach) {
        getEntityData().set(REACH, new Vector3f((float) reach.x, (float) reach.y, (float) reach.z));
        return this;
    }

    SpellZone counting(int count) {
        getEntityData().set(COUNT, count);
        return this;
    }

    SpellZone acting(ServerPlayer by, Act everyTick) {
        caster = by;
        act = everyTick;
        return this;
    }

    public ZoneKind kind() {
        return ZoneKind.values()[getEntityData().get(KIND)];
    }

    public int colour() {
        return getEntityData().get(COLOUR);
    }

    public int life() {
        return getEntityData().get(LIFE);
    }

    public int count() {
        return getEntityData().get(COUNT);
    }

    public float radius() {
        return getEntityData().get(RADIUS);
    }

    public Vec3 reach() {
        return new Vec3(getEntityData().get(REACH));
    }

    public static int rockLandsAt(int rock) {
        return FIRST_ROCK_LANDS + rock * ROCK_EVERY;
    }

    public Vec3 rockOffset(int rock) {
        double angle = rock * GOLDEN_ANGLE + getId();
        double out = radius() * Math.sqrt((rock + 0.3) / count());
        return new Vec3(out * Math.cos(angle), 0, out * Math.sin(angle));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(COLOUR, 0xFFFFFF);
        builder.define(LIFE, 1);
        builder.define(COUNT, 0);
        builder.define(RADIUS, 1F);
        builder.define(REACH, new Vector3f());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        boolean abandoned = act != null && (caster.isRemoved() || caster.level() != level || caster.isSpectator());
        if (tickCount > life() || abandoned) {
            discard();
        } else if (act != null) {
            act.tick(level, caster, this);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < VISIBLE_BLOCKS * VISIBLE_BLOCKS;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
