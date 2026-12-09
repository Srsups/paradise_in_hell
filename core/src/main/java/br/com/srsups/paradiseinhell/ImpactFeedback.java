package br.com.srsups.paradiseinhell;

/** Bounded combat emphasis. Its offsets are for drawing only, never camera/input/collision. */
public final class ImpactFeedback {
    public static final float COOLDOWN = .24f;
    public static final float MAX_STOP = .05f;
    public static final float MAX_SHAKE = 1.8f;
    private float remaining, cooldown, shakeRemaining, amplitude, age, consumedStop;
    private int priority;

    public float remaining() { return remaining; }

    /** Only direct, effective weapon damage reaches this path; ticks/allies never request a stop. */
    public void weaponHit(WeaponType weapon, float actual, boolean elite, boolean defeated) {
        if (!Float.isFinite(actual) || actual <= 0) return;
        boolean heavy = weapon == WeaponType.BOW || weapon.isMelee();
        float stop = elite && defeated ? MAX_STOP : heavy ? weapon == WeaponType.BOW ? .035f : .04f : 0;
        float strength = elite && defeated ? 1.5f : heavy ? .85f : .3f;
        impulse(stop, strength,elite && defeated?2:heavy?1:0);
    }

    public void receive(float actual, boolean blocked, boolean retaliated) {
        if (Float.isFinite(actual) && actual > 0) impulse(.045f, MAX_SHAKE,3);
        else if (blocked) impulse(retaliated ? .03f : 0, retaliated ? 1.1f : .65f,retaliated?2:1);
    }

    private void impulse(float stop, float strength,int nextPriority) {
        // One simultaneous shotgun/cleave/horde hit cannot stack stops or perpetually restart shake.
        if (cooldown > 0) {
            if(nextPriority<=priority)return;
            // Taking damage must remain visible even when a rapid weak hit just occupied the slot.
            // Promotion shares the original stop budget; it never adds another full pause.
            remaining=Math.max(remaining,Math.min(stop,Math.max(0,MAX_STOP-consumedStop)));
            amplitude=Math.max(amplitude,strength);
            shakeRemaining=Math.max(shakeRemaining,.1f);
            priority=nextPriority;
            return;
        }
        remaining = Math.min(MAX_STOP, stop);
        consumedStop=0;priority=nextPriority;
        cooldown = COOLDOWN;
        shakeRemaining = .15f;
        amplitude = Math.min(MAX_SHAKE, strength);
        age = 0;
    }

    /** Consume only the stop's portion; a long frame keeps its remaining simulation time. */
    public float advance(float delta, HudSettings settings) {
        if (!Float.isFinite(delta) || delta < 0) throw new IllegalArgumentException("Invalid impact time");
        java.util.Objects.requireNonNull(settings);
        cooldown = Math.max(0, cooldown - delta);
        shakeRemaining = Math.max(0, shakeRemaining - delta);
        age += delta;
        if (!settings.hitStop()) { remaining = 0; return delta; }
        float consumed = Math.min(delta, remaining);
        consumedStop+=consumed;
        remaining = Math.max(0, remaining - consumed);
        return delta - consumed;
    }

    public float offsetX(HudSettings settings) { return offset(settings, 91, .7f); }
    public float offsetY(HudSettings settings) { return offset(settings, 117, 1.9f); }
    private float offset(HudSettings settings, float frequency, float phase) {
        if(shakeRemaining==0 || settings.shake()==HudSettings.Shake.OFF)return 0;
        return settings.shake().amount() * amplitude * (shakeRemaining / .15f)
            * (float)Math.sin(age * frequency + phase);
    }

    public void clear() { remaining = cooldown = shakeRemaining = amplitude = age = consumedStop = 0;priority=0; }
}
