package cn.cnpcstealth.compat;
import cn.cnpcstealth.ai.StealthController;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import noppes.npcs.api.event.NpcEvent;
/** Stops CNPC's own target callbacks/attack dialogue before an unseen target is committed. */
public final class CnpcTargetGuard {
 @SubscribeEvent(priority=EventPriority.LOWEST)
 public void target(NpcEvent.TargetEvent event){
  if(event.entity!=null&&!StealthController.allowTarget(event.npc.getMCEntity(),event.entity.getMCEntity()))event.setCanceled(true);
 }
}
