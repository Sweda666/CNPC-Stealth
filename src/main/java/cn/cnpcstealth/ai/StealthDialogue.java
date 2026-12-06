package cn.cnpcstealth.ai;
import java.util.*;
import net.minecraft.entity.EntityLiving;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.controllers.data.Line;
import cn.cnpcstealth.config.*;
import cn.cnpcstealth.config.DialogueSettings.Action;
import cn.cnpcstealth.hearing.HearingSystem;
public final class StealthDialogue {
 private static final Map<EntityLiving,EnumMap<Action,Long>> LAST=new WeakHashMap<>();
 private StealthDialogue(){}
 public static void say(EntityLiving entity,Action action){
 if(!(entity instanceof EntityNPCInterface)||!entity.isEntityAlive()||entity.world.isRemote)return;
 EntityNPCInterface npc=(EntityNPCInterface)entity;StealthSettings settings=StealthSettings.cached(npc);
 EnumMap<Action,Long> last=LAST.computeIfAbsent(npc,k->new EnumMap<>(Action.class));long now=npc.world.getTotalWorldTime();
 long delay=Math.round(settings.hearing.number(HearingSettings.Option.DialogueCooldown)*20);
 Long previous=last.get(action);if(previous!=null&&now-previous<delay)return;
 DialogueSettings.Entry entry=settings.dialogues.random(action,npc.getRNG());if(entry==null)return;last.put(action,now);
 Line line=new Line(entry.text);line.setSound(entry.sound);
 HearingSystem.suppress(npc.world,npc.getPositionVector(),entry.sound);
 HearingSystem.withSuppressed(()->npc.saySurrounding(line));
 }
 public static void clear(EntityLiving npc){LAST.remove(npc);}
}
