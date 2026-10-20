package cn.cnpcstealth.compat;

import cn.cnpcstealth.ai.AwarenessStages;
import cn.cnpcstealth.api.event.AwarenessStageEvent;
import cn.cnpcstealth.api.event.VigilanceEvent;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import noppes.npcs.EventHooks;
import noppes.npcs.api.NpcAPI;
import noppes.npcs.api.entity.ICustomNpc;
import noppes.npcs.api.entity.IPlayer;
import noppes.npcs.controllers.ScriptContainer;
import noppes.npcs.controllers.ScriptController;
import noppes.npcs.entity.EntityNPCInterface;

public final class StealthScriptHooks {
    private StealthScriptHooks() { }

    public static void fire(EntityLiving entity, UUID playerId, AwarenessStages.Change change,
                            int from, int to, double before, double after, String reason) {
        if (!(entity instanceof EntityNPCInterface)) return;
        EntityNPCInterface npc = (EntityNPCInterface) entity;
        NpcAPI api = NpcAPI.Instance();
        EntityPlayer player = npc.world.getPlayerEntityByUUID(playerId);
        AwarenessStageEvent event = new AwarenessStageEvent((ICustomNpc) api.getIEntity(npc),
            player == null ? null : (IPlayer) api.getIEntity(player), playerId.toString(),
            change.stage, change.entering, from, to, before, after, reason);
        api.events().post(event);
        if (npc.script == null || !npc.script.isEnabled() || ScriptController.Instance == null) return;
        if (ScriptController.Instance.lastLoaded > npc.script.lastInited) {
            npc.script.lastInited = ScriptController.Instance.lastLoaded;
            EventHooks.onNPCInit(npc);
        }
        // Snapshot the list: callbacks may edit NPC script settings.
        dispatch(npc.script.getScripts(), change.hook(), event);
    }

    static void dispatch(List<ScriptContainer> scripts, String hook, AwarenessStageEvent event) {
        for (ScriptContainer script : new ArrayList<>(scripts)) {
            script.run("stealthStageChanged", event);
            script.run(hook, event);
        }
    }
    public static void fireVigilance(EntityLiving entity, UUID corpse, Vec3d position, boolean entering,
                                     double remaining, String reason) {
        if (!(entity instanceof EntityNPCInterface)) return;
        EntityNPCInterface npc = (EntityNPCInterface) entity;
        NpcAPI api = NpcAPI.Instance();
        VigilanceEvent event = new VigilanceEvent((ICustomNpc) api.getIEntity(npc), corpse.toString(),
            position.x, position.y, position.z, entering, remaining, reason);
        api.events().post(event);
        if (npc.script == null || !npc.script.isEnabled() || ScriptController.Instance == null) return;
        if (ScriptController.Instance.lastLoaded > npc.script.lastInited) {
            npc.script.lastInited = ScriptController.Instance.lastLoaded;
            EventHooks.onNPCInit(npc);
        }
        for (ScriptContainer script : new ArrayList<>(npc.script.getScripts())) {
            script.run("stealthVigilanceChanged", event);
            script.run(entering ? "stealthVigilanceEnter" : "stealthVigilanceExit", event);
        }
    }

    public static boolean fireHearing(EntityLiving entity,String hook,cn.cnpcstealth.hearing.Noise noise,
        String reason,double intensity,double before,double after,int from,int to) {
        if (!(entity instanceof EntityNPCInterface)) return false;
        EntityNPCInterface npc=(EntityNPCInterface)entity; NpcAPI api=NpcAPI.Instance();
        noppes.npcs.api.entity.IEntity source=noise==null||noise.source==null?null:api.getIEntity(noise.source);
        cn.cnpcstealth.api.event.HearingEvent event=hook.equals("stealthNoiseHeard")
            ?new cn.cnpcstealth.api.event.HearingEvent.Heard((ICustomNpc)api.getIEntity(npc),source,noise,intensity,before,after,from)
            :new cn.cnpcstealth.api.event.HearingEvent((ICustomNpc)api.getIEntity(npc),source,noise,reason,intensity,before,after,from,to,hook.endsWith("Enter"),hook.endsWith("Exit"));
        if(hook.matches("stealthHearingStage[01](Enter|Exit)")) {
            // A direct jump emits each traversed boundary with its own stage number.
            event=new cn.cnpcstealth.api.event.HearingEvent((ICustomNpc)api.getIEntity(npc),source,noise,reason,intensity,before,after,from,to,hook.endsWith("Enter"),hook.endsWith("Exit"),hook.charAt("stealthHearingStage".length())-'0');
        }
        api.events().post(event);
        if(npc.script!=null&&npc.script.isEnabled()&&ScriptController.Instance!=null) {
            if(ScriptController.Instance.lastLoaded>npc.script.lastInited){npc.script.lastInited=ScriptController.Instance.lastLoaded;EventHooks.onNPCInit(npc);}
            for(ScriptContainer script:new ArrayList<>(npc.script.getScripts())) {
                if(hook.startsWith("stealthHearingStage"))script.run("stealthHearingStageChanged",event);
                script.run(hook,event);
            }
        }
        return event.isCancelable()&&event.isCanceled();
    }
}
