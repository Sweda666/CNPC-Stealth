package cn.cnpcstealth.client;

import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.config.GlobalConfig;
import cn.cnpcstealth.config.StealthSettings;
import cn.cnpcstealth.network.StatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

public final class VisionRenderer {
    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!GlobalConfig.visionDebugEnabled() || !mc.gameSettings.showDebugInfo
            || mc.world == null || mc.getRenderViewEntity() == null) return;
        Entity camera = mc.getRenderViewEntity();
        float partial = event.getPartialTicks();
        double cx = lerp(camera.lastTickPosX, camera.posX, partial);
        double cy = lerp(camera.lastTickPosY, camera.posY, partial);
        double cz = lerp(camera.lastTickPosZ, camera.posZ, partial);
        GlStateManager.pushMatrix();
        GlStateManager.translate(-cx, -cy, -cz);
        GlStateManager.disableTexture2D(); GlStateManager.disableLighting(); GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GL11.glLineWidth(2);
        try {
            for (Entity e : mc.world.loadedEntityList) {
                if (!CnpcBridge.isNpc(e) || e.getDistanceSq(camera) > 96 * 96) continue;
                StatePacket state = ClientProxy.STATES.get(e.getUniqueID());
                if (!DebugVisibility.vision(e, state, mc.world.provider.getDimension())) continue;
                StealthSettings s = state.settings();
                double x = lerp(e.lastTickPosX, e.posX, partial), y = lerp(e.lastTickPosY, e.posY, partial) + 0.08;
                double z = lerp(e.lastTickPosZ, e.posZ, partial);
                net.minecraft.entity.EntityLivingBase living = (net.minecraft.entity.EntityLivingBase) e;
                double yaw = living.prevRotationYawHead + MathHelper.wrapDegrees(living.rotationYawHead - living.prevRotationYawHead) * partial;
                float r = state.stage == 0 ? 0.2f : 1f, g = state.stage == 2 ? 0.15f : 0.85f, b = 0.2f;
                Tessellator t = Tessellator.getInstance(); BufferBuilder buffer = t.getBuffer();
                int segments = Math.max(12, (int) (s.angle / 4));
                buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
                vertex(buffer, x, y, z, r, g, b, 0.12f);
                for (int i = 0; i <= segments; i++) {
                    double theta = Math.toRadians(yaw - s.angle / 2 + s.angle * i / segments);
                    vertex(buffer, x - Math.sin(theta) * s.distance, y, z + Math.cos(theta) * s.distance, r, g, b, 0.12f);
                }
                t.draw();
                buffer.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
                vertex(buffer, x, y + 0.01, z, r, g, b, 0.9f);
                for (int i = 0; i <= segments; i++) {
                    double theta = Math.toRadians(yaw - s.angle / 2 + s.angle * i / segments);
                    vertex(buffer, x - Math.sin(theta) * s.distance, y + 0.01, z + Math.cos(theta) * s.distance, r, g, b, 0.9f);
                }
                vertex(buffer, x, y + 0.01, z, r, g, b, 0.9f); t.draw();
            }
        } finally {
            GL11.glLineWidth(1); GlStateManager.depthMask(true); GlStateManager.disableBlend();
            GlStateManager.enableCull(); GlStateManager.enableTexture2D(); GlStateManager.enableLighting();
            GlStateManager.color(1, 1, 1, 1); GlStateManager.popMatrix();
        }
        // Entity ids may be reused after a world change; UUIDs keep cached state separate.
        ClientProxy.STATES.entrySet().removeIf(entry -> {
            Entity entity = mc.world.getEntityByID(entry.getValue().id);
            return entity == null || !entity.getUniqueID().equals(entry.getKey());
        });
    }
    private static double lerp(double a, double b, double p) { return a + (b - a) * p; }
    private static void vertex(BufferBuilder buffer, double x, double y, double z, float r, float g, float b, float a) {
        buffer.pos(x, y, z).color(r, g, b, a).endVertex();
    }
}
