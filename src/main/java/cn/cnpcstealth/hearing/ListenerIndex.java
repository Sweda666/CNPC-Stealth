package cn.cnpcstealth.hearing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.math.Vec3d;

/** Rebuilt once per world tick. Buckets restrict motion and sound recipient queries. */
final class ListenerIndex {
    private final List<EntityLiving> all = new ArrayList<>();
    private final Map<Long, List<EntityLiving>> cells = new HashMap<>();
    void add(EntityLiving npc) {
        all.add(npc);
        cells.computeIfAbsent(key(cell(npc.posX), cell(npc.posZ)), k -> new ArrayList<>()).add(npc);
    }
    private static int cell(double value) { return (int) Math.floor(value / 32); }
    private static long key(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
    boolean anyWithin(double x, double y, double z, double radius) {
        if (all.size() <= 16) {
            for (EntityLiving npc : all) if (npc.getDistanceSq(x,y,z) <= radius*radius) return true;
            return false;
        }
        for (int cx=cell(x-radius);cx<=cell(x+radius);cx++) for (int cz=cell(z-radius);cz<=cell(z+radius);cz++) {
            for (EntityLiving npc : cells.getOrDefault(key(cx,cz), Collections.emptyList()))
                if (npc.getDistanceSq(x,y,z)<=radius*radius) return true;
        }
        return false;
    }
    void forEachNear(Vec3d point, double radius, Consumer<EntityLiving> action) {
        // The caller checks the distance to each NPC's actual ear position.
        if (all.size() <= 16) { for (EntityLiving npc : all) action.accept(npc); return; }
        for (int cx=cell(point.x-radius);cx<=cell(point.x+radius);cx++)
            for (int cz=cell(point.z-radius);cz<=cell(point.z+radius);cz++) {
                for (EntityLiving npc : cells.getOrDefault(key(cx,cz),Collections.emptyList())) action.accept(npc);
            }
    }
}
