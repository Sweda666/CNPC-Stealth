package cn.cnpcstealth.api.event;

import noppes.npcs.api.entity.ICustomNpc;
import noppes.npcs.api.event.NpcEvent;

/** Corpse evidence belongs to an NPC, independently of per-player awareness events. */
public final class VigilanceEvent extends NpcEvent {
    public final String corpseUUID, reason;
    public final boolean entering, exiting;
    public final double x, y, z, remainingSeconds;

    public VigilanceEvent(ICustomNpc npc, String corpseUUID, double x, double y, double z,
                          boolean entering, double remainingSeconds, String reason) {
        super(npc);
        this.corpseUUID = corpseUUID; this.x = x; this.y = y; this.z = z;
        this.entering = entering; this.exiting = !entering;
        this.remainingSeconds = remainingSeconds; this.reason = reason;
    }
}
