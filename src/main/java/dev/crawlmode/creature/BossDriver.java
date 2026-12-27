package dev.crawlmode.creature;

import dev.crawlmode.CrawlMode;
import dev.crawlmode.engine.boss.BossDef;
import dev.crawlmode.engine.boss.BossFight;
import dev.crawlmode.engine.boss.BossMoment;
import dev.crawlmode.engine.boss.BossScene;
import dev.crawlmode.engine.boss.BossStep;
import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.boss.Scattered;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityStep;
import dev.crawlmode.engine.floorgen.StandingRoom;
import dev.crawlmode.mercy.Culprits;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BossDriver implements BossScene {
    static final String TAG_HELPER = "crawlmode_helper";
    static final String TAG_DECOY = "crawlmode_decoy";
    private static final Identifier PACE = Identifier.fromNamespaceAndPath(CrawlMode.MOD_ID, "boss_pace");
    private static final int LOOKS_AROUND_EVERY = 5;
    private static final double BESIDE = 2.5;
    private static final double SMASHES_WITHIN = 1.5;

    private final CrawlCreature mob;
    private final BossDef def;
    private final BossFight fight;
    private final AbilityDriver ordinary;
    private final Hatchery hatchery;
    private final BossStaging staging;
    private final ServerBossEvent bar;
    private Signature signature;
    private int actTicks;
    private int helpers;
    private List<ServerPlayer> crawlers = List.of();
    private List<ServerPlayer> audience = List.of();
    private boolean seesACrawler;

    BossDriver(CrawlCreature mob, BossDef def, Hatchery hatchery, BossStaging staging) {
        this.mob = mob;
        this.def = def;
        this.hatchery = hatchery;
        this.staging = staging;
        this.fight = new BossFight(def, mob.getRandom()::nextInt);
        this.ordinary = new AbilityDriver(mob, List.of(), hatchery);
        this.bar = new ServerBossEvent(mob.getUUID(), Component.literal(def.name()), BossEvent.BossBarColor.valueOf(def.bar().name()),
                BossEvent.BossBarOverlay.valueOf(def.kind().barOverlay()));
        if (mob.getExistingData(CreatureCombat.LAIR).isEmpty()) {
            Territory.bindTo(mob, Lair.around(mob.getBlockX(), mob.getBlockZ()));
        }
        if (!mob.hasHome()) {
            Territory.settle(mob, mob.blockPosition());
        }
    }

    void tick(ServerLevel level) {
        if (mob.tickCount % LOOKS_AROUND_EVERY == 0) {
            lookAround(level);
        }
        BossStep step = fight.tick(this);
        if (fight.smashes()) {
            smash(level);
        }
        switch (step) {
            case BossStep.Wait() -> show(BossLook.Mood.CALM);
            case BossStep.Enter(boolean first) -> enter(level, first);
            case BossStep.Change(int phase, boolean first) -> change(level, first);
            case BossStep.Stagger(boolean first) -> reel(level, first);
            case BossStep.Reset() -> reset(level);
            case BossStep.Act(AbilityStep act) -> {
                mob.hold(false);
                show(BossLook.Mood.FIGHTING);
                act(level, act);
            }
        }
        ordinary.stepDown(floorHeight(), () -> clearFloor(level));
        bar.setProgress(mob.getHealth() / mob.getMaxHealth());
    }

    private void lookAround(ServerLevel level) {
        helpers = helpersIn(level).size();
        crawlers = level.getEntitiesOfClass(ServerPlayer.class, lairBox(), crawler -> plays(crawler) && isInLair(crawler)).stream()
                .sorted(Comparator.comparingDouble(mob::distanceToSqr)).toList();
        seesACrawler = crawlers.stream().anyMatch(mob::hasLineOfSight);
        if (!crawlers.isEmpty() && mob.getTarget() == null) {
            mob.setTarget(crawlers.getFirst());
        }
        audience = audience(level);
        showBar(level);
    }

    private List<ServerPlayer> audience(ServerLevel level) {
        Set<UUID> strikers = fight.strikers();
        return level.players().stream().filter(player -> isInLair(player) || strikers.contains(player.getUUID())).toList();
    }

    Set<UUID> strikers() {
        return fight.strikers();
    }

    void showBar(ServerLevel level) {
        List<ServerPlayer> watching = fight.isOnStage(level.getGameTime()) ? audience(level) : List.of();
        Set<ServerPlayer> gone = new HashSet<>(bar.getPlayers());
        watching.forEach(gone::remove);
        gone.forEach(bar::removePlayer);
        watching.forEach(bar::addPlayer);
    }

    private void smash(ServerLevel level) {
        List<BlockPos> smashed = new ArrayList<>();
        BlockPos.betweenClosedStream(mob.getBoundingBox().inflate(SMASHES_WITHIN)).map(BlockPos::immutable).forEach(smashed::add);
        crawlers.stream().findFirst().map(crawler -> level.clip(new ClipContext(mob.getEyePosition(), crawler.getEyePosition(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getBlockPos()).ifPresent(smashed::add);
        smashed.removeIf(at -> !staging.isPlacedByACrawler(level, at));
        smashed.forEach(at -> level.destroyBlock(at, true, mob));
        if (!smashed.isEmpty()) {
            mob.playSound(SoundEvents.RAVAGER_ATTACK, 2, 0.7F);
        }
    }

    private static boolean plays(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private void enter(ServerLevel level, boolean first) {
        mob.hold(true);
        show(BossLook.Mood.ENTERING);
        faceTheCrawler();
        if (first) {
            tell(BossMoment.ENTRANCE);
            mob.playSound(SoundEvents.RAVAGER_ROAR, 2, 0.6F);
        }
    }

    private void change(ServerLevel level, boolean first) {
        mob.hold(true);
        show(BossLook.Mood.CHANGING);
        faceTheCrawler();
        if (first) {
            endAct(level);
            ordinary.letGo(level);
            tell(BossMoment.PHASE);
            mob.playSound(SoundEvents.RAVAGER_ROAR, 2, 0.8F);
            Vec3 heart = mob.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.POOF, heart.x, heart.y, heart.z, 50, 1, 1, 1, 0.1);
            pace(fight.phase().pace());
            summon(level);
        }
    }

    private void summon(ServerLevel level) {
        double away = mob.getBbWidth() / 2 + BESIDE;
        List<StandingRoom.Spot> near = openSpots(level).stream()
                .filter(spot -> Math.abs(Math.hypot(spot.x() + 0.5 - mob.getX(), spot.z() + 0.5 - mob.getZ()) - away) <= 1.5).toList();
        List<StandingRoom.Spot> places = Scattered.over(near, fight.phase().summons().size(), 2, mob.getRandom()::nextInt);
        for (int i = 0; i < places.size(); i++) {
            Vec3 at = new Vec3(places.get(i).x() + 0.5, floorHeight(), places.get(i).z() + 0.5);
            callHelper(level, fight.phase().summons().get(i), at);
            level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.5, at.z, 20, 0.4, 0.6, 0.4, 0.05);
        }
    }

    private void reel(ServerLevel level, boolean first) {
        mob.hold(true);
        show(BossLook.Mood.STAGGERED);
        if (first) {
            endAct(level);
            ordinary.letGo(level);
            mob.playSound(SoundEvents.RAVAGER_STUNNED, 2, 0.8F);
        }
        if (mob.tickCount % 4 == 0) {
            Vec3 head = mob.getEyePosition().add(0, 0.6, 0);
            level.sendParticles(ParticleTypes.CRIT, head.x, head.y, head.z, 4, 0.6, 0.1, 0.6, 0.05);
        }
    }

    private void reset(ServerLevel level) {
        endAct(level);
        ordinary.letGo(level);
        dismiss(level);
        mob.hold(false);
        mob.setTarget(null);
        mob.setHealth(mob.getMaxHealth());
        pace(1);
        show(BossLook.Mood.CALM);
        tell(BossMoment.RESET);
        bar.removeAllPlayers();
    }

    void die(ServerLevel level) {
        endAct(level);
        ordinary.letGo(level);
        dismiss(level);
        bar.setProgress(0);
        audience = audience(level);
        tell(BossMoment.SEND_OFF);
        bar.removeAllPlayers();
    }

    void leave() {
        bar.removeAllPlayers();
    }

    private void act(ServerLevel level, AbilityStep step) {
        switch (step) {
            case AbilityStep.WindUp(Ability ability, boolean first) when ability.kind().isSignature() -> {
                mob.getNavigation().stop();
                if (first) {
                    endAct(level);
                    signature = Signature.of(this, ability);
                    actTicks = 0;
                    mob.showWindup(ability.kind(), ability.windup());
                    ordinary.playSound(ability);
                }
                if (signature.turnsWithItsTarget()) {
                    faceTheCrawler();
                }
                signature.windUp(level, actTicks++);
            }
            case AbilityStep.Strike(Ability ability) when ability.kind().isSignature() -> {
                mob.getNavigation().stop();
                mob.showStrike(ability.kind(), Math.max(1, ability.active()));
                actTicks = 1;
                signature.strike(level);
            }
            case AbilityStep.Sustain(Ability ability) when ability.kind().isSignature() -> {
                mob.getNavigation().stop();
                if (signature != null) {
                    signature.sustain(level, actTicks++);
                }
            }
            case AbilityStep.WindUp(Ability ability, boolean first) -> {
                if (first) {
                    endAct(level);
                    signature = new Warned(this, ability);
                    actTicks = 0;
                }
                signature.windUp(level, actTicks++);
                ordinary.carryOut(level, step);
            }
            case AbilityStep.Strike(Ability ability) -> {
                endAct(level);
                ordinary.carryOut(level, step);
            }
            case AbilityStep.Sustain(Ability ability) -> ordinary.carryOut(level, step);
            case AbilityStep.Rest() -> {
                endAct(level);
                ordinary.carryOut(level, step);
            }
        }
    }

    private void endAct(ServerLevel level) {
        if (signature != null) {
            signature.end(level);
            signature = null;
            mob.showRest();
        }
    }

    private void tell(BossMoment moment) {
        staging.staged(def.id(), moment, fight.phaseNumber(), audience);
    }

    private void pace(double share) {
        var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(PACE);
        if (share != 1) {
            speed.addTransientModifier(new AttributeModifier(PACE, share - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private void show(BossLook.Mood mood) {
        mob.show(new BossLook(mood, phase(), fight.isGuarded(helpers), false));
    }

    private void dismiss(ServerLevel level) {
        for (Mob helper : helpersIn(level)) {
            Vec3 at = helper.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 15, 0.3, 0.4, 0.3, 0.03);
            helper.discard();
        }
        helpers = 0;
    }

    private List<Mob> helpersIn(ServerLevel level) {
        return level.getEntitiesOfClass(Mob.class, lairBox(), other -> other.isAlive() && other.entityTags().contains(TAG_HELPER));
    }

    Optional<Mob> callDecoy(ServerLevel level, String offshoot, Vec3 at) {
        Optional<Mob> called = hatchery.call(level, mob, offshoot, at);
        called.ifPresent(decoy -> decoy.addTag(TAG_DECOY));
        return called;
    }

    void callHelper(ServerLevel level, String offshoot, Vec3 at) {
        hatchery.call(level, mob, offshoot, at).ifPresent(helper -> {
            helper.addTag(TAG_HELPER);
            helpers++;
        });
    }

    boolean shrugsOff(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return !fight.isHurtBy(source.getEntity() != null && isInLair(source.getEntity()));
    }

    float admit(DamageSource source, float damage) {
        Culprits.behind(source.getEntity()).filter(id -> mob.level().getPlayerByUUID(id) != null).ifPresent(fight::struckBy);
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? damage
                : (float) fight.admit(ordinary.admit(source, damage), mob.getHealth(), mob.getMaxHealth(), helpers);
    }

    void stagger(int ticks) {
        fight.stagger(ticks);
    }

    void cutShort() {
        fight.cutShort();
    }

    Mob mob() {
        return mob;
    }

    int phase() {
        return def.phases().indexOf(fight.phase());
    }

    Lair lair() {
        return Territory.lairOf(mob).orElseThrow();
    }

    double floorHeight() {
        return mob.getHomePosition().getY();
    }

    AABB lairBox() {
        Lair lair = lair();
        return new AABB(lair.minX(), floorHeight() - 1, lair.minZ(), lair.maxX(), floorHeight() + Lair.HEIGHT, lair.maxZ());
    }

    private boolean isInLair(Entity entity) {
        return lair().contains(entity.getX(), entity.getY(), entity.getZ(), floorHeight());
    }

    Vec3 onFloor(Vec3 at) {
        return new Vec3(at.x, floorHeight(), at.z);
    }

    List<StandingRoom.Spot> openSpots(ServerLevel level) {
        Set<StandingRoom.Spot> open = new HashSet<>();
        Lair lair = lair();
        for (int x = lair.minX() + 1; x < lair.maxX() - 1; x++) {
            for (int z = lair.minZ() + 1; z < lair.maxZ() - 1; z++) {
                AABB body = new AABB(x + 0.2, floorHeight() + 0.1, z + 0.2, x + 0.8, floorHeight() + 1.9, z + 0.8);
                AABB underfoot = body.move(0, -0.9, 0).setMaxY(floorHeight());
                if (level.noCollision(body) && (!level.noCollision(underfoot) || !level.noCollision(underfoot.move(0, -1, 0)))) {
                    open.add(new StandingRoom.Spot(x, z));
                }
            }
        }
        return Scattered.reachable(open, new StandingRoom.Spot(mob.getBlockX(), mob.getBlockZ()));
    }

    private Optional<Vec3> clearFloor(ServerLevel level) {
        return openSpots(level).stream()
                .map(spot -> new Vec3(spot.x() + 0.5, floorHeight(), spot.z() + 0.5))
                .filter(at -> lair().holds(at.x, at.z, mob.getBbWidth() / 2)
                        && level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(at)))
                .min(Comparator.comparingDouble(mob::distanceToSqr));
    }

    void face(double yaw) {
        turnTo(mob, (float) yaw);
    }

    void faceTowards(Vec3 at) {
        turn(mob, at);
    }

    static void turn(Mob who, Vec3 at) {
        if (at.subtract(who.position()).horizontalDistanceSqr() > 0.01) {
            turnTo(who, (float) Lane.towards(who.getX(), who.getZ(), at.x, at.z, 1, 1).yaw());
        }
    }

    private static void turnTo(Mob who, float yaw) {
        who.setYRot(yaw);
        who.yBodyRot = yaw;
        who.yHeadRot = yaw;
    }

    private void faceTheCrawler() {
        LivingEntity target = mob.getTarget();
        if (target != null) {
            float wanted = (float) Lane.towards(mob.getX(), mob.getZ(), target.getX(), target.getZ(), 1, 1).yaw();
            turnTo(mob, Mth.approachDegrees(mob.getYRot(), wanted, 12));
        }
    }

    @Override
    public boolean crawlerInLair() {
        return !crawlers.isEmpty();
    }

    @Override
    public boolean seesACrawler() {
        return seesACrawler;
    }

    @Override
    public long now() {
        return mob.level().getGameTime();
    }

    @Override
    public int helpers() {
        return helpers;
    }

    @Override
    public boolean hasTarget() {
        return ordinary.hasTarget();
    }

    @Override
    public boolean seesTarget() {
        return ordinary.seesTarget();
    }

    @Override
    public double targetDistance() {
        return ordinary.targetDistance();
    }

    @Override
    public double healthShare() {
        return ordinary.healthShare();
    }

    @Override
    public boolean allyWithin(double radius, boolean onlyWounded) {
        return ordinary.allyWithin(radius, onlyWounded);
    }
}
