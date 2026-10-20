package cn.cnpcstealth.config;

public enum PreAlertBehavior {
    NONE(0), TURN_ONCE(1), TRACK_PLAYER(2), HOLD_DIRECTION(3);

    public final int id;
    PreAlertBehavior(int id) { this.id = id; }
    public static PreAlertBehavior fromId(int id) {
        for (PreAlertBehavior behavior : values()) if (behavior.id == id) return behavior;
        return NONE;
    }
}
