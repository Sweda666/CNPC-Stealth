package cn.cnpcstealth.hearing;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.Vec3d;

/** Only attribute a broadcast when exactly one living actor occupies its feet position. */
final class FootstepSources {
    private FootstepSources() { }

    static final class Match {
        final Entity source;
        final boolean ambiguous;
        Match(Entity source, boolean ambiguous) { this.source = source; this.ambiguous = ambiguous; }
    }

    static Match resolve(Vec3d position, Iterable<? extends Entity> entities) {
        Entity result = null;
        for (Entity entity : entities) {
            if (!(entity instanceof EntityLivingBase) || !entity.isEntityAlive()
                || entity.isRiding() || entity.isInWater()) continue;
            double dx = entity.posX - position.x, dz = entity.posZ - position.z;
            if (dx * dx + dz * dz > 0.25 || Math.abs(entity.posY - position.y) > 0.75) continue;
            if (result != null) return new Match(null, true);
            result = entity;
        }
        return new Match(result, false);
    }
}
