package cn.cnpcstealth.ai;

import cn.cnpcstealth.config.HearingSettings;
import cn.cnpcstealth.config.StealthSettings;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;

/** Server-thread index maintained by entity/configuration updates and world callbacks. */
public final class NpcRegistry {
    private static final Map<World, Set<EntityLiving>> HEARING = new WeakHashMap<>();
    private NpcRegistry() { }

    public static void observe(EntityLiving npc, StealthSettings settings) {
        if (npc.world == null || npc.world.isRemote) return;
        boolean listening = settings.enabled && settings.hearing.flag(HearingSettings.Option.Enabled)
            && npc.isEntityAlive() && !npc.isAIDisabled();
        Set<EntityLiving> listeners = HEARING.get(npc.world);
        if (listening) {
            if (listeners == null) { listeners = new HashSet<>(); HEARING.put(npc.world, listeners); }
            listeners.add(npc);
        } else if (listeners != null) listeners.remove(npc);
    }

    public static Set<EntityLiving> listeners(World world) {
        Set<EntityLiving> listeners = HEARING.get(world);
        return listeners == null ? Collections.emptySet() : listeners;
    }

    public static void removed(Entity entity) {
        Set<EntityLiving> listeners = HEARING.get(entity.world);
        if (listeners != null) listeners.remove(entity);
    }

    public static void unload(World world) { HEARING.remove(world); }
}
