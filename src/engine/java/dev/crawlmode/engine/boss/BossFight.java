package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.AbilityRoutine;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntUnaryOperator;

public final class BossFight {
    public static final int ENTRANCE_TICKS = 60;
    public static final int CHANGE_TICKS = 40;
    public static final int PATIENCE_TICKS = 100;
    public static final int BLIND_TICKS = 60;
    public static final int SMASHES_EVERY = 10;
    public static final int GIVES_UP_TICKS = 200;
    public static final double GUARDED_SHARE = 0.2;
    public static final double STAGGERED_SHARE = 1.5;

    public static final double PER_FURTHER_STRIKER = 0.3;
    public static final int STRIKES_COUNT_TICKS = 300;

    private enum Mood { WAITING, ENTERING, FIGHTING, CHANGING, STAGGERED }

    private static final long NEVER = -1;

    private final List<BossPhase> phases;
    private final IntUnaryOperator random;
    private Mood mood = Mood.WAITING;
    private AbilityRoutine routine;
    private int phase;
    private int left;
    private int lonely;
    private int blind;
    private boolean smashes;
    private long lastTick = NEVER;
    private double pressure;
    private boolean staggerShown;
    private final Map<UUID, Long> strikers = new HashMap<>();

    public BossFight(BossDef def, IntUnaryOperator random) {
        this.phases = def.phases();
        this.random = random;
        this.routine = AbilityRoutine.varied(phases.getFirst().attacks(), random);
    }

    public BossStep tick(BossScene scene) {
        boolean wasAway = lastTick == NEVER ? scene.healthShare() < 1 : scene.now() - lastTick > PATIENCE_TICKS;
        lastTick = scene.now();
        lonely = wasAway ? PATIENCE_TICKS : count(lonely, !scene.crawlerInLair(), PATIENCE_TICKS);
        boolean seesNobody = mood == Mood.FIGHTING && scene.crawlerInLair() && !scene.seesACrawler();
        blind = count(blind, seesNobody, GIVES_UP_TICKS);
        smashes = seesNobody && blind >= BLIND_TICKS && (blind - BLIND_TICKS) % SMASHES_EVERY == 0;
        if (lonely >= PATIENCE_TICKS && (isAwake() || scene.healthShare() < 1) || blind >= GIVES_UP_TICKS) {
            return reset();
        }
        return switch (mood) {
            case WAITING -> scene.seesACrawler() ? enter() : new BossStep.Wait();
            case ENTERING -> --left > 0 ? new BossStep.Enter(false) : fight(scene);
            case CHANGING -> --left > 0 ? new BossStep.Change(phase, false) : fight(scene);
            case STAGGERED -> stagger(scene);
            case FIGHTING -> isDueToChange(scene) ? change() : fight(scene);
        };
    }

    private static int count(int ticks, boolean goesOn, int most) {
        return Math.clamp(ticks + (goesOn ? 1 : -1), 0, most);
    }

    private BossStep enter() {
        lonely = 0;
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
        strikers.clear();
        phase = 0;
        lonely = 0;
        blind = 0;
        smashes = false;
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

    public void struckBy(UUID crawler) {
        if (isOpenToHarm()) {
            strikers.put(crawler, lastTick);
        }
    }

    public Set<UUID> strikers() {
        strikers.values().removeIf(struck -> lastTick - struck > STRIKES_COUNT_TICKS);
        return Set.copyOf(strikers.keySet());
    }

    private double crowd() {
        return 1 + PER_FURTHER_STRIKER * Math.max(0, strikers().size() - 1);
    }

    public double admit(double damage, double health, double maxHealth, int helpers) {
        if (!isOpenToHarm()) {
            return 0;
        }
        double share = mood == Mood.STAGGERED ? STAGGERED_SHARE : isGuarded(helpers) ? GUARDED_SHARE : 1;
        double floor = phase + 1 < phases.size() ? phases.get(phase + 1).from() * maxHealth : Double.NEGATIVE_INFINITY;
        double admitted = Math.min(damage * share / crowd(), Math.max(0, health - floor));
        press(admitted);
        return admitted;
    }

    private void press(double admitted) {
        if (routine.isWindingUp() && !routine.current().orElseThrow().kind().breaksInItsWindup()) {
            return;
        }
        pressure += admitted;
        routine.current().map(Ability::specials).filter(specials -> specials.breaks() > 0 && pressure >= specials.breaks())
                .ifPresent(specials -> stagger(specials.stun()));
    }

    public boolean isOpenToHarm() {
        return mood == Mood.FIGHTING || mood == Mood.STAGGERED;
    }

    public boolean isHurtBy(boolean strikerInLair) {
        return strikerInLair && isOpenToHarm();
    }

    public boolean smashes() {
        return smashes;
    }

    public boolean isGuarded(int helpers) {
        return helpers > 0 && mood != Mood.STAGGERED && phases.get(phase).guarded();
    }

    public boolean isOnStage(long now) {
        return isAwake() && now - lastTick <= PATIENCE_TICKS;
    }

    private boolean isAwake() {
        return mood != Mood.WAITING;
    }

    public int phaseNumber() {
        return phase;
    }

    public BossPhase phase() {
        return phases.get(phase);
    }
}
