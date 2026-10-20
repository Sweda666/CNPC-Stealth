package cn.cnpcstealth.hearing;

import cn.cnpcstealth.config.HearingSettings;
import net.minecraft.world.entity.Entity;
import static cn.cnpcstealth.config.HearingSettings.Option.*;

/** Movement is captured when a sound is emitted, never when its queue is drained. */
public enum MovementState {
    UNKNOWN, STATIONARY, SNEAKING, WALKING, SPRINTING;

    public static MovementState of(boolean moving, boolean sneaking, boolean sprinting) {
        return !moving ? STATIONARY : sneaking ? SNEAKING : sprinting ? SPRINTING : WALKING;
    }

    public static MovementState capture(Entity source) {
        if (source == null) return UNKNOWN;
        double dx = source.getX() - source.xOld, dz = source.getZ() - source.zOld;
        return of(dx * dx + dz * dz > 0.0001, source.isCrouching(), source.isSprinting());
    }

    public static boolean isFootstep(String category) {
        return "step".equals(category) || "sprint".equals(category);
    }

    public double multiplier(HearingSettings settings, String category) {
        if (!isFootstep(category)) return 1;
        switch (this) {
            case STATIONARY: return settings.number(StationaryMultiplier);
            case SNEAKING: return settings.number(SneakingMultiplier);
            case SPRINTING: return settings.number(SprintingMultiplier);
            case WALKING: return settings.number(WalkingMultiplier);
            default: return settings.number("sprint".equals(category) ? SprintingMultiplier : WalkingMultiplier);
        }
    }
}
