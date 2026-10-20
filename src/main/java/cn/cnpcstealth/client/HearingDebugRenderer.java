package cn.cnpcstealth.client;
import cn.cnpcstealth.config.GlobalConfig;
import static cn.cnpcstealth.config.HearingSettings.Option.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Locale;
public final class HearingDebugRenderer {
 @SubscribeEvent public void render(RenderLevelStageEvent event){
  Minecraft mc=Minecraft.getInstance();if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||!GlobalConfig.hearingDebugEnabled()||!mc.options.renderDebug||mc.level==null)return;
  var camera=event.getCamera().getPosition();var pose=event.getPoseStack();var matrix=pose.last().pose();float partial=event.getPartialTick();
  for(var npc:mc.level.entitiesForRendering()){
   var p=ClientProxy.STATES.get(npc.getUUID());if(!DebugVisibility.hearing(npc,p,mc.level.dimension().location().toString())||npc.position().distanceToSqr(camera)>96*96)continue;
   double x=Mth.lerp(partial,npc.xOld,npc.getX()),y=Mth.lerp(partial,npc.yOld,npc.getY())+.12,z=Mth.lerp(partial,npc.zOld,npc.getZ());
   var b=DebugDrawing.begin(VertexFormat.Mode.DEBUG_LINE_STRIP);double radius=p.hearing.number(MaxDistance);
   for(int i=0;i<=96;i++){double a=i*Math.PI/48;DebugDrawing.vertex(b,matrix,camera,x+Math.sin(a)*radius,y,z+Math.cos(a)*radius,70,180,240,155);}DebugDrawing.end();
   if(p.hasHeardPosition){b=DebugDrawing.begin(VertexFormat.Mode.DEBUG_LINES);DebugDrawing.vertex(b,matrix,camera,x,y+1,z,80,200,255,220);DebugDrawing.vertex(b,matrix,camera,p.heardX,p.heardY+.2,p.heardZ,80,200,255,220);for(int axis=0;axis<3;axis++){double dx=axis==0?.25:0,dy=axis==1?.25:0,dz=axis==2?.25:0;DebugDrawing.vertex(b,matrix,camera,p.heardX-dx,p.heardY+.2-dy,p.heardZ-dz,255,200,70,230);DebugDrawing.vertex(b,matrix,camera,p.heardX+dx,p.heardY+.2+dy,p.heardZ+dz,255,200,70,230);}DebugDrawing.end();}
   String text=I18n.get("cnpcstealth.hearing.debug.suspicion")+" "+String.format(Locale.ROOT,"%.1f / %.1f",p.hearingSuspicion,p.hearing.number(InvestigationPoints))+"  "+I18n.get("cnpcstealth.hearing.debug.decay")+" "+String.format(Locale.ROOT,"%.1fs",p.hearingDecayDelay)+(p.hearingInvestigating?"  "+I18n.get("cnpcstealth.hearing.debug.investigating"):"");
   pose.pushPose();pose.translate(x-camera.x,y+npc.getBbHeight()+.6-camera.y,z-camera.z);pose.mulPose(event.getCamera().rotation());pose.scale(-.02f,-.02f,.02f);var buffers=mc.renderBuffers().bufferSource();mc.font.drawInBatch(text,-mc.font.width(text)/2f,0,0xffaadeff,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,15728880);buffers.endBatch();pose.popPose();
  }
 }
}
