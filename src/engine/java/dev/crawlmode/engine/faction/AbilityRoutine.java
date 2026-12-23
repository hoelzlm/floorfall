package dev.crawlmode.engine.faction;

import java.util.List;
import java.util.function.IntUnaryOperator;

public final class AbilityRoutine {
    public static final int BREATHER = 20;
    private static final int THINK_EVERY = 5;
    private static final AbilityStep REST = new AbilityStep.Rest();

    private final List<Ability> abilities;
    private final long[] readyAt;
    private long now;
    private long breatherUntil;
    private Ability current;
    private int elapsed;

    public AbilityRoutine(List<Ability> abilities, IntUnaryOperator random) {
        this.abilities = List.copyOf(abilities);
        this.readyAt = this.abilities.stream().mapToLong(a -> random.applyAsInt(a.cooldown())).toArray();
    }

    public AbilityStep tick(Surroundings surroundings) {
        now++;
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
            if (now >= readyAt[i] && wants(abilities.get(i), surroundings)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean wants(Ability ability, Surroundings around) {
        if (around.healthShare() > ability.healthBelow()) {
            return false;
        }
        return switch (ability.kind()) {
            case SHOOT, LOB, CHARGE, SLAM, JET, DETONATE, FADE, SCATTER, GRASP, POUNCE, TOSS, ERUPT, WHIRL, RIPPLE -> around.hasTarget()
                    && around.targetDistance() >= ability.minRange()
                    && around.targetDistance() <= ability.maxRange()
                    && around.seesTarget();
            case HEAL -> around.allyWithin(ability.radius(), true);
            case RALLY -> around.hasTarget() && around.allyWithin(ability.radius(), false);
        };
    }
}
