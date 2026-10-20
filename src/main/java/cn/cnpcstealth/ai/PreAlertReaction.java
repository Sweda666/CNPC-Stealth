package cn.cnpcstealth.ai;

import cn.cnpcstealth.config.PreAlertBehavior;
import java.util.UUID;
import net.minecraft.util.math.Vec3d;

/** One reaction per calm-to-alert episode, independent of navigation and player-list order. */
public final class PreAlertReaction {
    private UUID subject, candidate;
    private Vec3d candidateEyes, observedEyes;
    private double candidateAwareness, candidateDistance;
    private PreAlertBehavior behavior = PreAlertBehavior.NONE;
    private boolean finished;
    private float yaw, pitch, desiredYaw, desiredPitch;

    public void beginTick() { candidate = null; candidateEyes = null; observedEyes = null; }

    public void consider(UUID player, Vec3d eyes, boolean inSector, boolean clearSight,
                         double awareness, double distanceSquared) {
        // A tracked subject may briefly outrun the turning head, but never follow it through cover.
        if (player.equals(subject) && clearSight) observedEyes = eyes;
        if (!inSector || !clearSight || awareness <= 0) return;
        if (candidate == null || awareness > candidateAwareness
            || awareness == candidateAwareness && distanceSquared < candidateDistance) {
            candidate = player; candidateEyes = eyes;
            candidateAwareness = awareness; candidateDistance = distanceSquared;
        }
    }

    public void endTick(PreAlertBehavior mode, double maximum, boolean alert,
                        Vec3d origin, float originalYaw, float originalPitch) {
        endTick(mode, maximum, alert, Awareness.ALERT, origin, originalYaw, originalPitch);
    }
    public void endTick(PreAlertBehavior mode, double maximum, boolean alert, double alertPoints,
                        Vec3d origin, float originalYaw, float originalPitch) {
        if (maximum <= 0 && !alert) { clear(); return; }
        if (alert || maximum >= alertPoints) {
            subject = null; behavior = PreAlertBehavior.NONE; finished = true;
            return;
        }
        // Falling back below 35 during/after an investigation does not start another reaction.
        if (finished || mode == PreAlertBehavior.NONE) return;
        if (subject == null && candidate != null) {
            subject = candidate; behavior = mode;
            yaw = desiredYaw = originalYaw; pitch = desiredPitch = originalPitch;
            if (behavior != PreAlertBehavior.HOLD_DIRECTION) aim(origin, candidateEyes);
        } else if (behavior == PreAlertBehavior.TRACK_PLAYER && observedEyes != null) {
            aim(origin, observedEyes);
        }
    }

    private void aim(Vec3d origin, Vec3d point) {
        double dx = point.x - origin.x, dy = point.y - origin.y, dz = point.z - origin.z;
        if (dx * dx + dz * dz > 1.0e-8)
            desiredYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        desiredPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    public boolean controlsLook() { return subject != null && behavior != PreAlertBehavior.NONE; }
    public UUID subject() { return subject; }
    public float yaw() { return yaw; }
    public float pitch() { return pitch; }

    /** Advance exactly once per server world tick, after vanilla head/body helpers run. */
    public void advanceTurn() {
        if (!controlsLook()) return;
        yaw += Math.max(-20, Math.min(20, wrap(desiredYaw - yaw)));
        pitch += Math.max(-20, Math.min(20, desiredPitch - pitch));
    }
    private static float wrap(float angle) {
        angle %= 360;
        if (angle >= 180) angle -= 360;
        if (angle < -180) angle += 360;
        return angle;
    }
    public void clear() {
        subject = null; candidate = null; candidateEyes = null; observedEyes = null;
        behavior = PreAlertBehavior.NONE; finished = false;
    }
}
