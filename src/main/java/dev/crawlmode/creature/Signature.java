package dev.crawlmode.creature;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

abstract class Signature {
    protected final BossDriver boss;
    protected final Mob mob;
    protected final Ability ability;
    private final List<GroundMark> marks = new ArrayList<>();

    Signature(BossDriver boss, Ability ability) {
        this.boss = boss;
        this.mob = boss.mob();
        this.ability = ability;
    }

    static Signature of(BossDriver boss, Ability ability) {
        return switch (ability.kind()) {
            case TOPPLE -> new Topple(boss, ability);
            case OVERLOAD -> new Overload(boss, ability);
            case RAMPAGE -> new Rampage(boss, ability);
            case CLUTCH -> new CallOut(boss, ability, ability.radius());
            case HOWL -> new CallOut(boss, ability, Double.MAX_VALUE);
            case IMPALE -> new Impale(boss, ability);
            case DECOYS -> new ShellGame(boss, ability);
            case ROCKFALL -> new Rockfall(boss, ability);
            case LAST_LIGHT -> new LastLight(boss, ability);
            case HOTHOUSE_RUNNERS -> new RunnerRoots(boss, ability);
            case HOTHOUSE_INHALE -> new DeepBreath(boss, ability);
            case HOTHOUSE_BELL_JAR -> new BellJar(boss, ability);
            case SWEEP -> new ChainSweep(boss, ability);
            case CAROM -> new Carousel(boss, ability);
            case BREAKER -> new WaveBreaker(boss, ability);
            case COLD_CHOPPING_BOARD -> new Chopping(boss, ability);
            case COLD_MISDELIVERY -> new WrongAddress(boss, ability);
            case COLD_AVALANCHE -> new Avalanche(boss, ability);
            case RAIL_EXPRESS -> new ExpressService(boss, ability);
            case RAIL_BREACH -> new Emergence(boss, ability);
            case RAIL_TURNTABLE -> new Turning(boss, ability);
            case FINALE_CHAIRS -> new ChairsGame(boss, ability);
            case FINALE_POWDER_TRAIL -> new PropsFuse(boss, ability);
            case FINALE_GREATEST_HITS -> new GreatestHits(boss, ability);
            case BACKLOT_FACADE -> new HouseFront(boss, ability);
            case BACKLOT_STAND_IN -> new BodyDouble(boss, ability);
            case BACKLOT_SHOT_LIST -> new ShotCall(boss, ability);
            case SPOTLESS -> new MopUp(boss, ability);
            case PRIVATE_VIEW -> new FrameBeams(boss, ability);
            case PRESS -> new StampingPress(boss, ability);
            case POLARITY -> new Poles(boss, ability);
            case REAPING -> new Harvest(boss, ability);
            case HIGH_WATER -> new Flood(boss, ability);
            case BAGGAGE_CLAIM -> new ClaimsCounter(boss, ability);
            case FOUR_BEATS -> new BeatDrop(boss, ability);
            case TURNOVER -> new HeapTurning(boss, ability);
            case DEAD_END -> new HedgeMaze(boss, ability);
            case CROSSHAIR -> new ClawDrop(boss, ability);
            case EIGHT_ARMS -> new ArmSlam(boss, ability);
            case STATUE_GARDEN -> new StatuesOnShow(boss, ability);
            case TILT -> new Clearance(boss, ability);
            case BACKLOT_RECAST -> new Recasting(boss, ability);
            case BACKLOT_ARC_WEB -> new ArcLights(boss, ability);
            case FINALE_PANNED -> new QuillStorm(boss, ability);
            case FINALE_COUNTERWEIGHTS -> new SandbagSwing(boss, ability);
            default -> throw new IllegalArgumentException(ability.kind() + " is no signature attack");
        };
    }

    void windUp(ServerLevel level, int tick) {}

    protected final void tell(ServerLevel level, Component notice) {
        foes(level).stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast)
                .forEach(crawler -> crawler.sendOverlayMessage(notice));
    }

    abstract void strike(ServerLevel level);

    void sustain(ServerLevel level, int tick) {}

    void end(ServerLevel level) {
        marks.forEach(GroundMark::discard);
        marks.clear();
    }

    boolean turnsWithItsTarget() {
        return false;
    }

    protected final GroundMark mark(GroundMark mark) {
        marks.add(mark);
        return mark;
    }

    protected final Vec3 on(StandingRoom.Spot spot) {
        return new Vec3(spot.x() + 0.5, boss.floorHeight(), spot.z() + 0.5);
    }

    protected final Vec3 aim() {
        LivingEntity target = mob.getTarget();
        return target == null ? mob.position().add(mob.getLookAngle()) : target.position();
    }

    protected final Collection<LivingEntity> foes(ServerLevel level) {
        return AbilityStrikes.foesIn(level, mob, boss.lairBox());
    }

    protected final void burst(ServerLevel level, Vec3 at, int count, double spread) {
        AbilityStrikes.particles(level, ability, at, count, spread, 0.06);
    }

    protected final boolean hurt(ServerLevel level, LivingEntity victim) {
        return AbilityStrikes.hurt(level, mob, victim, level.damageSources().mobAttack(mob), ability, ability.damage());
    }

    protected static boolean isWithin(LivingEntity victim, Vec3 centre, double radius) {
        return victim.position().subtract(centre).horizontalDistance() <= radius + victim.getBbWidth() / 3;
    }
}
