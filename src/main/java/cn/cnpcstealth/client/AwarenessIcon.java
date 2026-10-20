package cn.cnpcstealth.client;

import cn.cnpcstealth.ai.Awareness;

/** Shared vector geometry for the in-game HUD and the design preview. */
public final class AwarenessIcon {
    public static final int BROWN = 0x3B2A20, PALE = 0xDEDDD3, YELLOW = 0xE8BF42, RED = 0xDF4B3F;
    private static final int SEGMENTS = 96;

    public interface TriangleSink {
        void triangle(double x1, double y1, double x2, double y2, double x3, double y3, int rgb);
    }
    public static final class Frame {
        public final int baseColor, progressColor;
        public final double progress, pupilRadius;
        private Frame(int baseColor, int progressColor, double progress, double pupilRadius) {
            this.baseColor = baseColor; this.progressColor = progressColor;
            this.progress = clamp(progress); this.pupilRadius = pupilRadius;
        }
    }
    public static Frame frame(double awareness, int stage) {
        return frame(awareness, stage, Awareness.ALERT, Awareness.DETECTED);
    }
    public static Frame frame(double awareness, int stage, double alertPoints, double detectedPoints) {
        double value = Double.isFinite(awareness) ? awareness : 0;
        value = Math.max(0, Math.min(Math.max(0, detectedPoints), value));
        if (stage >= 2) return new Frame(YELLOW, RED, 1, 0.18);
        if (stage < 1 && alertPoints > 0 && value < alertPoints)
            return new Frame(PALE, YELLOW, value / alertPoints, 0.10);
        double alertStart = Math.max(0, alertPoints);
        double progress = detectedPoints > alertStart ? (value - alertStart) / (detectedPoints - alertStart) : 0;
        return new Frame(YELLOW, RED, progress, 0.18);
    }
    private static double clamp(double value) { return Math.max(0, Math.min(1, value)); }

    public static void draw(Frame frame, TriangleSink sink) {
        disc(sink, 0, 0, 0.91, BROWN);
        ring(sink, 1, frame.baseColor);
        ring(sink, frame.progress, frame.progressColor);
        eye(sink, 0.70, 0.34, 0x8B7359);
        eye(sink, 0.65, 0.285, 0xF2EBDD);
        disc(sink, 0, 0, 0.235, 0x947344);
        disc(sink, 0, 0, frame.pupilRadius, 0x1B140F);
        disc(sink, -0.045, -0.055, 0.035, 0xFFFAE9);
    }
    private static void ring(TriangleSink sink, double fraction, int color) {
        // In HUD coordinates +Y points down: twelve o'clock -> right -> bottom.
        int count = (int) Math.ceil(fraction * SEGMENTS);
        for (int i = 0; i < count; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / SEGMENTS;
            double b = -Math.PI / 2 + 2 * Math.PI * Math.min((i + 1.0) / SEGMENTS, fraction);
            double ax = Math.cos(a), ay = Math.sin(a), bx = Math.cos(b), by = Math.sin(b);
            sink.triangle(ax, ay, bx, by, ax * 0.88, ay * 0.88, color);
            sink.triangle(bx, by, bx * 0.88, by * 0.88, ax * 0.88, ay * 0.88, color);
        }
    }
    private static void disc(TriangleSink sink, double x, double y, double radius, int color) {
        for (int i = 0; i < SEGMENTS; i++) {
            double a = 2 * Math.PI * i / SEGMENTS, b = 2 * Math.PI * (i + 1) / SEGMENTS;
            sink.triangle(x, y, x + Math.cos(a) * radius, y + Math.sin(a) * radius,
                x + Math.cos(b) * radius, y + Math.sin(b) * radius, color);
        }
    }
    private static void eye(TriangleSink sink, double width, double height, int color) {
        for (int i = 0; i < 32; i++) {
            double t1 = i / 32.0, t2 = (i + 1) / 32.0;
            double x1 = (t1 * 2 - 1) * width, x2 = (t2 * 2 - 1) * width;
            double y1 = Math.sin(t1 * Math.PI) * height, y2 = Math.sin(t2 * Math.PI) * height;
            sink.triangle(0, 0, x1, -y1, x2, -y2, color);
            sink.triangle(0, 0, x2, y2, x1, y1, color);
        }
    }
}
