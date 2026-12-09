package br.com.srsups.paradiseinhell;

/** Optional elite protection with a normal vulnerability window, independent of attacks and damage bonuses. */
public final class DivineWard {
    public static final float INITIAL_OPEN_SECONDS = 2f;
    public static final float PROTECTED_SECONDS = 2.5f;
    public static final float OPEN_SECONDS = 5f;
    public static final float EXPOSED_SECONDS = 4f;
    public static final float PROTECTED_DAMAGE_MULTIPLIER = .35f;
    private enum Phase { INITIAL, PROTECTED, OPEN, EXPOSED }
    private boolean enabled;
    private Phase phase = Phase.INITIAL;
    private float remaining = INITIAL_OPEN_SECONDS;

    /** Idempotence prevents repeated room preparation from restarting the protection cycle. */
    public void enable(boolean value) {
        if (enabled == value) return;
        enabled = value;
        phase = Phase.INITIAL;
        remaining = INITIAL_OPEN_SECONDS;
    }
    public boolean enabled() { return enabled; }
    public boolean protectedNow() { return enabled && phase == Phase.PROTECTED; }
    public float protectedRemaining() { return protectedNow() ? remaining : 0; }
    public float exposedRemaining() { return enabled && phase == Phase.EXPOSED ? remaining : 0; }
    public float phaseRemaining() { return enabled ? remaining : 0; }
    public float damageMultiplier() { return protectedNow() ? PROTECTED_DAMAGE_MULTIPLIER : 1; }

    public void advance(float delta) {
        if (!Float.isFinite(delta) || delta < 0) throw new IllegalArgumentException("Invalid ward time");
        if (!enabled) return;
        double elapsed = delta;
        while (true) {
            // Periodic time can be skipped even from an intermediate point in either normal phase.
            // INITIAL and EXPOSED are one-off windows and must be consumed before skipping cycles.
            if ((phase == Phase.PROTECTED || phase == Phase.OPEN) && elapsed >= PROTECTED_SECONDS + OPEN_SECONDS)
                elapsed %= PROTECTED_SECONDS + OPEN_SECONDS;
            if (elapsed < remaining) {
                remaining -= (float) elapsed;
                return;
            }
            elapsed -= remaining;
            if (phase == Phase.INITIAL || phase == Phase.OPEN) {
                phase = Phase.PROTECTED;
                remaining = PROTECTED_SECONDS;
            } else {
                phase = Phase.OPEN;
                remaining = OPEN_SECONDS;
            }
        }
    }

    public boolean breakOpen() {
        if (!protectedNow()) return false;
        phase = Phase.EXPOSED;
        remaining = EXPOSED_SECONDS;
        return true;
    }
}
