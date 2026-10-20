package cn.cnpcstealth.client;

/** Per-NPC, per-viewer opacity; time is supplied so HUD timing can be verified without OpenGL. */
public final class IconVisibility {
    public static final double NORMAL_OPACITY = 0.70, CROSSHAIR_OPACITY = 0.20, CROSSHAIR_RADIUS = 40;
    public static final long FADE_NANOS = 200_000_000L, COMBAT_NOTICE_NANOS = 1_500_000_000L;
    private boolean initialized, inCombat, hidingEnabled;
    private long combatStarted, transitionStarted;
    private double from, target;

    public double opacity(boolean nearCrosshair, boolean combat, boolean hideInCombat, long now) {
        boolean continuousHide = inCombat && combat && hidingEnabled && hideInCombat;
        if (combat && !inCombat) combatStarted = now;
        inCombat = combat; hidingEnabled = hideInCombat;
        boolean hidden = hideInCombat && combat && now - combatStarted >= COMBAT_NOTICE_NANOS;
        double next = hidden ? 0 : nearCrosshair ? CROSSHAIR_OPACITY : NORMAL_OPACITY;
        if (!initialized) {
            initialized = true; from = target = next; transitionStarted = now;
        }
        // Start a combat fade at the actual deadline even at low frame rates.
        long changeTime = hidden && target != 0 && continuousHide
            ? Math.max(transitionStarted, combatStarted + COMBAT_NOTICE_NANOS) : now;
        if (target != next) {
            from = value(changeTime); target = next; transitionStarted = changeTime;
        }
        return value(now);
    }
    private double value(long now) {
        double t = Math.max(0, Math.min(1, (now - transitionStarted) / (double) FADE_NANOS));
        return from + (target - from) * t;
    }
    public static boolean nearCrosshair(ScreenMarkerLayout.Position position, double width, double height) {
        double dx = position.x - width / 2, dy = position.y - height / 2;
        return !position.atEdge && dx * dx + dy * dy <= CROSSHAIR_RADIUS * CROSSHAIR_RADIUS;
    }
}
