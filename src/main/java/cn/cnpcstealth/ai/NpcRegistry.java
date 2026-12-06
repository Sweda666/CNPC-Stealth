package cn.cnpcstealth.ai;

import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.StealthSettings;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** Server-thread index of NPCs that currently listen for sounds. */
public final class NpcRegistry {
    private static final Map<Level, Set<Mob>> HEARING = new WeakHashMap<>();

    private NpcRegistry() { }

    /** Refresh one NPC after a tick or a configuration edit. */
    public static void observe(Mob npc, StealthSettings settings) {
        Level level = npc.level();
        if (level == null || level.isClientSide) return;
        Set<Mob> listeners = HEARING.get(level);
        boolean listening = settings.enabled && settings.hearing.flag(HearingSettings.Option.Enabled)
            && npc.isAlive() && !npc.isNoAi();
        if (listening) {
            if (listeners == null) {
                listeners = new HashSet<>();
                HEARING.put(level, listeners);
            }
            listeners.add(npc);
        } else if (listeners != null) {
            listeners.remove(npc);
            if (listeners.isEmpty()) HEARING.remove(level);
        }
    }

    public static Set<Mob> listeners(Level level) {
        Set<Mob> listeners = HEARING.get(level);
        return listeners == null ? Collections.emptySet() : listeners;
    }

    public static void removed(Entity entity) {
        Set<Mob> listeners = HEARING.get(entity.level());
        if (listeners != null) {
            listeners.remove(entity);
            if (listeners.isEmpty()) HEARING.remove(entity.level());
        }
    }

    public static void unload(Level level) { HEARING.remove(level); }
}
