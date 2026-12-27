package dev.crawlmode.creature;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.cold.Tilt;
import dev.crawlmode.engine.rail.LuggageTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GroundMark extends Entity {
    public enum Form { CIRCLE, LANE, REFUGE, CREST, JAR, SPOT, RING, HOP, FUSE, LIMELIGHT, FACADE,
            PORTRAIT,
            STAMP, RED_HALF, BLUE_HALF, RED_CHARGE, BLUE_CHARGE,
            STUBBLE, FLOOD, SHALLOWS,
            LUGGAGE, LUGGAGE_MINE,
            TILTH, THORNS, GATEWAY,
            SAFE_LANE,
            BRINK, SLOPE, SLIDE,
            ROD,
            QUILL_GAP, WAKE }

    private static final double WIDEST_LIGHT = 5;
    private static final double CREST_HEIGHT = 2.6;
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(GroundMark.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TICKS = SynchedEntityData.defineId(GroundMark.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HALF_WIDTH = SynchedEntityData.defineId(GroundMark.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(GroundMark.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(GroundMark.class, EntityDataSerializers.FLOAT);

    public static final float JAR_PROPORTION = 1.15F;

    public GroundMark(EntityType<? extends GroundMark> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static GroundMark circle(ServerLevel level, Form form, Vec3 centre, double radius, int ticks) {
        GroundMark mark = new GroundMark(CreatureTypes.GROUND_MARK.get(), level);
        mark.setPos(centre);
        mark.show(form, radius, radius * 2, ticks);
        level.addFreshEntity(mark);
        return mark;
    }

    static void jar(ServerLevel level, Vec3 centre, double radius, int falls, int ticks) {
        jar(level, centre, radius, radius * JAR_PROPORTION, falls, ticks);
    }

    public static void jar(ServerLevel level, Vec3 centre, double radius, double height, int falls, int ticks) {
        GroundMark mark = circle(level, Form.JAR, centre, radius, ticks);
        mark.getEntityData().set(LENGTH, (float) height);
        mark.getEntityData().set(TURN, (float) falls / ticks);
    }

    public float landsAt() {
        return getEntityData().get(TURN);
    }

    static GroundMark luggage(ServerLevel level, Vec3 centre, double radius, int tag, int ticks) {
        GroundMark mark = circle(level, Form.LUGGAGE, centre, radius, ticks);
        mark.getEntityData().set(TURN, (float) tag);
        return mark;
    }

    static GroundMark claim(ServerLevel level, Vec3 centre, double radius, int tag, int owner, int ticks) {
        GroundMark mark = circle(level, Form.LUGGAGE_MINE, centre, radius, ticks);
        mark.getEntityData().set(TURN, (float) (owner * LuggageTag.values().length + tag));
        return mark;
    }

    static GroundMark lane(ServerLevel level, Lane lane, double y, int ticks) {
        GroundMark mark = new GroundMark(CreatureTypes.GROUND_MARK.get(), level);
        mark.aim(lane, y);
        mark.show(Form.LANE, lane.halfWidth(), lane.length(), ticks);
        level.addFreshEntity(mark);
        return mark;
    }

    public static GroundMark facade(ServerLevel level, Lane falls, double y, int ticks) {
        GroundMark mark = new GroundMark(CreatureTypes.GROUND_MARK.get(), level);
        mark.aim(falls, y);
        mark.show(Form.FACADE, falls.halfWidth(), falls.length(), ticks);
        level.addFreshEntity(mark);
        return mark;
    }

    static GroundMark safeLane(ServerLevel level, Lane lane, double y, int ticks) {
        GroundMark mark = lane(level, lane, y, ticks);
        mark.getEntityData().set(FORM, Form.SAFE_LANE.ordinal());
        return mark;
    }

    static GroundMark portrait(ServerLevel level, Lane beam, double y, int number, int ticks) {
        GroundMark mark = new GroundMark(CreatureTypes.GROUND_MARK.get(), level);
        mark.aim(beam, y);
        mark.show(Form.PORTRAIT, beam.halfWidth(), number, ticks);
        level.addFreshEntity(mark);
        return mark;
    }

    static GroundMark half(ServerLevel level, Form form, Lane lane, double y, int ticks) {
        GroundMark mark = lane(level, lane, y, ticks);
        mark.getEntityData().set(FORM, form.ordinal());
        return mark;
    }

    static GroundMark rod(ServerLevel level, Vec3 foot, double height, int ticks) {
        GroundMark mark = circle(level, Form.ROD, foot, 0.5, ticks);
        mark.getEntityData().set(LENGTH, (float) height);
        return mark;
    }

    static boolean isInTheLimelight(ServerLevel level, Entity who) {
        return !level.getEntitiesOfClass(GroundMark.class, who.getBoundingBox().inflate(WIDEST_LIGHT, 3, WIDEST_LIGHT),
                mark -> mark.form() == Form.LIMELIGHT && who.position().subtract(mark.position()).horizontalDistance() <= mark.halfWidth()).isEmpty();
    }

    static GroundMark crest(ServerLevel level, Lane lane, double y, int ticks) {
        GroundMark mark = new GroundMark(CreatureTypes.GROUND_MARK.get(), level);
        mark.aim(lane, y);
        mark.show(Form.CREST, lane.halfWidth(), CREST_HEIGHT, ticks);
        level.addFreshEntity(mark);
        return mark;
    }

    static GroundMark ring(ServerLevel level, Form form, Vec3 centre, double inner, double outer, int ticks) {
        GroundMark mark = circle(level, form, centre, outer, ticks);
        mark.getEntityData().set(TURN, (float) inner);
        return mark;
    }

    static GroundMark fuse(ServerLevel level, Lane lane, double y, int ticks) {
        GroundMark mark = lane(level, lane, y, ticks);
        mark.getEntityData().set(FORM, Form.FUSE.ordinal());
        return mark;
    }

    static GroundMark stubble(ServerLevel level, Lane lane, double y, int ticks) {
        GroundMark mark = lane(level, lane, y, ticks);
        mark.getEntityData().set(FORM, Form.STUBBLE.ordinal());
        return mark;
    }

    static GroundMark around(ServerLevel level, Form form, Vec3 lairCentre, Vec3 centre, double radius, int ticks) {
        GroundMark mark = circle(level, form, lairCentre, radius, ticks);
        mark.getEntityData().set(LENGTH, (float) (centre.x - lairCentre.x));
        mark.getEntityData().set(TURN, (float) (centre.z - lairCentre.z));
        return mark;
    }

    static GroundMark tilth(ServerLevel level, Lane square, double y, int ticks) {
        return laid(level, Form.TILTH, square, y, ticks);
    }

    static GroundMark gateway(ServerLevel level, Lane path, double y, int ticks) {
        return laid(level, Form.GATEWAY, path, y, ticks);
    }

    private static GroundMark laid(ServerLevel level, Form form, Lane lane, double y, int ticks) {
        GroundMark mark = new GroundMark(CreatureTypes.GROUND_MARK.get(), level);
        mark.aim(lane, y);
        mark.show(form, lane.halfWidth(), lane.length(), ticks);
        level.addFreshEntity(mark);
        return mark;
    }

    static GroundMark thorns(ServerLevel level, Vec3 centre, double radius, double gapYaw, int ticks) {
        GroundMark mark = circle(level, Form.THORNS, centre, radius, ticks);
        mark.getEntityData().set(TURN, (float) gapYaw);
        return mark;
    }

    static GroundMark green(ServerLevel level, Form form, Lane lane, double y, int ticks) {
        return laid(level, form, lane, y, ticks);
    }

    void stretch(Lane lane, double y) {
        aim(lane, y);
        getEntityData().set(LENGTH, (float) lane.length());
    }

    static GroundMark brink(ServerLevel level, Lane lane, double y, int ticks) {
        GroundMark mark = lane(level, lane, y, ticks);
        mark.getEntityData().set(FORM, Form.BRINK.ordinal());
        return mark;
    }

    static GroundMark slope(ServerLevel level, Form form, Vec3 centre, double reach, double yaw, double speed, int ticks) {
        GroundMark mark = circle(level, form, centre, reach, ticks);
        mark.getEntityData().set(TURN, (float) yaw);
        mark.getEntityData().set(LENGTH, (float) speed);
        return mark;
    }

    private void carryDownhill() {
        Vec3 downhill = Vec3.directionFromRotation(0, turn());
        AABB floor = getBoundingBox().inflate(halfWidth() - getBbWidth() / 2, 0, halfWidth() - getBbWidth() / 2).expandTowards(0, Lair.HEIGHT, 0);
        for (Player player : level().getEntitiesOfClass(Player.class, floor, Player::isLocalInstanceAuthoritative)) {
            if (player.isSpectator() || player.getAbilities().flying) {
                continue;
            }
            float friction = player.onGround() ? level().getBlockState(player.blockPosition().below()).getBlock().getFriction() : 1;
            player.addDeltaMovement(downhill.scale(Tilt.pull(length(), friction)));
        }
    }

    void heat(double share) {
        getEntityData().set(TURN, (float) share);
    }

    private void show(Form form, double halfWidth, double length, int ticks) {
        getEntityData().set(FORM, form.ordinal());
        getEntityData().set(HALF_WIDTH, (float) halfWidth);
        getEntityData().set(LENGTH, (float) length);
        getEntityData().set(TICKS, ticks);
    }

    void aim(Lane lane, double y) {
        setPos(lane.x(), y, lane.z());
        getEntityData().set(TURN, (float) lane.yaw());
    }

    public Form form() {
        return Form.values()[getEntityData().get(FORM)];
    }

    public float halfWidth() {
        return getEntityData().get(HALF_WIDTH);
    }

    public float length() {
        return getEntityData().get(LENGTH);
    }

    public float turn() {
        return getEntityData().get(TURN);
    }

    public float progress(float partialTicks) {
        return Math.clamp((tickCount + partialTicks) / Math.max(1, getEntityData().get(TICKS)), 0F, 1F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FORM, 0);
        builder.define(TICKS, 1);
        builder.define(HALF_WIDTH, 1F);
        builder.define(LENGTH, 1F);
        builder.define(TURN, 0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && form() == Form.SLIDE) {
            carryDownhill();
        }
        if (!level().isClientSide() && tickCount > getEntityData().get(TICKS)) {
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
