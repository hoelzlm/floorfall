package dev.crawlmode.train;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.combat.Monsters;
import dev.crawlmode.combat.Targets;
import dev.crawlmode.engine.ModId;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.train.Service;
import dev.crawlmode.engine.train.TrainLine;
import dev.crawlmode.engine.train.TrainRun;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class NightTrain extends Entity {
    private static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.parse(ModId.of("night_train")));
    private static final SoundEvent BELL = sound("train_bell");
    private static final SoundEvent RUMBLE = sound("train_rumble");
    private static final SoundEvent HORN = sound("train_horn");
    private static final double WORTH_THE_TRIP = 24;
    private static final double HEARD_FROM = 40;
    private static final int BELL_EVERY = 10;
    private static final int RUMBLE_EVERY = 30;
    private static final double THROW = 0.85;
    private static final double LIFT = 0.35;
    private static final EntityDataAccessor<Integer> SERVICE = SynchedEntityData.defineId(NightTrain.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DEPARTURE = SynchedEntityData.defineId(NightTrain.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> HEADING = SynchedEntityData.defineId(NightTrain.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WAY = SynchedEntityData.defineId(NightTrain.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HALF_WIDTH = SynchedEntityData.defineId(NightTrain.class, EntityDataSerializers.FLOAT);

    private final Set<Integer> struck = new HashSet<>();
    private TrainRun run;
    private Consumer<LivingEntity> greeting;

    public NightTrain(EntityType<? extends NightTrain> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID + "_floor_4", name));
    }

    public static void depart(ServerLevel level, TrainRun run) {
        depart(level, run, FloorLayout.FLOOR_Y + 1);
    }

    public static void depart(ServerLevel level, TrainRun run, double y) {
        if (level.players().stream().noneMatch(crawler -> !crawler.isSpectator() && isWithin(run.line(), crawler, WORTH_THE_TRIP))) {
            return;
        }
        TrainLine.Point start = run.start();
        NightTrain train = appear(level, new Vec3(start.x(), y, start.z()), run.yaw(), run.line().length(),
                run.line().halfWidth(), Service.NIGHT_LINE);
        train.run = run;
    }

    public static NightTrain appear(ServerLevel level, Vec3 start, float yaw, double way, double halfWidth, Service service) {
        NightTrain train = new NightTrain(Trains.NIGHT_TRAIN.get(), level);
        train.setPos(start);
        train.getEntityData().set(SERVICE, service.ordinal());
        train.getEntityData().set(DEPARTURE, level.getGameTime());
        train.getEntityData().set(HEADING, yaw);
        train.getEntityData().set(WAY, (float) way);
        train.getEntityData().set(HALF_WIDTH, (float) halfWidth);
        level.addFreshEntity(train);
        return train;
    }

    public static void call(ServerLevel level, Vec3 start, float yaw, double way, double halfWidth, Consumer<LivingEntity> greeting) {
        appear(level, start, yaw, way, halfWidth, Service.CALLED).greeting = greeting;
    }

    private static boolean isWithin(TrainLine line, Entity entity, double reach) {
        TrainLine.Point nearest = line.nearestPoint(entity.getX(), entity.getZ());
        return Math.hypot(nearest.x() - entity.getX(), nearest.z() - entity.getZ()) <= reach;
    }

    public Service service() {
        return Service.values()[getEntityData().get(SERVICE)];
    }

    public float heading() {
        return getEntityData().get(HEADING);
    }

    public float way() {
        return getEntityData().get(WAY);
    }

    public float halfWidth() {
        return getEntityData().get(HALF_WIDTH);
    }

    public float age(float partialTicks) {
        return level().getGameTime() - getEntityData().get(DEPARTURE) + partialTicks;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SERVICE, 0);
        builder.define(DEPARTURE, 0L);
        builder.define(HEADING, 0F);
        builder.define(WAY, 1F);
        builder.define(HALF_WIDTH, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        int age = (int) age(0);
        if (age > service().lastTick(way())) {
            discard();
        } else if (run != null) {
            sound(level, age);
            level.getEntitiesOfClass(LivingEntity.class, track(), victim -> isInTheWay(victim, age)).forEach(victim -> strike(level, victim));
        } else if (greeting != null) {
            greet(level, age);
        }
    }

    private void greet(ServerLevel level, int age) {
        Vec3 ahead = Vec3.directionFromRotation(0, heading());
        AABB track = new AABB(position(), position().add(ahead.scale(way()))).inflate(halfWidth(), 0, halfWidth())
                .expandTowards(0, TrainRun.HEIGHT, 0);
        for (LivingEntity monster : level.getEntitiesOfClass(LivingEntity.class, track, Monsters::isMonster)) {
            Vec3 to = monster.position().subtract(position());
            double along = to.x * ahead.x + to.z * ahead.z;
            boolean onTrack = along >= 0 && along <= way() && Math.abs(to.x * ahead.z - to.z * ahead.x) <= halfWidth() + monster.getBbWidth() / 2;
            if (onTrack && !struck.contains(monster.getId()) && service().isPassing(age, along, monster.getBbWidth() / 2)
                    && Targets.isOpen(level, position().add(ahead.scale(along)).add(0, 1, 0), monster)) {
                struck.add(monster.getId());
                greeting.accept(monster);
            }
        }
    }

    private void sound(ServerLevel level, int age) {
        boolean announced = run.isAnnounced(age);
        for (ServerPlayer crawler : level.players()) {
            if (!isWithin(run.line(), crawler, HEARD_FROM)) {
                continue;
            }
            TrainLine.Point near = run.line().nearestPoint(crawler.getX(), crawler.getZ());
            Vec3 at = new Vec3(near.x(), getY(), near.z());
            if (announced && age % BELL_EVERY == 0) {
                crawler.connection.send(heard(BELL, at, 1));
            }
            if (age % RUMBLE_EVERY == 0) {
                crawler.connection.send(heard(RUMBLE, at, announced ? 0.7F : 1.4F));
            }
            if (age == 0) {
                crawler.connection.send(heard(HORN, at, 1));
            }
        }
    }

    private ClientboundSoundPacket heard(SoundEvent sound, Vec3 at, float volume) {
        return new ClientboundSoundPacket(Holder.direct(sound), SoundSource.HOSTILE, at.x, at.y, at.z, volume, 1, getRandom().nextLong());
    }

    private AABB track() {
        TrainLine.Point far = run.line().at(run.forwards() ? run.line().length() : 0);
        return new AABB(position(), new Vec3(far.x(), getY() + TrainRun.HEIGHT, far.z())).inflate(halfWidth(), 0, halfWidth());
    }

    private boolean isInTheWay(LivingEntity victim, int age) {
        return victim.isAlive() && !victim.isSpectator() && !struck.contains(victim.getId())
                && (victim instanceof Player || Monsters.isMonster(victim) && !Monsters.isBoss(victim))
                && run.strikes(age, victim.getX(), victim.getZ(), victim.getBbWidth() / 2);
    }

    private void strike(ServerLevel level, LivingEntity victim) {
        struck.add(victim.getId());
        double share = victim instanceof Player ? TrainRun.CRAWLER_SHARE : TrainRun.MONSTER_SHARE;
        DamageSource source = level.damageSources().source(DAMAGE);
        if (victim.hurtServer(level, source, (float) (victim.getMaxHealth() * share))) {
            TrainLine.Point aside = run.line().aside(victim.getX(), victim.getZ());
            victim.setDeltaMovement(aside.x() * THROW, LIFT, aside.z() * THROW);
            victim.syncVelocity = true;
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
