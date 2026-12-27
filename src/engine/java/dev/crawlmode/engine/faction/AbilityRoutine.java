package dev.crawlmode.engine.faction;

import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;

public final class AbilityRoutine {
    public static final int BREATHER = 20;
    private static final int THINK_EVERY = 5;
    private static final long NEVER = -1;
    private static final int NONE = -1;
    private static final int FEWEST_EGGS = 3;
    private static final AbilityStep REST = new AbilityStep.Rest();

    private final List<Ability> abilities;
    private final long[] readyAt;
    private final int[] used;
    private long now;
    private long metACrawlerAt = NEVER;
    private long breatherUntil;
    private long hushedUntil;
    private Ability current;
    private int elapsed;
    private int last = NONE;
    private boolean varied;
    private double pressure;

    public AbilityRoutine(List<Ability> abilities, IntUnaryOperator random) {
        this(abilities, random, ability -> 0);
    }

    public AbilityRoutine(List<Ability> abilities, IntUnaryOperator random, ToIntFunction<Ability> usedBefore) {
        this.abilities = List.copyOf(abilities);
        this.readyAt = this.abilities.stream().mapToLong(a -> random.applyAsInt(a.cooldown())).toArray();
        this.used = this.abilities.stream().mapToInt(usedBefore).toArray();
    }

    public static AbilityRoutine varied(List<Ability> abilities, IntUnaryOperator random) {
        AbilityRoutine routine = new AbilityRoutine(abilities, bound -> random.applyAsInt(bound) / 2);
        routine.varied = true;
        return routine;
    }

    public Optional<Ability> current() {
        return Optional.ofNullable(current);
    }

    public boolean isWindingUp() {
        return current != null && elapsed < current.windup();
    }

    public void interrupt() {
        finish();
    }

    public void hush(int ticks) {
        hushedUntil = now + ticks;
    }

    public boolean press(double damage) {
        if (current == null || current.specials().breaks() == 0) {
            return false;
        }
        pressure += damage;
        if (pressure < current.specials().breaks()) {
            return false;
        }
        hush(current.specials().stun());
        finish();
        return true;
    }

    public AbilityStep tick(Surroundings surroundings) {
        now++;
        if (now <= hushedUntil && (current == null || isWindingUp())) {
            return finish();
        }
        if (metACrawlerAt == NEVER && surroundings.hasTarget()) {
            metACrawlerAt = now;
        }
        if (current == null) {
            if (now < breatherUntil || now % THINK_EVERY != 0) {
                return REST;
            }
            int next = varied ? chooseLongestReady(surroundings) : chooseFirst(surroundings);
            if (next < 0) {
                return REST;
            }
            current = abilities.get(next);
            readyAt[next] = now + current.windup() + current.active() + current.cooldown();
            used[next]++;
            last = next;
            elapsed = 0;
            pressure = 0;
            return new AbilityStep.WindUp(current, true);
        }
        elapsed++;
        if (elapsed < current.windup()) {
            if (losesItsAim(surroundings)) {
                return finish();
            }
            return new AbilityStep.WindUp(current, false);
        }
        if (elapsed == current.windup()) {
            Ability struck = current;
            if (struck.active() == 0) {
                finish();
            }
            return new AbilityStep.Strike(struck);
        }
        if (elapsed < current.windup() + current.active()) {
            return new AbilityStep.Sustain(current);
        }
        return finish();
    }

    private AbilityStep finish() {
        current = null;
        breatherUntil = now + BREATHER;
        return REST;
    }

    private boolean losesItsAim(Surroundings surroundings) {
        return current.kind().isAttack() && current.kind() != AbilityKind.DETONATE && !surroundings.hasTarget();
    }

    private int chooseFirst(Surroundings surroundings) {
        for (int i = 0; i < abilities.size(); i++) {
            if (isReady(i, surroundings)) {
                return i;
            }
        }
        return NONE;
    }

    private int chooseLongestReady(Surroundings surroundings) {
        int best = NONE;
        for (int i = 0; i < abilities.size(); i++) {
            if (isReady(i, surroundings) && (best == NONE || best == last || i != last && readyAt[i] < readyAt[best])) {
                best = i;
            }
        }
        return best;
    }

    private boolean isReady(int i, Surroundings surroundings) {
        return now >= readyAt[i] && abilities.get(i).specials().hasUsesLeft(used[i]) && wants(abilities.get(i), surroundings);
    }

