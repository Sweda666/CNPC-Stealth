package cn.cnpcstealth.hearing;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Only attribute a broadcast when exactly one living actor occupies its feet position. */
final class FootstepSources {
    private FootstepSources() { }

    static final class Match {
        final Entity source;
        final boolean ambiguous;
        Match(Entity source, boolean ambiguous) { this.source = source; this.ambiguous = ambiguous; }
    }

    static Match resolve(Vec3 position, Iterable<? extends Entity> entities) {
        Entity result = null;
        for (Entity entity : entities) {
            if (!(entity instanceof LivingEntity) || !entity.isAlive()
                || entity.isPassenger() || entity.isInWater()) continue;
            double dx = entity.getX() - position.x, dz = entity.getZ() - position.z;
            if (dx * dx + dz * dz > 0.25 || Math.abs(entity.getY() - position.y) > 0.75) continue;
            if (result != null) return new Match(null, true);
            result = entity;
        }
        return new Match(result, false);
    }
}
