package cn.cnpcstealth.config;

public enum SearchBehavior {
    LOOK_AROUND(0), WANDER_AND_LOOK(1), NONE(2), RANDOM(3);

    public final int id;
    SearchBehavior(int id) { this.id = id; }
    public static SearchBehavior fromId(int id) {
        for (SearchBehavior value : values()) if (value.id == id) return value;
        return LOOK_AROUND;
    }
    public SearchBehavior resolve(net.minecraft.util.RandomSource random){return this==RANDOM ? (random.nextBoolean()?LOOK_AROUND:WANDER_AND_LOOK):this;}
    public SearchBehavior resolve(java.util.Random random) {
        return this == RANDOM ? (random.nextBoolean() ? LOOK_AROUND : WANDER_AND_LOOK) : this;
    }
}
