package cn.cnpcstealth.api;

import noppes.npcs.api.entity.IEntity;
import noppes.npcs.entity.EntityNPCInterface;

/** Script-only evidence flag; never changes health, death, animation or normal AI. */
public final class FakeAlive {
    public static final String KEY = "CNPCFakeAlive";
    private FakeAlive() { }
    private static EntityNPCInterface npc(Object value) {
        if (value instanceof IEntity) value = ((IEntity<?>) value).getMCEntity();
        if (!(value instanceof EntityNPCInterface)) throw new IllegalArgumentException("Use a CustomNPCs NPC");
        return (EntityNPCInterface) value;
    }
    public static boolean isFakeAlive(Object value) {
        EntityNPCInterface npc = npc(value);
        return !npc.getPersistentData().contains(KEY, 1) || npc.getPersistentData().getBoolean(KEY);
    }
    public static void setFakeAlive(Object value, boolean alive) {
        EntityNPCInterface npc = npc(value);
        if (npc.level() == null || npc.level().isClientSide || npc.getServer() == null
            || !npc.getServer().isSameThread())
            throw new IllegalStateException("Set fakeAlive on the server main thread");
        npc.getPersistentData().putBoolean(KEY, alive);
    }
}
