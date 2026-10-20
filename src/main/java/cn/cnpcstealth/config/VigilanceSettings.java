package cn.cnpcstealth.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;

/** Independent corpse-investigation settings. Durations use seconds, timers use server ticks. */
public final class VigilanceSettings {
    public static final double MAX_SECONDS = 86400;
    public final boolean enabled, callCompanions;
    public final SearchBehavior behavior;
    public final double multiplier, duration, cooldown;

    public VigilanceSettings(boolean enabled, SearchBehavior behavior, boolean callCompanions,
                             double multiplier, double duration, double cooldown) {
        this.enabled = enabled;
        this.behavior = behavior == null ? SearchBehavior.LOOK_AROUND : behavior;
        this.callCompanions = callCompanions;
        this.multiplier = finite(multiplier, 1, 1000, 2);
        this.duration = finite(duration, 0.05, MAX_SECONDS, 30);
        this.cooldown = finite(cooldown, 0, MAX_SECONDS, 60);
    }
    private static double finite(double value, double min, double max, double fallback) {
        return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
    }
    public static VigilanceSettings defaults() {
        return new VigilanceSettings(false, SearchBehavior.LOOK_AROUND, false, 2, 30, 60);
    }
    public boolean same(VigilanceSettings other) {
        return enabled == other.enabled && behavior == other.behavior && callCompanions == other.callCompanions
            && multiplier == other.multiplier && duration == other.duration && cooldown == other.cooldown;
    }
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Enabled", enabled); tag.putInt("Behavior", behavior.id);
        tag.putBoolean("CallCompanions", callCompanions); tag.putDouble("Multiplier", multiplier);
        tag.putDouble("Duration", duration); tag.putDouble("Cooldown", cooldown);
        return tag;
    }
    public static VigilanceSettings fromTag(CompoundTag tag) {
        return new VigilanceSettings(tag.getBoolean("Enabled"), SearchBehavior.fromId(tag.getInt("Behavior")),
            tag.getBoolean("CallCompanions"), tag.contains("Multiplier", 99) ? tag.getDouble("Multiplier") : 2,
            tag.contains("Duration", 99) ? tag.getDouble("Duration") : 30,
            tag.contains("Cooldown", 99) ? tag.getDouble("Cooldown") : 60);
    }
    public void toBytes(FriendlyByteBuf b) {
        b.writeBoolean(enabled).writeByte(behavior.id).writeBoolean(callCompanions)
            .writeDouble(multiplier).writeDouble(duration).writeDouble(cooldown);
    }
    public static VigilanceSettings fromBytes(FriendlyByteBuf b) {
        return new VigilanceSettings(b.readBoolean(), SearchBehavior.fromId(b.readUnsignedByte()), b.readBoolean(),
            b.readDouble(), b.readDouble(), b.readDouble());
    }
}
