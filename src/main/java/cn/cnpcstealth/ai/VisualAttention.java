package cn.cnpcstealth.ai;

import java.util.UUID;
import net.minecraft.util.math.Vec3d;

/** Keep an observed subject through head-turn arbitration, never through walls. */
public final class VisualAttention {
    private UUID focused, candidate;
    private Vec3d position, candidatePosition;
    private double candidateAwareness, candidateDistance;

    public void beginTick() { candidate = null; candidatePosition = null; }
    public void consider(UUID player, Vec3d eyes, boolean inSector, boolean clearSight,
                         double awareness, double distanceSquared) {
        if (!clearSight || !inSector && !player.equals(focused)) return;
        // Prefer the already observed player; otherwise choose the most suspicious,
        // using proximity as a tie breaker. Player-list order must not cause jitter.
        if (candidate == null || player.equals(focused)
            || !candidate.equals(focused) && (awareness > candidateAwareness
                || awareness == candidateAwareness && distanceSquared < candidateDistance)) {
            candidate = player; candidatePosition = eyes;
            candidateAwareness = awareness; candidateDistance = distanceSquared;
        }
    }
    public void endTick() { focused = candidate; position = candidatePosition; }
    public Vec3d position() { return position; }
    public void clear() { focused = null; position = null; candidate = null; candidatePosition = null; }
}
