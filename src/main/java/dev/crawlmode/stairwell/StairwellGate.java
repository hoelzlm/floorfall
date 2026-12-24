package dev.crawlmode.stairwell;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.GateBox;
import dev.crawlmode.engine.floorgen.GateLook;
import dev.crawlmode.engine.stairwell.Motion;
import dev.crawlmode.engine.stairwell.OpeningShow;
import dev.crawlmode.engine.stairwell.StairwellSign;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class StairwellGate extends Entity {
    public static final int NO_TIME = -1;
    private static final long SEALED = -1;
    private static final long LONG_AGO = 0;
    private static final double VISIBLE_BLOCKS = 64;
    private static final double DEPTH_OF_THE_LIGHT = 4;
    private static final int GRIND_EVERY = 9;
    private static final int HUM_EVERY = 90;
    private static final int MOTES_EVERY = 3;
    private static final float HEARD_NEARBY = 1.6F;

    private static final EntityDataAccessor<String> PICTURE = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> BEYOND = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> MOTION = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GLOW = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WIDTH = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEIGHT = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BOARD = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SECONDS = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> OPENED_AT = SynchedEntityData.defineId(StairwellGate.class, EntityDataSerializers.LONG);

    StairwellGate(EntityType<StairwellGate> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static StairwellGate raise(ServerLevel level, CellPos cell, FloorTemplate room, GateLook look, boolean open) {
        StairwellGate gate = new StairwellGate(StairwellGates.TYPE.get(), level);
        GateBox box = room.gateBox();
        SynchedEntityData data = gate.getEntityData();
        data.set(PICTURE, look.picture());
        data.set(BEYOND, look.beyond());
        data.set(MOTION, look.motion().ordinal());
        data.set(GLOW, look.glow());
        data.set(WIDTH, box.width());
        data.set(HEIGHT, box.height());
        data.set(BOARD, (float) (room.boardHeight() - box.from().y()));
        data.set(OPENED_AT, open ? LONG_AGO : SEALED);
        gate.setPos(cell.originX() + box.middleX(), FloorLayout.FLOOR_Y + box.from().y(), cell.originZ() + box.middleZ());
        gate.setYRot(Direction.getApproximateNearest(box.front().dx, 0, box.front().dz).toYRot());
        level.addFreshEntity(gate);
        return gate;
    }

    void startOpening() {
        getEntityData().set(OPENED_AT, level().getGameTime());
    }

    void show(Optional<StairwellSign> sign) {
        getEntityData().set(SECONDS, sign.map(shown -> (int) Math.ceilDiv(shown.ticksLeft(), Clock.TICKS_PER_SECOND)).orElse(NO_TIME));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PICTURE, "");
        builder.define(BEYOND, "");
        builder.define(MOTION, 0);
        builder.define(GLOW, 0);
        builder.define(WIDTH, 1);
        builder.define(HEIGHT, 1);
        builder.define(BOARD, 0F);
        builder.define(SECONDS, NO_TIME);
        builder.define(OPENED_AT, SEALED);
    }

    public String picture() {
        return getEntityData().get(PICTURE);
    }

    public String beyond() {
        return getEntityData().get(BEYOND);
    }

    public Motion motion() {
        return Motion.values()[getEntityData().get(MOTION)];
    }

    public int glow() {
        return getEntityData().get(GLOW);
    }

    public int width() {
        return getEntityData().get(WIDTH);
    }

    public int height() {
        return getEntityData().get(HEIGHT);
    }

    public float boardRise() {
        return getEntityData().get(BOARD);
    }

    public int seconds() {
        return getEntityData().get(SECONDS);
    }

    public boolean isOpen() {
        return getEntityData().get(OPENED_AT) != SEALED;
    }

    public double openFor(float partialTick) {
        return isOpen() ? level().getGameTime() - getEntityData().get(OPENED_AT) + partialTick : 0;
    }

    public double lightOn(Vec3 feet) {
        Vec3 front = Vec3.directionFromRotation(0, getYRot());
        Vec3 away = feet.subtract(position());
        double aside = Math.abs(away.x * front.z - away.z * front.x);
        boolean isInTheGateway = aside < width() / 2.0 && away.y > -2 && away.y < height();
        double beyond = -away.dot(front);
        return isInTheGateway && beyond < DEPTH_OF_THE_LIGHT ? Math.clamp((beyond + 1) / 1.3, 0, 1) * Motion.openShare(openFor(0)) : 0;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < VISIBLE_BLOCKS * VISIBLE_BLOCKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            long since = Math.round(openFor(0));
            if (isOpen() && since <= OpeningShow.LASTS) {
                announce(server, (int) since);
            }
        } else {
            breathe();
        }
    }

    private Vec3 ahead(double out, double up, double aside) {
        Vec3 front = Vec3.directionFromRotation(0, getYRot());
        return position().add(front.scale(out)).add(front.z * aside, up, -front.x * aside);
    }

    private void announce(ServerLevel level, int since) {
        if (since == 1) {
            sound(SoundEvents.BELL_BLOCK, HEARD_NEARBY, 0.5F);
            sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.6F, 0.5F);
        }
        if (since < Motion.TICKS && since % GRIND_EVERY == 2) {
            sound(SoundEvents.PISTON_EXTEND, 1.2F, 0.5F + 0.002F * since);
            sound(SoundEvents.CHAIN_PLACE, 1.2F, 0.6F);
            Vec3 sill = ahead(0.6, 0.2, 0);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, sill.x, sill.y, sill.z, 5, width() / 3.0, 0.1, 0.4, 0.01);
        }
        if (since == Motion.TICKS) {
            sound(SoundEvents.ANVIL_LAND, 0.7F, 0.5F);
            sound(SoundEvents.BEACON_ACTIVATE, HEARD_NEARBY, 0.8F);
            Vec3 middle = ahead(1.5, height() / 2.0, 0);
            level.sendParticles(new DustParticleOptions(glow(), 2), middle.x, middle.y, middle.z, 60, width() / 3.0, height() / 4.0, width() / 3.0, 0);
            level.sendParticles(ParticleTypes.END_ROD, middle.x, middle.y, middle.z, 40, width() / 3.0, height() / 4.0, width() / 3.0, 0.08);
        }
        if (since == Motion.TICKS / 2 || since == Motion.TICKS) {
            sound(SoundEvents.BELL_BLOCK, HEARD_NEARBY, since == Motion.TICKS ? 0.8F : 0.6F);
        }
    }

    private void breathe() {
        if (isOpen() && openFor(0) > Motion.TICKS / 2.0 && tickCount % MOTES_EVERY == 0) {
            Vec3 at = ahead(-0.5 + random.nextDouble() * 5, random.nextDouble() * height() * 0.7, (random.nextDouble() - 0.5) * width());
            Vec3 drift = ahead(1, 0.9, 0).subtract(position()).scale(0.03 + 0.03 * random.nextDouble());
            level().addParticle(random.nextBoolean() ? ParticleTypes.END_ROD : new DustParticleOptions(glow(), 1), at.x, at.y, at.z, drift.x, drift.y, drift.z);
        }
        if (tickCount % HUM_EVERY == 1 && level().players().stream().filter(Player::isLocalPlayer).anyMatch(this::isInTheRoomOf)) {
            level().playLocalSound(getX(), getY(), getZ(), isOpen() ? SoundEvents.BEACON_AMBIENT : SoundEvents.RESPAWN_ANCHOR_AMBIENT,
                    SoundSource.AMBIENT, isOpen() ? 0.9F : 0.35F, isOpen() ? 0.7F : 0.5F, false);
        }
    }

    private boolean isInTheRoomOf(Player crawler) {
        return CellPos.containing(crawler.getBlockX(), crawler.getBlockZ()).equals(CellPos.containing(getBlockX(), getBlockZ()));
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + height(), getZ(), sound, SoundSource.BLOCKS, volume, pitch);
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
