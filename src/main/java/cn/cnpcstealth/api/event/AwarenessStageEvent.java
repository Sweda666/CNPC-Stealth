package cn.cnpcstealth.api.event;

import noppes.npcs.api.entity.ICustomNpc;
import noppes.npcs.api.entity.IPlayer;
import noppes.npcs.api.event.NpcEvent;

/** Read-only notification of one per-player stage boundary, not a cancellable action. */
public final class AwarenessStageEvent extends NpcEvent {
    public final IPlayer player;
    public final String playerUUID;
    public final int stage, previousStage, newStage;
    public final boolean entering, exiting;
    public final double previousAwareness, awareness;
    public final String reason;

    public AwarenessStageEvent(ICustomNpc npc, IPlayer player, String playerUUID,
                               int stage, boolean entering, int previousStage, int newStage,
                               double previousAwareness, double awareness, String reason) {
        super(npc);
        this.player = player;
        this.playerUUID = playerUUID;
        this.stage = stage;
        this.entering = entering;
        this.exiting = !entering;
        this.previousStage = previousStage;
        this.newStage = newStage;
        this.previousAwareness = previousAwareness;
        this.awareness = awareness;
        this.reason = reason;
    }
}
