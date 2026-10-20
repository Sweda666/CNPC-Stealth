package cn.cnpcstealth.ai;

/** Pure server-tick model; one independent instance per NPC/player pair. */
public final class Awareness {
    public static final double ALERT = 35, DETECTED = 100;
    public double value;
    public int unseenTicks;
    public boolean detected;

    public boolean tick(boolean visible, double speed, boolean moving, boolean sneaking, boolean sprinting) {
        return tick(visible, speed, moving, sneaking, sprinting, ALERT, DETECTED);
    }
    public boolean tick(boolean visible, double speed, boolean moving, boolean sneaking, boolean sprinting,
                        double alertPoints, double detectedPoints) {
        return tick(visible, speed, moving, sneaking, sprinting, alertPoints, detectedPoints,
            0.15, 0.35, 1.0, 40.0);
    }
    public boolean tick(boolean visible, double speed, boolean moving, boolean sneaking, boolean sprinting,
                        double alertPoints, double detectedPoints, double stationaryMultiplier,
                        double sneakingMultiplier, double walkingMultiplier, double sprintingMultiplier) {
        boolean wasAlert = alertPoints <= 0 ? value > 0 : value >= alertPoints;
        if (visible) {
            unseenTicks = 0;
            double multiplier = !moving ? stationaryMultiplier : sneaking ? sneakingMultiplier
                : sprinting ? sprintingMultiplier : walkingMultiplier;
            value = Math.min(Math.max(0, detectedPoints), value + speed * multiplier / 20.0);
            if (value >= detectedPoints) detected = true;
        } else {
            unseenTicks++;
            if (unseenTicks > 20) value = Math.max(0, value - 12.0 / 20.0);
            if (unseenTicks > 200) detected = false;
        }
        return visible && !wasAlert && value >= Math.max(0, alertPoints);
    }
    public void reveal() { reveal(DETECTED); }
    public void reveal(double detectedPoints) { value = Math.max(0, detectedPoints); detected = true; unseenTicks = 0; }

    /** Explicit script writes replace combat memory as well as the numeric value. */
    public void set(double amount, double detectedPoints) {
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Awareness must be finite and nonnegative");
        value = Math.min(Math.max(0, detectedPoints), amount);
        detected = amount > 0 && value >= detectedPoints;
        unseenTicks = 0;
    }

    public static boolean inSector(double dx, double dz, double yaw, double distance, double angle) {
        double squared = dx * dx + dz * dz;
        if (squared > distance * distance) return false;
        if (squared < 1.0e-8 || angle >= 360) return true;
        double radians = Math.toRadians(yaw);
        double dot = (-Math.sin(radians) * dx + Math.cos(radians) * dz) / Math.sqrt(squared);
        return dot + 1.0e-9 >= Math.cos(Math.toRadians(angle / 2));
    }
}
