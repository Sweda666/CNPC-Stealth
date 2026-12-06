package cn.cnpcstealth.hearing;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/** Spatial index of living entities used to synthesize movement sounds. */
final class MotionIndex {
    private static final double CELL = 32.0;
    private final Map<Long, Set<Entity>> cells = new HashMap<>();
    private final Map<UUID, Long> entityCells = new HashMap<>();

    void update(Entity entity) {
        if (entity == null || entity.isRemoved()) return;
        long next = key(cell(entity.getX()), cell(entity.getZ()));
        Long previous = entityCells.put(entity.getUUID(), next);
        if (previous == null || previous.longValue() != next) {
            if (previous != null) removeFromCell(previous, entity);
            cells.computeIfAbsent(next, ignored -> new HashSet<>()).add(entity);
        }
    }

    void remove(Entity entity) {
        Long previous = entityCells.remove(entity.getUUID());
        if (previous != null) removeFromCell(previous, entity);
    }

    void clear() {
        cells.clear();
        entityCells.clear();
    }

    void forEachNear(ListenerIndex listeners, double radius, Consumer<Entity> action) {
        int cellsAway = (int)Math.ceil(radius / CELL);
        Set<Long> visitedCells = new HashSet<>();
        Set<UUID> visitedEntities = new HashSet<>();
        for (Mob listener : listeners.all()) {
            int centerX = cell(listener.getX()), centerZ = cell(listener.getZ());
            for (int x = centerX - cellsAway; x <= centerX + cellsAway; x++) {
                for (int z = centerZ - cellsAway; z <= centerZ + cellsAway; z++) {
                    long cell = key(x, z);
                    if (!visitedCells.add(cell)) continue;
                    Set<Entity> entities = cells.get(cell);
                    if (entities == null) continue;
                    for (Entity entity : entities) {
                        if (visitedEntities.add(entity.getUUID())
                            && entity.isAlive() && listeners.anyWithin(entity.getX(), entity.getY(), entity.getZ(), radius))
                            action.accept(entity);
                    }
                }
            }
        }
    }

    private void removeFromCell(long key, Entity entity) {
        Set<Entity> entities = cells.get(key);
        if (entities != null) {
            entities.remove(entity);
            if (entities.isEmpty()) cells.remove(key);
        }
    }

    private static int cell(double value) { return (int)Math.floor(value / CELL); }
    private static long key(int x, int z) { return ((long)x << 32) ^ (z & 0xffffffffL); }
}
