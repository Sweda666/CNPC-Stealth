package cn.cnpcstealth.client;

import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.config.HearingSettings.Option;
import cn.cnpcstealth.network.StatePacket;
import net.minecraft.world.entity.Entity;
import noppes.npcs.entity.EntityNPCInterface;

/** Shared eligibility for F3 overlays, checked against the live client entity each frame. */
public final class DebugVisibility {
    private DebugVisibility() { }
    public static boolean vision(Entity npc, StatePacket state, String dimension) {
        return CnpcBridge.isNpc(npc) && !npc.isRemoved() && npc.isAlive()
            && !((EntityNPCInterface) npc).isKilled()
            && state != null && state.enabled && state.dimension.equals(dimension);
    }
    public static boolean hearing(Entity npc, StatePacket state, String dimension) {
        return vision(npc, state, dimension) && state.hearing.flag(Option.Enabled);
    }
}
