package cn.cnpcstealth.client;

/** Level-to-HUD projection using Minecraft's current column-major GL matrices. */
public final class ScreenMarkerLayout {
    public static final double ICON_RADIUS = 8, EDGE_PADDING = 6;

    public static final class Position {
        public final double x, y;
        public final boolean atEdge;
        private Position(double x, double y, boolean atEdge) { this.x = x; this.y = y; this.atEdge = atEdge; }
    }
    public static Position project(float[] modelView, float[] projection, double x, double y, double z,
                                   double width, double height) {
        return project(modelView, projection, x, y, z, width, height, ICON_RADIUS, 0);
    }
    public static Position project(float[] modelView, float[] projection, double x, double y, double z,
                                   double width, double height, double radius, double offset) {
        double vx = modelView[0] * x + modelView[4] * y + modelView[8] * z + modelView[12];
        double vy = modelView[1] * x + modelView[5] * y + modelView[9] * z + modelView[13];
        double vz = modelView[2] * x + modelView[6] * y + modelView[10] * z + modelView[14];
        double vw = modelView[3] * x + modelView[7] * y + modelView[11] * z + modelView[15];
        double clipX = projection[0] * vx + projection[4] * vy + projection[8] * vz + projection[12] * vw;
        double clipY = projection[1] * vx + projection[5] * vy + projection[9] * vz + projection[13] * vw;
        double clipW = projection[3] * vx + projection[7] * vy + projection[11] * vz + projection[15] * vw;
        return place(clipX, clipY, clipW, width, height, radius, offset);
    }
    public static Position place(double clipX, double clipY, double clipW, double width, double height) {
        return place(clipX, clipY, clipW, width, height, ICON_RADIUS, 0);
    }
    public static Position place(double clipX, double clipY, double clipW, double width, double height,
                                 double radius, double offset) {
        double cx = width / 2, cy = height / 2;
        double inset = Math.max(0, Math.min(radius + EDGE_PADDING, Math.min(cx, cy) - 1));
        double halfWidth = Math.max(1, cx - inset), halfHeight = Math.max(1, cy - inset);
        if (clipW > 0.0001) {
            double x = cx + clipX / clipW * cx, y = cy - clipY / clipW * cy - offset;
            if (x >= inset && x <= width - inset && y >= inset && y <= height - inset)
                return new Position(x, y, false);
        }
        // Negative W would mirror a rear NPC onto the wrong side. Rear bearings
        // occupy the lower edge, preserving their actual left/right component.
        double dx = clipX * cx, dy = clipW > 0.0001 ? -clipY * cy - offset * clipW : Math.abs(clipW) * cy;
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || Math.abs(dx) + Math.abs(dy) < 0.000001) {
            dx = 0; dy = 1;
        }
        double scale = 1 / Math.max(Math.abs(dx) / halfWidth, Math.abs(dy) / halfHeight);
        return new Position(cx + dx * scale, cy + dy * scale, true);
    }
}
