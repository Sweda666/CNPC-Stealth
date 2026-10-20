package cn.cnpcstealth.api;

import noppes.npcs.api.entity.IEntity;
import noppes.npcs.entity.EntityNPCInterface;

/** Java entry point; NPC scripts can use event.npc.ai.getStealth() directly. */
public final class StealthAPI {
    public static final int UNAWARE = -1, STAGE_ZERO = 0, STAGE_ONE = 1, STAGE_TWO = 2;
    public static final int PRE_ALERT_NONE = 0, PRE_ALERT_TURN_ONCE = 1,
        PRE_ALERT_TRACK_PLAYER = 2, PRE_ALERT_HOLD_DIRECTION = 3;
    public static final int SEARCH_LOOK_AROUND = 0, SEARCH_WANDER_AND_LOOK = 1, SEARCH_NONE = 2, SEARCH_RANDOM = 3;
    public static final int DETECTED_NONE = 0, DETECTED_CALL_COMPANIONS = 1;
    public static final int LINE_ZERO_ENTER = 0, LINE_ZERO_EXIT = 1,
        LINE_ONE_ENTER = 2, LINE_ONE_EXIT = 3, LINE_TWO_ENTER = 4;

    private StealthAPI() { }
    public static NpcStealth get(Object npc) {
        if (npc instanceof IEntity) npc = ((IEntity<?>) npc).getMCEntity();
        if (!(npc instanceof EntityNPCInterface))
            throw new IllegalArgumentException("Use a CustomNPCs NPC or its script wrapper");
        return new NpcStealth((EntityNPCInterface) npc);
    }
    public static StealthConfig defaults() { return new StealthConfig(); }
}
