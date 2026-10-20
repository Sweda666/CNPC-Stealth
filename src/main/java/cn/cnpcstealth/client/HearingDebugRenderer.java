package cn.cnpcstealth.client;
import java.util.Locale;
import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.config.GlobalConfig;
import cn.cnpcstealth.network.StatePacket;
import static cn.cnpcstealth.config.HearingSettings.Option.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

public final class HearingDebugRenderer {
 @SubscribeEvent public void render(RenderWorldLastEvent event){
  Minecraft mc=Minecraft.getMinecraft();if(!GlobalConfig.hearingDebugEnabled()||!mc.gameSettings.showDebugInfo||mc.world==null||mc.getRenderViewEntity()==null)return;
  Entity camera=mc.getRenderViewEntity();double t=event.getPartialTicks();
  double cx=camera.lastTickPosX+(camera.posX-camera.lastTickPosX)*t,cy=camera.lastTickPosY+(camera.posY-camera.lastTickPosY)*t,cz=camera.lastTickPosZ+(camera.posZ-camera.lastTickPosZ)*t;
  GlStateManager.pushMatrix();GlStateManager.translate(-cx,-cy,-cz);
  boolean lighting=GL11.glIsEnabled(GL11.GL_LIGHTING),texture=GL11.glIsEnabled(GL11.GL_TEXTURE_2D),blend=GL11.glIsEnabled(GL11.GL_BLEND);
  boolean depthWrite=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
  int bound=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D),src=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dst=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),srcA=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),dstA=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
  float line=GL11.glGetFloat(GL11.GL_LINE_WIDTH);
  GlStateManager.disableTexture2D();GlStateManager.disableLighting();GlStateManager.enableBlend();GlStateManager.tryBlendFuncSeparate(770,771,1,0);GlStateManager.depthMask(false);GL11.glLineWidth(1);
  try{for(Entity npc:mc.world.loadedEntityList){
   if(!CnpcBridge.isNpc(npc)||npc.getDistanceSq(camera)>96*96)continue;
   StatePacket p=ClientProxy.STATES.get(npc.getUniqueID());if(!DebugVisibility.hearing(npc,p,mc.world.provider.getDimension()))continue;
   double x=npc.lastTickPosX+(npc.posX-npc.lastTickPosX)*t,y=npc.lastTickPosY+(npc.posY-npc.lastTickPosY)*t+.12,z=npc.lastTickPosZ+(npc.posZ-npc.lastTickPosZ)*t;
   Tessellator tess=Tessellator.getInstance();BufferBuilder b=tess.getBuffer();
   b.begin(GL11.GL_LINE_STRIP,DefaultVertexFormats.POSITION_COLOR);
   double radius=p.hearing.number(MaxDistance);for(int i=0;i<=96;i++){double a=i*Math.PI/48;b.pos(x+Math.sin(a)*radius,y,z+Math.cos(a)*radius).color(70,180,240,155).endVertex();}tess.draw();
   if(p.hasHeardPosition){b.begin(GL11.GL_LINES,DefaultVertexFormats.POSITION_COLOR);b.pos(x,y+1,z).color(80,200,255,220).endVertex();b.pos(p.heardX,p.heardY+.2,p.heardZ).color(80,200,255,220).endVertex();for(int axis=0;axis<3;axis++){double dx=axis==0?.25:0,dy=axis==1?.25:0,dz=axis==2?.25:0;b.pos(p.heardX-dx,p.heardY+.2-dy,p.heardZ-dz).color(255,200,70,230).endVertex();b.pos(p.heardX+dx,p.heardY+.2+dy,p.heardZ+dz).color(255,200,70,230).endVertex();}tess.draw();}
   String text=I18n.format("cnpcstealth.hearing.debug.suspicion")+" "+String.format(Locale.ROOT,"%.1f / %.1f",p.hearingSuspicion,p.hearing.number(InvestigationPoints))
    +"  "+I18n.format("cnpcstealth.hearing.debug.decay")+" "+String.format(Locale.ROOT,"%.1fs",p.hearingDecayDelay)
    +(p.hearingInvestigating?"  "+I18n.format("cnpcstealth.hearing.debug.investigating"):"");
   GlStateManager.pushMatrix();GlStateManager.translate(x,y+npc.height+.6,z);GlStateManager.rotate(-mc.getRenderManager().playerViewY,0,1,0);GlStateManager.rotate(mc.getRenderManager().playerViewX,1,0,0);GlStateManager.scale(-.02,-.02,.02);GlStateManager.enableTexture2D();mc.fontRenderer.drawString(text,-mc.fontRenderer.getStringWidth(text)/2,0,0xAADEFF);GlStateManager.disableTexture2D();GlStateManager.popMatrix();
  }}finally{GL11.glLineWidth(line);GlStateManager.depthMask(depthWrite);GlStateManager.tryBlendFuncSeparate(src,dst,srcA,dstA);GlStateManager.bindTexture(bound);if(texture)GlStateManager.enableTexture2D();else GlStateManager.disableTexture2D();if(lighting)GlStateManager.enableLighting();else GlStateManager.disableLighting();if(blend)GlStateManager.enableBlend();else GlStateManager.disableBlend();GlStateManager.color(1,1,1,1);GlStateManager.popMatrix();}
 }
}
