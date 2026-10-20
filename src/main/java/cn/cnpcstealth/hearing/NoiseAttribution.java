package cn.cnpcstealth.hearing;

import java.util.*;

/** Carries confirmed action identity to its broadcast before any NPC-specific filtering. */
final class NoiseAttribution {
    private final Deque<Noise> evidence = new ArrayDeque<>();

    void observe(List<Noise> noises, long tick) {
        evidence.removeIf(n -> tick - n.tick > 2);
        for (Noise noise : noises) if (noise.source != null && !noise.worldBroadcast) evidence.addLast(noise);
        while (evidence.size() > 8192) evidence.removeFirst();
    }

    /** Null means several confirmed actors match: let their individual action streams handle it. */
    Noise resolve(Noise noise) {
        if (!noise.worldBroadcast || noise.source != null || !noise.sourceId.startsWith("anonymous:")) return noise;
        Noise match = null;
        for (Noise action : evidence) {
            if (!NoiseGate.group(action).equals(NoiseGate.group(noise)) || Math.abs(action.tick - noise.tick) > 1
                || action.position.squareDistanceTo(noise.position) >= 4) continue;
            if (match != null && !match.sourceId.equals(action.sourceId)) return null;
            match = action;
        }
        return match == null ? noise : noise.withSource(match);
    }
}
