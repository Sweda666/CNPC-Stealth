package cn.cnpcstealth.client;
import java.util.*;
import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.network.StatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import com.mojang.blaze3d.systems.RenderSystem;
public final class AwarenessIconRenderer {
 private final Map<UUID,Progress> animations=new HashMap<>();
 private final List<Marker> markers=new ArrayList<>();
 private final AwarenessIconTexture texture=new AwarenessIconTexture();
 private Object frameWorld;
 public void clear(){animations.clear();markers.clear();frameWorld=null;}
 @SubscribeEvent public void captureWorld(RenderLevelStageEvent event){
  if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
  Minecraft mc=Minecraft.getInstance();markers.clear();if(frameWorld!=mc.level)animations.clear();frameWorld=mc.level;
  if(mc.level==null||mc.player==null||mc.options.hideGui)return;
  float partial=event.getPartialTick();var camera=event.getCamera().getPosition();
  float[] model=event.getPoseStack().last().pose().get(new float[16]),projection=event.getProjectionMatrix().get(new float[16]);
  int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();animations.keySet().retainAll(ClientProxy.STATES.keySet());
  for(var npc:mc.level.entitiesForRendering()){
   if(!CnpcBridge.isNpc(npc)||!npc.isAlive()||((noppes.npcs.entity.EntityNPCInterface)npc).isKilled()||npc.isInvisibleTo(mc.player))continue;
   StatePacket state=ClientProxy.STATES.get(npc.getUUID());boolean hearing=state!=null&&HearingHud.visible(state,mc.player.getUUID());boolean eye=state!=null&&state.showAwarenessIcon&&(state.awareness>0||state.stage>=2||state.vigilant);
   if(state==null||!state.dimension.equals(mc.level.dimension().location().toString())||!state.enabled||!eye&&!hearing){animations.remove(npc.getUUID());continue;}
   var position=ScreenMarkerLayout.project(model,projection,Mth.lerp(partial,npc.xOld,npc.getX())-camera.x,Mth.lerp(partial,npc.yOld,npc.getY())+npc.getBbHeight()-camera.y,Mth.lerp(partial,npc.zOld,npc.getZ())-camera.z,width,height,state.iconSize/2.0,state.iconOffset);
   markers.add(new Marker(state,position,!eye,IconVisibility.nearCrosshair(position,width,height),state.isFighting(mc.player.getUUID())));
  }
 }
 @SubscribeEvent public void renderHud(RenderGuiEvent.Post event){
  Minecraft mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||frameWorld!=mc.level||mc.options.hideGui)return;
  var graphics=event.getGuiGraphics();long now=System.nanoTime();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
  try{for(Marker marker:markers){var state=marker.state;Progress animation=animations.computeIfAbsent(state.uuid,id->new Progress(state,marker.hearing,now));double value=animation.value(state,marker.hearing,now);double opacity=animation.visibility.opacity(marker.nearCrosshair,marker.combat,state.hideIconInCombat,now);if(opacity<.001)continue;
   int index=marker.hearing?AwarenessIconTexture.hearingIndex(value,state.hearingStage,state.hearing.number(cn.cnpcstealth.config.HearingSettings.Option.InvestigationPoints)):AwarenessIconTexture.index(AwarenessIcon.frame(value,state.stage,state.alertPoints,state.detectedPoints));
   int size=(int)Math.round(state.iconSize*AwarenessIconTexture.QUAD_SCALE),x=(int)Math.round(marker.position.x-size/2.0),y=(int)Math.round(marker.position.y-size/2.0);
   RenderSystem.setShaderColor(1,1,1,(float)opacity);graphics.blit(texture.location(mc),x,y,size,size,(index%AwarenessIconTexture.COLUMNS)*AwarenessIconTexture.TILE,(index/AwarenessIconTexture.COLUMNS)*AwarenessIconTexture.TILE,AwarenessIconTexture.TILE,AwarenessIconTexture.TILE,AwarenessIconTexture.WIDTH,AwarenessIconTexture.HEIGHT);
  }}finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
 }
 private record Marker(StatePacket state,ScreenMarkerLayout.Position position,boolean hearing,boolean nearCrosshair,boolean combat){}
 private static double lerp(double a,double b,double t){return a+(b-a)*t;}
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
