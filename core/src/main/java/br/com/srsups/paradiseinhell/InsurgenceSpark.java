package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonValue;

/** Run-local cooldown for the power already earned by this character. No targets or visuals are saved. */
public final class InsurgenceSpark {
    public static final float COOLDOWN = 12f;
    public static final class UnsupportedVersion extends IllegalArgumentException {
        public UnsupportedVersion() { super("Versão de Centelha não suportada."); }
    }
    private boolean unlocked;
    private float cooldown;

    public boolean unlocked() { return unlocked; }
    public boolean available() { return unlocked; }
    public boolean ready() { return unlocked && cooldown == 0; }
    public float cooldownRemaining() { return cooldown; }

    /** Repeated preparation/resume must not refresh an already acquired power. */
    public void setUnlocked(boolean value) {
        unlocked = value;
        if (!value) cooldown = 0;
    }

    public void advance(float delta) {
        if (!Float.isFinite(delta) || delta < 0) throw new IllegalArgumentException("Invalid spark time");
        cooldown = Math.max(0, cooldown - delta);
    }

    /** The caller first establishes that a valid protected target can actually be reached. */
    public boolean tryActivate() {
        if (!ready()) return false;
        cooldown = COOLDOWN;
        return true;
    }

    public JsonValue checkpointState() {
        JsonValue value = new JsonValue(JsonValue.ValueType.object);
        SnapshotJson.put(value,"version",1L);
        SnapshotJson.put(value,"unlocked",unlocked);
        SnapshotJson.put(value,"cooldown",cooldown);
        return value;
    }

    public void restoreCheckpointState(JsonValue value) {
        // Detect future schemas before inspecting fields so callers can preserve the original save.
        if (SnapshotJson.longInteger(value,"version",1,Long.MAX_VALUE) != 1) throw new UnsupportedVersion();
        SnapshotJson.object(value,"version","unlocked","cooldown");
        boolean acquired = SnapshotJson.flag(value,"unlocked");
        float remaining = SnapshotJson.number(value,"cooldown",0,COOLDOWN);
        if (!acquired && remaining != 0) throw SnapshotJson.invalid("recarga de Centelha bloqueada");
        unlocked = acquired;
        cooldown = remaining;
    }
}
