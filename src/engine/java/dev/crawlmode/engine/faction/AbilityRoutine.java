package dev.crawlmode.engine.faction;

import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;

public final class AbilityRoutine {
    public static final int BREATHER = 20;
    private static final int THINK_EVERY = 5;
    private static final long NEVER = -1;
    private static final AbilityStep REST = new AbilityStep.Rest();

    private final List<Ability> abilities;
    private final long[] readyAt;
    private final int[] used;
    private long now;
    private long metACrawlerAt = NEVER;
    private long breatherUntil;
    private Ability current;
    private int elapsed;

    public AbilityRoutine(List<Ability> abilities, IntUnaryOperator random) {
        this(abilities, random, ability -> 0);
    }

    public AbilityRoutine(List<Ability> abilities, IntUnaryOperator random, ToIntFunction<Ability> usedBefore) {
        this.abilities = List.copyOf(abilities);
        this.readyAt = this.abilities.stream().mapToLong(a -> random.applyAsInt(a.cooldown())).toArray();
        this.used = this.abilities.stream().mapToInt(usedBefore).toArray();
    }

    public AbilityStep tick(Surroundings surroundings) {
        now++;
        if (metACrawlerAt == NEVER && surroundings.hasTarget()) {
            metACrawlerAt = now;
        }
        if (current == null) {
            if (now < breatherUntil || now % THINK_EVERY != 0) {
                return REST;
            }
            int next = choose(surroundings);
            if (next < 0) {
                return REST;
            }
            current = abilities.get(next);
            readyAt[next] = now + current.windup() + current.active() + current.cooldown();
            used[next]++;
            elapsed = 0;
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

    private int choose(Surroundings surroundings) {
        for (int i = 0; i < abilities.size(); i++) {
            if (now >= readyAt[i] && abilities.get(i).specials().hasUsesLeft(used[i]) && wants(abilities.get(i), surroundings)) {
                return i;
            }
        }
        return -1;
    }

    private boolean wants(Ability ability, Surroundings around) {
        if (around.healthShare() > ability.healthBelow()) {
            return false;
        }
        return switch (ability.kind()) {
            case SHOOT, LOB, CHARGE, SLAM, JET, DETONATE, FADE, SCATTER, GRASP, POUNCE, TOSS, ERUPT, WHIRL, RIPPLE,
                    LEAP, DIVE, VOLLEY, SWARM, PUDDLE, LASSO -> around.hasTarget()
                    && around.targetDistance() >= ability.minRange()
                    && around.targetDistance() <= ability.maxRange()
                    && around.seesTarget();
            case HEAL -> around.allyWithin(ability.radius(), true);
            case RALLY -> around.hasTarget() && around.allyWithin(ability.radius(), false);
            case HATCH -> metACrawlerAt != NEVER && now - metACrawlerAt >= ability.specials().after();
            case BROOD -> around.hasTarget();
        };
    }
}
