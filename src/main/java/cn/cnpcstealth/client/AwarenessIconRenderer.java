package cn.cnpcstealth.client;

import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.network.StatePacket;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.BufferUtils;

public final class AwarenessIconRenderer {
    private final Map<UUID, Progress> animations = new HashMap<>();
    private final List<Marker> markers = new ArrayList<>();
    private final AwarenessIconTexture texture = new AwarenessIconTexture();
    private final FloatBuffer matrixBuffer = BufferUtils.createFloatBuffer(16);
    private final float[] modelView = new float[16], projection = new float[16];
    private Object frameWorld;
    public void clear() { animations.clear(); markers.clear(); frameWorld = null; }

    @SubscribeEvent public void captureWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        markers.clear();
        if (frameWorld != mc.world) animations.clear();
        frameWorld = mc.world;
        if (mc.world == null || mc.player == null || mc.getRenderViewEntity() == null || mc.gameSettings.hideGUI) return;
        animations.keySet().retainAll(ClientProxy.STATES.keySet());
        readMatrix(GL11.GL_MODELVIEW_MATRIX, modelView);
        readMatrix(GL11.GL_PROJECTION_MATRIX, projection);
        Entity camera = mc.getRenderViewEntity();
        float partial = event.getPartialTicks();
        double cx = lerp(camera.lastTickPosX, camera.posX, partial);
        double cy = lerp(camera.lastTickPosY, camera.posY, partial);
        double cz = lerp(camera.lastTickPosZ, camera.posZ, partial);
        ScaledResolution resolution = new ScaledResolution(mc);
        for (Entity npc : mc.world.loadedEntityList) {
            if (!CnpcBridge.isNpc(npc) || npc.isDead || npc.isInvisibleToPlayer(mc.player)) continue;
            StatePacket state = ClientProxy.STATES.get(npc.getUniqueID());
            boolean hearing=state!=null && HearingHud.visible(state,mc.player.getUniqueID());
            boolean eye=state!=null && state.showAwarenessIcon && (state.awareness>0 || state.stage>=2 || state.vigilant);
            if (state == null || state.dimension != mc.world.provider.getDimension() || !state.enabled
                || !eye && !hearing) {
                animations.remove(npc.getUniqueID());
                continue;
            }
            ScreenMarkerLayout.Position position = ScreenMarkerLayout.project(modelView, projection,
                lerp(npc.lastTickPosX, npc.posX, partial) - cx,
                lerp(npc.lastTickPosY, npc.posY, partial) + npc.height - cy,
                lerp(npc.lastTickPosZ, npc.posZ, partial) - cz,
                resolution.getScaledWidth(), resolution.getScaledHeight(), state.iconSize / 2.0, state.iconOffset);
            markers.add(new Marker(state, position, !eye,
                IconVisibility.nearCrosshair(position, resolution.getScaledWidth(), resolution.getScaledHeight()),
                state.isFighting(mc.player.getUniqueID())));
        }
    }
    private void readMatrix(int name, float[] target) {
        matrixBuffer.clear(); GL11.glGetFloat(name, matrixBuffer); matrixBuffer.get(target);
    }

    @SubscribeEvent public void renderHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.world != frameWorld || mc.gameSettings.hideGUI || markers.isEmpty()) return;
        long now = System.nanoTime();
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D), lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), writeDepth = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        int boundTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.enableTexture2D(); GlStateManager.disableLighting(); GlStateManager.disableCull();
            GlStateManager.disableAlpha();
            GlStateManager.enableBlend(); GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableDepth(); GlStateManager.depthMask(false);
            mc.getTextureManager().bindTexture(this.texture.location(mc));
            Tessellator tessellator = Tessellator.getInstance(); BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (Marker marker : markers) {
                StatePacket state = marker.state;
                Progress animation = animations.computeIfAbsent(state.uuid, id -> new Progress(state, marker.hearing, now));
                double value = animation.value(state, marker.hearing, now);
                double opacity = animation.visibility.opacity(marker.nearCrosshair, marker.combat, state.hideIconInCombat, now);
                if (opacity < 0.001) continue;
                int index=marker.hearing?AwarenessIconTexture.hearingIndex(value,state.hearingStage,state.hearing.number(cn.cnpcstealth.config.HearingSettings.Option.InvestigationPoints))
                    :AwarenessIconTexture.index(AwarenessIcon.frame(value,state.stage,state.alertPoints,state.detectedPoints));
                draw(buffer, marker, index, opacity);
            }
            tessellator.draw();
        } finally {
            GlStateManager.depthMask(writeDepth);
            if (depth) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            GlStateManager.bindTexture(boundTexture);
            if (alphaTest) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.popMatrix();
        }
    }
    private static void draw(BufferBuilder buffer, Marker marker, int index, double opacity) {
        double u0 = (index % AwarenessIconTexture.COLUMNS) * AwarenessIconTexture.TILE / (double) AwarenessIconTexture.WIDTH;
        double v0 = (index / AwarenessIconTexture.COLUMNS) * AwarenessIconTexture.TILE / (double) AwarenessIconTexture.HEIGHT;
        double u1 = u0 + AwarenessIconTexture.TILE / (double) AwarenessIconTexture.WIDTH;
        double v1 = v0 + AwarenessIconTexture.TILE / (double) AwarenessIconTexture.HEIGHT;
        double radius = marker.state.iconSize / 2.0 * AwarenessIconTexture.QUAD_SCALE;
        double x = marker.position.x, y = marker.position.y;
        int alpha = (int) Math.round(opacity * 255);
        vertex(buffer, x - radius, y + radius, u0, v1, alpha);
        vertex(buffer, x + radius, y + radius, u1, v1, alpha);
        vertex(buffer, x + radius, y - radius, u1, v0, alpha);
        vertex(buffer, x - radius, y - radius, u0, v0, alpha);
    }
    private static void vertex(BufferBuilder buffer, double x, double y, double u, double v, int alpha) {
        buffer.pos(x, y, 0).tex(u, v).color(255, 255, 255, alpha).endVertex();
    }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    private static final class Marker {
        final StatePacket state;
        final ScreenMarkerLayout.Position position;
        final boolean hearing, nearCrosshair, combat;
        Marker(StatePacket state, ScreenMarkerLayout.Position position, boolean hearing, boolean nearCrosshair, boolean combat) {
            this.state = state; this.position = position; this.hearing=hearing; this.nearCrosshair = nearCrosshair; this.combat = combat;
        }
    }
    private static final class Progress {
        private StatePacket packet;
        private double from, target;
        private long started;
        private boolean hearing;
        final IconVisibility visibility = new IconVisibility();
        Progress(StatePacket packet, boolean hearing, long now) {
            this.packet = packet; this.hearing=hearing; from = target = hearing?packet.hearingSuspicion:packet.awareness; started = now;
        }
        double value(StatePacket next, boolean ears, long now) {
            double current = lerp(from, target, Math.max(0, Math.min(1, (now - started) / 250_000_000.0)));
            if (next != packet || ears!=hearing) {
                if (ears!=hearing) current=ears?next.hearingSuspicion:next.awareness;
                packet = next; from = ears==hearing?current:ears?next.hearingSuspicion:next.awareness; hearing=ears; target = ears?next.hearingSuspicion:next.awareness; started = now;
            }
            return current;
        }
    }
}
