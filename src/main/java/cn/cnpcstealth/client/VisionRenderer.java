package cn.cnpcstealth.client;
import cn.cnpcstealth.config.GlobalConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import com.mojang.blaze3d.vertex.VertexFormat;
public final class VisionRenderer {
 @SubscribeEvent public void render(RenderLevelStageEvent event){
  Minecraft mc=Minecraft.getInstance();if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||!GlobalConfig.visionDebugEnabled()||!mc.options.renderDebug||mc.level==null)return;
  var camera=event.getCamera().getPosition();var matrix=event.getPoseStack().last().pose();float partial=event.getPartialTick();
  for(var npc:mc.level.entitiesForRendering()){
   var p=ClientProxy.STATES.get(npc.getUUID());if(!DebugVisibility.vision(npc,p,mc.level.dimension().location().toString())||npc.position().distanceToSqr(camera)>96*96)continue;
   double x=Mth.lerp(partial,npc.xOld,npc.getX()),y=Mth.lerp(partial,npc.yOld,npc.getY())+.08,z=Mth.lerp(partial,npc.zOld,npc.getZ());LivingEntity living=(LivingEntity)npc;
   double yaw=living.yHeadRotO+Mth.wrapDegrees(living.yHeadRot-living.yHeadRotO)*partial;int r=p.stage==0?51:255,g=p.stage==2?38:217,blue=51;int segments=Math.max(12,(int)(p.angle/4));
   var b=DebugDrawing.begin(VertexFormat.Mode.TRIANGLE_FAN);DebugDrawing.vertex(b,matrix,camera,x,y,z,r,g,blue,30);
   for(int i=0;i<=segments;i++){double angle=Math.toRadians(yaw-p.angle/2+p.angle*i/segments);DebugDrawing.vertex(b,matrix,camera,x-Math.sin(angle)*p.distance,y,z+Math.cos(angle)*p.distance,r,g,blue,30);}DebugDrawing.end();
   b=DebugDrawing.begin(VertexFormat.Mode.DEBUG_LINE_STRIP);DebugDrawing.vertex(b,matrix,camera,x,y+.01,z,r,g,blue,230);
   for(int i=0;i<=segments;i++){double angle=Math.toRadians(yaw-p.angle/2+p.angle*i/segments);DebugDrawing.vertex(b,matrix,camera,x-Math.sin(angle)*p.distance,y+.01,z+Math.cos(angle)*p.distance,r,g,blue,230);}DebugDrawing.vertex(b,matrix,camera,x,y+.01,z,r,g,blue,230);DebugDrawing.end();
  }
 }
}
