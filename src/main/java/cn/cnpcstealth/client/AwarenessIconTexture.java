package cn.cnpcstealth.client;

import cn.cnpcstealth.ai.Awareness;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Flatten the layered eye before applying HUD opacity, so overlapping shapes fade together. */
public final class AwarenessIconTexture {
    public static final int TILE = 64, STEPS = 96, COLUMNS = 16;
    public static final int WIDTH = COLUMNS * TILE, HEIGHT = 19 * TILE;
    public static final double QUAD_SCALE = 32.0 / 31;
    private ResourceLocation location;

    public ResourceLocation location(Minecraft minecraft) {
        if (location == null) {
            BufferedImage source=createImage();
            com.mojang.blaze3d.platform.NativeImage image=new com.mojang.blaze3d.platform.NativeImage(WIDTH,HEIGHT,false);
            for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){int c=source.getRGB(x,y);image.setPixelRGBA(x,y,(c&0xff00ff00)|((c>>16)&255)|((c&255)<<16));}
            DynamicTexture texture = new DynamicTexture(image);
            location = minecraft.getTextureManager().register("cnpcstealth_awareness", texture);
            texture.setFilter(true, false);
        }
        return location;
    }
    public static int index(AwarenessIcon.Frame frame) {
        return (frame.baseColor == AwarenessIcon.PALE ? 0 : STEPS + 1) + (int) Math.round(frame.progress * STEPS);
    }
    public static int hearingIndex(double suspicion,int stage,double points) {
        double fraction=stage>=1?1:points>0?Math.max(0,Math.min(1,suspicion/points)):0;
        return 2*(STEPS+1)+(int)Math.round(fraction*STEPS);
    }
    public static BufferedImage createImage() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Rasterizer rasterizer = new Rasterizer(graphics);
        try {
            for (int i = 0; i < 2 * (STEPS + 1); i++) {
                boolean alert = i > STEPS;
                double progress = (i % (STEPS + 1)) / (double) STEPS;
                double value = alert ? Awareness.ALERT + progress * (Awareness.DETECTED - Awareness.ALERT)
                    : Math.min(Math.nextDown(Awareness.ALERT), progress * Awareness.ALERT);
                AwarenessIcon.Frame frame = AwarenessIcon.frame(value, alert ? 1 : 0);
                AffineTransform original = graphics.getTransform();
                graphics.translate((i % COLUMNS) * TILE + 32, (i / COLUMNS) * TILE + 32);
                graphics.scale(31, 31);
                AwarenessIcon.draw(frame, rasterizer);
                rasterizer.flush();
                graphics.setTransform(original);
            }
            for(int step=0;step<=STEPS;step++) {
                int i=2*(STEPS+1)+step;
                AffineTransform original=graphics.getTransform();
                graphics.translate((i%COLUMNS)*TILE+32,(i/COLUMNS)*TILE+32);
                graphics.setColor(new Color(AwarenessIcon.BROWN));graphics.fillOval(-28,-28,56,56);
                graphics.setStroke(new java.awt.BasicStroke(3.5f,java.awt.BasicStroke.CAP_BUTT,java.awt.BasicStroke.JOIN_ROUND));
                graphics.setColor(new Color(AwarenessIcon.PALE));graphics.drawOval(-29,-29,58,58);
                graphics.setColor(new Color(AwarenessIcon.YELLOW));graphics.draw(new java.awt.geom.Arc2D.Double(-29,-29,58,58,90,-360.0*step/STEPS,java.awt.geom.Arc2D.OPEN));
                graphics.setStroke(new java.awt.BasicStroke(4,java.awt.BasicStroke.CAP_ROUND,java.awt.BasicStroke.JOIN_ROUND));
                graphics.setColor(new Color(0xF2EBDD));
                Path2D.Double ear=new Path2D.Double();ear.moveTo(-10,3);ear.curveTo(-20,-25,19,-25,16,-4);ear.curveTo(15,4,4,5,3,14);ear.curveTo(2,25,-12,20,-11,12);graphics.draw(ear);
                Path2D.Double inner=new Path2D.Double();inner.moveTo(-6,-5);inner.curveTo(-9,-17,11,-17,8,-6);inner.curveTo(7,-1,-3,-3,-3,7);graphics.draw(inner);
                graphics.setTransform(original);
            }
        } finally { graphics.dispose(); }
        return image;
    }
    /** Fill each color layer once so antialiasing does not expose shared triangle edges. */
    private static final class Rasterizer implements AwarenessIcon.TriangleSink {
        private final Graphics2D graphics;
        private final Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        private int color = -1;
        Rasterizer(Graphics2D graphics) { this.graphics = graphics; }
        public void triangle(double x1, double y1, double x2, double y2, double x3, double y3, int rgb) {
            if (color != rgb) { flush(); color = rgb; }
            path.moveTo(x1, y1); path.lineTo(x2, y2); path.lineTo(x3, y3); path.closePath();
        }
        void flush() {
            if (color < 0) return;
            graphics.setColor(new Color(color)); graphics.fill(path);
            path.reset(); color = -1;
        }
    }
}
