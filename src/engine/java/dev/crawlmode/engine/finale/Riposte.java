package dev.crawlmode.engine.finale;

public final class Riposte {
    public enum Stance { GUARD, LUNGE, OPEN }

    public static final int LUNGE = 10;
    public static final int OPEN = 34;
    private static final double OFF_BALANCE = 1.5;

    private final int guards;
    private int elapsed;

    public Riposte(int active) {
        this.guards = Math.max(1, active - LUNGE - OPEN);
    }

    public void tick() {
        elapsed++;
    }

    public Stance stance() {
        return elapsed < guards ? Stance.GUARD : elapsed < guards + LUNGE ? Stance.LUNGE : Stance.OPEN;
    }

    public boolean parry() {
        if (stance() != Stance.GUARD) {
            return false;
        }
        elapsed = guards;
        return true;
    }

    public boolean startsToLunge() {
        return elapsed == guards;
    }

    public boolean thrusts() {
        return elapsed == guards + LUNGE;
    }

    public double admits() {
        return stance() == Stance.OPEN ? OFF_BALANCE : 1;
    }
}
