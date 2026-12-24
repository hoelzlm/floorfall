package dev.crawlmode.magic;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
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
    private static final EntityDataAccessor<Integer> FOLLOWS = SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.INT);
    private static final int NOBODY = -1;
    private static final double VISIBLE_BLOCKS = 96;
    private static final double GOLDEN_ANGLE = 2.399963;

    public static final int FIRST_ROCK_LANDS = 22;
    public static final int ROCK_EVERY = 4;

    @FunctionalInterface
    interface Act {
        void tick(ServerLevel level, ServerPlayer caster, SpellZone zone);
    }

    private final List<SpellZone> alongside = new ArrayList<>();
    private ServerPlayer caster;
    private Act act;
    private Consumer<SpellZone> ending = zone -> {};
    private String spell = "";
    private boolean busy;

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

    SpellZone following(Entity entity) {
        getEntityData().set(FOLLOWS, entity.getId());
        return this;
    }

    SpellZone castAs(String id) {
        spell = id;
        return this;
    }

    SpellZone ending(Consumer<SpellZone> act) {
        ending = act;
        return this;
    }

    void alongside(SpellZone other) {
        alongside.add(other);
    }

    ServerPlayer caster() {
        return caster;
    }

    void onceAtATime(Runnable act) {
        if (!busy) {
            busy = true;
            act.run();
            busy = false;
        }
    }

    static List<SpellZone> of(ServerLevel level, ServerPlayer caster, String spell) {
        return List.copyOf(level.getEntities(Magic.ZONE.get(), zone -> zone.caster == caster && zone.spell.equals(spell)));
    }

    static void leaveWith(ServerLevel level, ServerPlayer caster) {
        List.copyOf(level.getEntities(Magic.ZONE.get(), zone -> zone.caster == caster)).forEach(SpellZone::discard);
    }

    public Optional<Entity> followed() {
        int id = getEntityData().get(FOLLOWS);
        return id == NOBODY ? Optional.empty() : Optional.ofNullable(level().getEntity(id));
    }

    private boolean lostItsEntity() {
        return getEntityData().get(FOLLOWS) != NOBODY && followed().filter(Entity::isAlive).isEmpty();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        boolean first = !isRemoved();
        super.remove(reason);
        if (first && !level().isClientSide()) {
            ending.accept(this);
            alongside.forEach(SpellZone::discard);
        }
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
        builder.define(FOLLOWS, NOBODY);
        builder.define(COLOUR, 0xFFFFFF);
        builder.define(LIFE, 1);
        builder.define(COUNT, 0);
        builder.define(RADIUS, 1F);
        builder.define(REACH, new Vector3f());
    }

    @Override
    public void tick() {
        super.tick();
        followed().ifPresent(leader -> setPos(leader.position()));
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        boolean abandoned = act != null && (caster.isRemoved() || !caster.isAlive() || caster.level() != level || caster.isSpectator());
        if (tickCount > life() || abandoned || lostItsEntity()) {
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
