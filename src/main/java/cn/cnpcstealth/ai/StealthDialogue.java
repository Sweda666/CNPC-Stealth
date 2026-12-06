package cn.cnpcstealth.ai;
import java.util.*;
import net.minecraft.world.entity.Mob;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.controllers.data.Line;
import cn.cnpcstealth.config.*;
import cn.cnpcstealth.config.DialogueSettings.Action;
import cn.cnpcstealth.hearing.HearingSystem;
public final class StealthDialogue {
 private static final Map<Mob,EnumMap<Action,Long>> LAST=new WeakHashMap<>();
 private StealthDialogue(){}
 public static void say(Mob entity,Action action){
 if(!(entity instanceof EntityNPCInterface)||!entity.isAlive()||entity.level().isClientSide)return;
 EntityNPCInterface npc=(EntityNPCInterface)entity;StealthSettings settings=StealthSettings.cached(npc);
 EnumMap<Action,Long> last=LAST.computeIfAbsent(npc,k->new EnumMap<>(Action.class));long now=npc.level().getGameTime();
 long delay=Math.round(settings.hearing.number(HearingSettings.Option.DialogueCooldown)*20);
 Long previous=last.get(action);if(previous!=null&&now-previous<delay)return;
 DialogueSettings.Entry entry=settings.dialogues.random(action,npc.getRandom());if(entry==null)return;last.put(action,now);
 Line line=new Line(entry.text);line.setSound(entry.sound);
 HearingSystem.suppress(npc.level(),npc.position(),entry.sound);
 HearingSystem.withSuppressed(()->npc.saySurrounding(line));
 }
 public static void clear(Mob npc){LAST.remove(npc);}
}
