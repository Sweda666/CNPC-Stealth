package cn.cnpcstealth.config;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;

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
    public NBTTagCompound toTag() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Enabled", enabled); tag.setInteger("Behavior", behavior.id);
        tag.setBoolean("CallCompanions", callCompanions); tag.setDouble("Multiplier", multiplier);
        tag.setDouble("Duration", duration); tag.setDouble("Cooldown", cooldown);
        return tag;
    }
    public static VigilanceSettings fromTag(NBTTagCompound tag) {
        return new VigilanceSettings(tag.getBoolean("Enabled"), SearchBehavior.fromId(tag.getInteger("Behavior")),
            tag.getBoolean("CallCompanions"), tag.hasKey("Multiplier", 99) ? tag.getDouble("Multiplier") : 2,
            tag.hasKey("Duration", 99) ? tag.getDouble("Duration") : 30,
            tag.hasKey("Cooldown", 99) ? tag.getDouble("Cooldown") : 60);
    }
    public void toBytes(ByteBuf b) {
        b.writeBoolean(enabled).writeByte(behavior.id).writeBoolean(callCompanions)
            .writeDouble(multiplier).writeDouble(duration).writeDouble(cooldown);
    }
    public static VigilanceSettings fromBytes(ByteBuf b) {
        return new VigilanceSettings(b.readBoolean(), SearchBehavior.fromId(b.readUnsignedByte()), b.readBoolean(),
            b.readDouble(), b.readDouble(), b.readDouble());
    }
}
