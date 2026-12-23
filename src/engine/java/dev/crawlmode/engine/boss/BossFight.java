package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityRoutine;
import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;

public final class BossFight {
    public static final int ENTRANCE_TICKS = 60;
    public static final int CHANGE_TICKS = 40;
    public static final int PATIENCE_TICKS = 100;
    public static final double GUARDED_SHARE = 0.2;
    public static final double STAGGERED_SHARE = 1.5;

    private enum Mood { WAITING, ENTERING, FIGHTING, CHANGING, STAGGERED }

    private final List<BossPhase> phases;
    private final IntUnaryOperator random;
    private Mood mood = Mood.WAITING;
    private AbilityRoutine routine;
    private int phase;
    private int left;
    private int lonely;
    private double pressure;
    private boolean staggerShown;

    public BossFight(BossDef def, IntUnaryOperator random) {
        this.phases = def.phases();
        this.random = random;
        this.routine = AbilityRoutine.varied(phases.getFirst().attacks(), random);
    }

    public BossStep tick(BossScene scene) {
        lonely = scene.crawlerInLair() ? 0 : lonely + 1;
        if (lonely >= PATIENCE_TICKS && (mood != Mood.WAITING || scene.healthShare() < 1)) {
            return reset();
        }
        return switch (mood) {
            case WAITING -> lonely == 0 ? enter() : new BossStep.Wait();
            case ENTERING -> --left > 0 ? new BossStep.Enter(false) : fight(scene);
            case CHANGING -> --left > 0 ? new BossStep.Change(phase, false) : fight(scene);
            case STAGGERED -> stagger(scene);
            case FIGHTING -> isDueToChange(scene) ? change() : fight(scene);
        };
    }

    private BossStep enter() {
        mood = Mood.ENTERING;
        left = ENTRANCE_TICKS;
        return new BossStep.Enter(true);
    }

    private BossStep fight(BossScene scene) {
        mood = Mood.FIGHTING;
        Optional<Ability> before = routine.current();
        BossStep step = new BossStep.Act(routine.tick(scene));
        if (before.isEmpty()) {
            pressure = 0;
        }
        return step;
    }

    private BossStep stagger(BossScene scene) {
        if (isDueToChange(scene)) {
            return change();
        }
        if (left-- <= 0) {
            return fight(scene);
        }
        boolean first = !staggerShown;
        staggerShown = true;
        return new BossStep.Stagger(first);
    }

    private boolean isDueToChange(BossScene scene) {
        return phase + 1 < phases.size() && scene.healthShare() <= phases.get(phase + 1).from() + 1.0e-4;
    }

    private BossStep change() {
        phase++;
        routine = AbilityRoutine.varied(phases.get(phase).attacks(), random);
        mood = Mood.CHANGING;
        left = CHANGE_TICKS;
        return new BossStep.Change(phase, true);
    }

    private BossStep reset() {
        phase = 0;
        lonely = 0;
        mood = Mood.WAITING;
        routine = AbilityRoutine.varied(phases.getFirst().attacks(), random);
        return new BossStep.Reset();
    }

    public void stagger(int ticks) {
        if (mood == Mood.FIGHTING) {
            routine.interrupt();
            pressure = 0;
            mood = Mood.STAGGERED;
            left = ticks;
            staggerShown = false;
        }
    }

    public void cutShort() {
        routine.interrupt();
    }

    public double admit(double damage, double health, double maxHealth, int helpers) {
        if (!isOpenToHarm()) {
            return 0;
        }
        double share = mood == Mood.STAGGERED ? STAGGERED_SHARE : isGuarded(helpers) ? GUARDED_SHARE : 1;
        double floor = phase + 1 < phases.size() ? phases.get(phase + 1).from() * maxHealth : Double.NEGATIVE_INFINITY;
        double admitted = Math.min(damage * share, Math.max(0, health - floor));
        press(admitted);
        return admitted;
    }

    private void press(double admitted) {
        pressure += admitted;
        routine.current().map(Ability::specials).filter(specials -> specials.breaks() > 0 && pressure >= specials.breaks())
                .ifPresent(specials -> stagger(specials.stun()));
    }

    public boolean isOpenToHarm() {
        return mood == Mood.FIGHTING || mood == Mood.STAGGERED;
    }

    public boolean isGuarded(int helpers) {
        return helpers > 0 && mood != Mood.STAGGERED && phases.get(phase).guarded();
    }

    public boolean isAwake() {
        return mood != Mood.WAITING;
    }

    public BossPhase phase() {
        return phases.get(phase);
    }
}
