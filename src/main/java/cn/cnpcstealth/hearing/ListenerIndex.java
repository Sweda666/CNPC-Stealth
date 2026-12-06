package cn.cnpcstealth.hearing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Per-tick spatial index for active hearing NPCs. */
final class ListenerIndex {
    private static final double CELL = 32.0;
    private final List<Mob> all = new ArrayList<>();
    private final Map<Long, List<Mob>> cells = new HashMap<>();

    void add(Mob npc) {
        all.add(npc);
        cells.computeIfAbsent(key(cell(npc.getX()), cell(npc.getZ())), ignored -> new ArrayList<>()).add(npc);
    }

    boolean isEmpty() { return all.isEmpty(); }
    Iterable<Mob> all() { return all; }
    void retain(Map<UUID, ?> values) {
        Set<UUID> active = new java.util.HashSet<>();
        for (Mob npc : all) active.add(npc.getUUID());
        values.keySet().retainAll(active);
    }

    boolean anyWithin(double x, double y, double z, double radius) {
        if (all.size() <= 16) {
            double max = radius * radius;
            for (Mob npc : all) if (npc.distanceToSqr(x, y, z) <= max) return true;
            return false;
        }
        double max = radius * radius;
        for (int cx = cell(x - radius); cx <= cell(x + radius); cx++)
            for (int cz = cell(z - radius); cz <= cell(z + radius); cz++)
                for (Mob npc : cells.getOrDefault(key(cx, cz), Collections.emptyList()))
                    if (npc.distanceToSqr(x, y, z) <= max) return true;
        return false;
    }

    void forEachNear(Vec3 point, double radius, Consumer<Mob> action) {
        if (all.size() <= 16) { for (Mob npc : all) action.accept(npc); return; }
        for (int cx = cell(point.x - radius); cx <= cell(point.x + radius); cx++)
            for (int cz = cell(point.z - radius); cz <= cell(point.z + radius); cz++)
                for (Mob npc : cells.getOrDefault(key(cx, cz), Collections.emptyList()))
                    if (npc.distanceToSqr(point.x, point.y, point.z) <= radius * radius) action.accept(npc);
    }

    private static int cell(double value) { return (int) Math.floor(value / CELL); }
    private static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
}
