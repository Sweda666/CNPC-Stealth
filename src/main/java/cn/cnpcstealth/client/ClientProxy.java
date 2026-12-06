package cn.cnpcstealth.client;
import cn.cnpcstealth.CommonProxy;
import cn.cnpcstealth.network.StatePacket;
import cn.cnpcstealth.network.RuntimePacket;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import noppes.npcs.client.gui.mainmenu.GuiNpcAI;
import noppes.npcs.shared.client.gui.components.*;
public final class ClientProxy extends CommonProxy {
 static final Map<UUID,StatePacket> STATES=new HashMap<>();
 private final AwarenessIconRenderer icons=new AwarenessIconRenderer();
 @Override public void preInit(){MinecraftForge.EVENT_BUS.register(this);MinecraftForge.EVENT_BUS.register(new VisionRenderer());MinecraftForge.EVENT_BUS.register(new HearingDebugRenderer());MinecraftForge.EVENT_BUS.register(icons);}
 @Override public void receiveState(StatePacket packet){Minecraft mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().toString().equals(packet.dimension))return;
  var entity=mc.level.getEntity(packet.id);if(entity!=null&&entity.getUUID().equals(packet.uuid)){
   var next=packet.settings();if(!packet.editor){var tag=next.toTag();var previous=cn.cnpcstealth.config.StealthSettings.read(entity);tag.put("Dialogues",previous.dialogues.toTag());for(int i=0;i<5;i++){tag.putString("Line"+i,previous.stageLines[i]);tag.putString("Sound"+i,previous.stageSounds[i]);}next=cn.cnpcstealth.config.StealthSettings.fromTag(tag);}next.write(entity);STATES.put(packet.uuid,packet);
  }
  Screen screen=mc.screen;for(int i=0;i<8&&screen instanceof GuiBasic gui;i++){if(gui instanceof StealthEditor editor){editor.receive(packet);break;}screen=gui.wrapper.subgui;}
 }
 @Override public void receiveRuntime(RuntimePacket packet){Minecraft mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().toString().equals(packet.dimension))return;
  StatePacket previous=STATES.get(packet.uuid);var entity=mc.level.getEntity(packet.id);
  if(previous==null||entity==null||!entity.getUUID().equals(packet.uuid))return;
  packet.applyTo(previous);
 }
 @SubscribeEvent public void logout(ClientPlayerNetworkEvent.LoggingOut e){STATES.clear();icons.clear();}
 @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){if(e.phase!=TickEvent.Phase.END)return;Minecraft mc=Minecraft.getInstance();if(mc.level==null){STATES.clear();icons.clear();return;}STATES.entrySet().removeIf(item->{var p=item.getValue();var entity=mc.level.getEntity(p.id);return !p.dimension.equals(mc.level.dimension().location().toString())||entity==null||!entity.getUUID().equals(item.getKey());});}
 @SubscribeEvent public void init(ScreenEvent.Init.Post e){inject(e.getScreen());}
 @SubscribeEvent public void render(ScreenEvent.Render.Pre e){
  inject(e.getScreen());
  // CNPC normally draws every ancestor panel behind its child. Our detached tabs
  // need the world/background beneath them, without the ancestor AI layout.
  Screen active=e.getScreen();boolean stealth=false;
  for(int i=0;i<8&&active instanceof GuiBasic gui&&gui.wrapper.subgui!=null;i++){
   active=gui.wrapper.subgui;if(active instanceof CompactPage)stealth=true;
  }
  if(stealth){e.setCanceled(true);active.render(e.getGuiGraphics(),e.getMouseX(),e.getMouseY(),e.getPartialTick());}
 }
 private void inject(Screen screen){if(screen instanceof GuiNpcAI gui&&!gui.hasSubGui()&&gui.getButton(7801)==null)gui.addButton(new GuiButtonNop(gui,7801,gui.guiLeft+230,gui.guiTop+160,90,20,"cnpcstealth.title",b->gui.setSubGui(new StealthEditor(gui.npc))));}
}
