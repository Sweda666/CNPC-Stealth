package cn.cnpcstealth.config;

public enum DetectedBehavior {
    NONE(0), CALL_COMPANIONS(1);

    public final int id;
    DetectedBehavior(int id) { this.id = id; }
    public static DetectedBehavior fromId(int id) { return id == 1 ? CALL_COMPANIONS : NONE; }
}