    private boolean wants(Ability ability, Surroundings around) {
        if (around.healthShare() > ability.healthBelow()) {
            return false;
        }
        return switch (ability.kind()) {
            case SHOOT, LOB, CHARGE, SLAM, JET, DETONATE, FADE, SCATTER, GRASP, POUNCE, TOSS, ERUPT, WHIRL, RIPPLE,
                    LEAP, DIVE, VOLLEY, SWARM, PUDDLE, LASSO, TOPPLE, RAMPAGE, RAIL_PENALTY, RAIL_HALT, RAIL_BURROW,
                    RAIL_SINKHOLE, RAIL_TRAP, RAIL_GUARD, BUBBLE, DRAG, GUARD, CLAMP, BOUNCE, CONDUCT, LURE, CRESCENDO,
                    HOTHOUSE_CLAMP, HOTHOUSE_SWALLOW, HOTHOUSE_SHELTER, HOTHOUSE_LATCH, HOTHOUSE_SHEAR, HOTHOUSE_SCENT,
                    FINALE_RIPOSTE, FINALE_WALTZ, FINALE_BLAZE_TRAIL, FINALE_BURNING_GLASS, FINALE_HOT_POTATO, FINALE_STUDIED,
                    BACKLOT_SWING, BACKLOT_SQUIBS, BACKLOT_POSE, BACKLOT_SCALES, BACKLOT_LIMELIGHT, BACKLOT_FLASH, BACKLOT_CONTINUITY,
                    COLD_BOOMERANG, COLD_CARVE, COLD_FRAGILE, COLD_SNOWBALL -> isInSight(ability, around);
            case RAIL_REGROUP, RAIL_WIRE, COLD_DELIVERY, COLD_MUSH -> isInSight(ability, around) && around.allyWithin(ability.radius(), false);
            case COLD_PRESERVE -> around.hasTarget() && around.allyWithin(ability.radius(), true);
            case HEAL, FINALE_TOWEL, BACKLOT_ENCORE, BACKLOT_FITTING -> around.allyWithin(ability.radius(), true);
            case HOTHOUSE_NECTAR -> around.healthShare() < 1 || around.allyWithin(ability.maxRange(), true);
            case RALLY, HOTHOUSE_THREAD, FINALE_SECOND_MASK -> around.hasTarget() && around.allyWithin(ability.radius(), false);
            case HATCH -> metACrawlerAt != NEVER && now - metACrawlerAt >= ability.specials().after();
            case BROOD, OVERLOAD, IMPALE, DECOYS, ROCKFALL, LAST_LIGHT, RAIL_EXPRESS, RAIL_BREACH, RAIL_TURNTABLE,
                    SWEEP, CAROM, BREAKER,
                    HOTHOUSE_RUNNERS, HOTHOUSE_INHALE, HOTHOUSE_BELL_JAR,
                    FINALE_CHAIRS, FINALE_POWDER_TRAIL, FINALE_GREATEST_HITS,
                    BACKLOT_FACADE, BACKLOT_STAND_IN, BACKLOT_SHOT_LIST,
                    COLD_CHOPPING_BOARD, COLD_MISDELIVERY, COLD_AVALANCHE -> around.hasTarget();
            case SPOTLESS, PRIVATE_VIEW -> around.hasTarget();
            case PRESS, POLARITY -> around.hasTarget();
            case REAPING, HIGH_WATER -> around.hasTarget();
            case BAGGAGE_CLAIM, FOUR_BEATS -> around.hasTarget();
            case TURNOVER, DEAD_END -> around.hasTarget();
            case CROSSHAIR, EIGHT_ARMS -> around.hasTarget();
            case STATUE_GARDEN, TILT -> around.hasTarget();
            case BACKLOT_RECAST, BACKLOT_ARC_WEB -> around.hasTarget();
            case FINALE_PANNED, FINALE_COUNTERWEIGHTS -> around.hasTarget();
            case CLUTCH -> around.hasTarget() && around.helpers() < FEWEST_EGGS;
            case HOWL -> around.hasTarget() && around.helpers() == 0;
        };
    }

    private static boolean isInSight(Ability ability, Surroundings around) {
        return around.hasTarget() && around.targetDistance() >= ability.minRange() && around.targetDistance() <= ability.maxRange()
                && around.seesTarget();
    }
}
