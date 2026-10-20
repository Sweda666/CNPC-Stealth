package cn.cnpcstealth.ai;

import java.util.Arrays;

/** Dialogue follows awareness thresholds, independently of investigation and combat memory. */
public final class StageTransition {
    public static final int UNAWARE = -1;
    public static final int ZERO_ENTER = 0, ZERO_EXIT = 1, ONE_ENTER = 2, ONE_EXIT = 3, TWO_ENTER = 4, TWO_EXIT = 5;
    private int stage = UNAWARE;
    private boolean zeroEntered;

    public int[] tick(double awareness, boolean accumulating, double alertPoints, double detectedPoints) {
        return tick(awareness, accumulating, alertPoints, detectedPoints, false);
    }
    public int[] tick(double awareness, boolean accumulating, double alertPoints, double detectedPoints, boolean vigilant) {
        int next = AwarenessStages.stage(awareness, accumulating, alertPoints, detectedPoints);
        if (vigilant) next = Math.max(1, next);
        int[] slots = lineSlots(stage, next);
        // Seeing a body is stage one evidence, not a player's stage zero sighting.
        if (vigilant) slots = Arrays.stream(slots).filter(slot -> slot != ZERO_ENTER).toArray();
        for (int slot : slots) if (slot == ZERO_ENTER) zeroEntered = true;
        if (!zeroEntered) slots = Arrays.stream(slots).filter(slot -> slot != ZERO_EXIT).toArray();
        for (int slot : slots) if (slot == ZERO_EXIT) zeroEntered = false;
        stage = next;
        return slots;
    }

    public void clear() { stage = UNAWARE; zeroEntered = false; }

    public static int[] lineSlots(int from, int to) {
        if (from == to || from < UNAWARE || from > 2 || to < UNAWARE || to > 2) return new int[0];
        int[] slots = new int[3];
        int count = 0;
        if (to > from) {
            // Play entries only while rising, including thresholds crossed in the same tick.
            if (from < 0) slots[count++] = ZERO_ENTER;
            if (from < 1 && to >= 1) slots[count++] = ONE_ENTER;
            if (to == 2) slots[count++] = TWO_ENTER;
        } else {
            // Falling does not re-enter lower stages.
            if (from == 2) slots[count++] = TWO_EXIT;
            if (from >= 1 && to < 1) slots[count++] = ONE_EXIT;
            if (to == UNAWARE) slots[count++] = ZERO_EXIT;
        }
        return Arrays.copyOf(slots, count);
    }
}
