package cn.cnpcstealth.ai;

import java.util.ArrayList;
import java.util.List;

/** Cumulative boundaries: rising enters stages, falling exits stages. */
public final class AwarenessStages {
    public static final int UNAWARE = -1;

    private AwarenessStages() { }

    public static int stage(double value, boolean active, double alertPoints, double detectedPoints) {
        return value <= 0 && !active ? UNAWARE : value >= detectedPoints ? 2 : value >= alertPoints ? 1 : 0;
    }

    public static Change[] changes(int from, int to) {
        if (from < UNAWARE || from > 2 || to < UNAWARE || to > 2)
            throw new IllegalArgumentException("Stages must be -1, 0, 1 or 2");
        List<Change> changes = new ArrayList<>();
        if (to > from) {
            for (int stage = from + 1; stage <= to; stage++) changes.add(new Change(stage, true));
        } else {
            for (int stage = from; stage > to; stage--) changes.add(new Change(stage, false));
        }
        return changes.toArray(new Change[0]);
    }

    public static final class Change {
        public final int stage;
        public final boolean entering;
        private Change(int stage, boolean entering) { this.stage = stage; this.entering = entering; }
        public String hook() { return "stealthStage" + stage + (entering ? "Enter" : "Exit"); }
    }
}
