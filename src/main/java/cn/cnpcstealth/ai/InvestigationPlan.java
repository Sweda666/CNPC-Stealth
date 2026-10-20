package cn.cnpcstealth.ai;

import net.minecraft.util.math.Vec3d;
import java.util.UUID;
import cn.cnpcstealth.config.SearchBehavior;

/** Search time starts at arrival, independently of the approach timeout. */
public final class InvestigationPlan {
    public static final int APPROACH_TICKS = 400, SEARCH_TICKS = 160;
    public static final double ARRIVAL_DISTANCE_SQ = 2.25, SEARCH_RADIUS = 4;
    public enum Phase { APPROACH, SEARCH, FINISHED }

    public final Vec3d position;
    public final UUID subject;
    public final SearchBehavior behavior;
    public final boolean mayCallCompanions;
    public final boolean vigilance;
    private final int searchTicks;
    boolean companionsCalled;
    private Phase phase = Phase.APPROACH;
    private int ticks;

    public InvestigationPlan(UUID subject, Vec3d position) {
        this(subject, position, SearchBehavior.LOOK_AROUND, true);
    }
    public InvestigationPlan(UUID subject, Vec3d position, SearchBehavior behavior, boolean mayCallCompanions) {
        this(subject, position, behavior, mayCallCompanions, false, SEARCH_TICKS);
    }
    public InvestigationPlan(UUID subject, Vec3d position, SearchBehavior behavior, boolean mayCallCompanions,
                             boolean vigilance, int searchTicks) {
        this.subject = subject; this.position = position; this.behavior = behavior;
        this.mayCallCompanions = mayCallCompanions;
        this.vigilance = vigilance; this.searchTicks = searchTicks;
    }
    public Phase phase() { return phase; }
    public void tick(double distanceSquared) {
        if (phase == Phase.APPROACH) {
            if (distanceSquared <= ARRIVAL_DISTANCE_SQ) {
                phase = behavior == SearchBehavior.NONE ? Phase.FINISHED : Phase.SEARCH; ticks = 0;
            }
            else if (++ticks >= APPROACH_TICKS) phase = Phase.FINISHED;
        } else if (phase == Phase.SEARCH && ++ticks >= searchTicks) phase = Phase.FINISHED;
    }
    public boolean contains(double x, double y, double z) {
        double dx = x - position.x, dz = z - position.z;
        return dx * dx + dz * dz <= SEARCH_RADIUS * SEARCH_RADIUS && Math.abs(y - position.y) <= 2;
    }
}
