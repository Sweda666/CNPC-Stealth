package cn.cnpcstealth.client;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
final class DebugDrawing {
 static BufferBuilder begin(VertexFormat.Mode mode){RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.depthMask(false);RenderSystem.setShader(GameRenderer::getPositionColorShader);BufferBuilder b=Tesselator.getInstance().getBuilder();b.begin(mode,DefaultVertexFormat.POSITION_COLOR);return b;}
 static void end(){BufferUploader.drawWithShader(Tesselator.getInstance().getBuilder().end());RenderSystem.depthMask(true);RenderSystem.enableCull();RenderSystem.disableBlend();}
 static void vertex(BufferBuilder b,Matrix4f m,Vec3 camera,double x,double y,double z,int r,int g,int blue,int a){b.vertex(m,(float)(x-camera.x),(float)(y-camera.y),(float)(z-camera.z)).color(r,g,blue,a).endVertex();}
}
