package cn.cnpcstealth.ai;

import cn.cnpcstealth.config.VigilanceSettings;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.math.Vec3d;

/** One observer's independent corpse timers; never assigns evidence to a player. */
public final class Vigilance {
    private final Map<UUID, Long> readyAt = new HashMap<>();
    private long clock, expires;
    private UUID corpse;
    private Vec3d position;

    public boolean active() { return expires > clock; }
    public double remainingSeconds() { return Math.max(0, expires - clock) / 20.0; }
    public UUID corpse() { return corpse; }
    public Vec3d position() { return position; }
    public boolean ready(UUID id) { return !readyAt.containsKey(id); }
    public void tick() {
        clock++;
        readyAt.values().removeIf(deadline -> deadline <= clock);
    }
    public boolean trigger(UUID id, Vec3d point, VigilanceSettings settings) {
        if (!ready(id)) return false;
        long duration = (long) Math.ceil(settings.duration * 20);
        long cooldown = (long) Math.ceil(settings.cooldown * 20);
        // A body never refreshes its own still-running duration, even with cooldown zero.
        readyAt.put(id, clock + Math.max(duration, cooldown));
        expires = Math.max(expires, clock + duration);
        corpse = id; position = point;
        return true;
    }
    public void clear() { readyAt.clear(); clock = 0; expires = 0; corpse = null; position = null; }
}
