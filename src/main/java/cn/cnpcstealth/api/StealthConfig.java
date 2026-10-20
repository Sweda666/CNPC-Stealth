package cn.cnpcstealth.api;

import cn.cnpcstealth.config.StealthSettings;
import net.minecraft.nbt.NBTTagCompound;

/** Detached settings draft. Commit with NpcStealth.setSettings to persist and synchronize. */
public final class StealthConfig {
    private final NBTTagCompound tag;

    public StealthConfig() { this(StealthSettings.defaults()); }
    StealthConfig(StealthSettings settings) { tag = settings.toTag(); }
    StealthSettings settings() { return StealthSettings.fromTag(tag); }
    public StealthConfig copy() { return new StealthConfig(settings()); }

    public boolean getEnabled() { return tag.getBoolean("Enabled"); }
    public boolean isEnabled() { return getEnabled(); }
    public StealthConfig setEnabled(boolean value) {
        tag.setBoolean("Enabled", value);
        return this;
    }

    public double getDistance() { return tag.getDouble("Distance"); }
    public boolean getIgnoreFriendlyPlayers() { return tag.getBoolean("IgnoreFriendlyPlayers"); }
    public boolean isIgnoreFriendlyPlayers() { return getIgnoreFriendlyPlayers(); }
    public StealthConfig setIgnoreFriendlyPlayers(boolean value) {
        tag.setBoolean("IgnoreFriendlyPlayers", value); return this;
    }
    public boolean getIgnoreNeutralPlayers() { return tag.getBoolean("IgnoreNeutralPlayers"); }
    public boolean isIgnoreNeutralPlayers() { return getIgnoreNeutralPlayers(); }
    public StealthConfig setIgnoreNeutralPlayers(boolean value) {
        tag.setBoolean("IgnoreNeutralPlayers", value); return this;
    }
    public StealthConfig setDistance(double value) {
        range(value, 1, 128, "Distance");
        tag.setDouble("Distance", value);
        return this;
    }

    public double getAngle() { return tag.getDouble("Angle"); }
    public StealthConfig setAngle(double value) {
        range(value, 1, 360, "Angle");
        tag.setDouble("Angle", value);
        return this;
    }

    public double getSpeed() { return tag.getDouble("Speed"); }
    public StealthConfig setSpeed(double value) {
        range(value, 1, 1000, "Speed");
        tag.setDouble("Speed", value);
        return this;
    }

    public int getSearchBehavior() { return tag.getInteger("SearchBehavior"); }
    public StealthConfig setSearchBehavior(int value) {
        range(value, 0, 3, "SearchBehavior");
        tag.setInteger("SearchBehavior", value);
        return this;
    }

    public boolean getCallCompanionsOnSearch() { return tag.getBoolean("CallCompanionsOnSearch"); }
    public boolean isCallCompanionsOnSearch() { return getCallCompanionsOnSearch(); }
    public StealthConfig setCallCompanionsOnSearch(boolean value) {
        tag.setBoolean("CallCompanionsOnSearch", value); return this;
    }
    public int getDetectedBehavior() { return tag.getInteger("DetectedBehavior"); }
    public StealthConfig setDetectedBehavior(int value) {
        range(value, 0, 1, "DetectedBehavior");
        tag.setInteger("DetectedBehavior", value); return this;
    }
    public double getCompanionCallRadius() { return tag.getDouble("CompanionCallRadius"); }
    public StealthConfig setCompanionCallRadius(double value) {
        range(value, 0, StealthSettings.MAX_COMPANION_CALL_RADIUS, "CompanionCallRadius");
        tag.setDouble("CompanionCallRadius", value); return this;
    }

    public boolean getVigilanceEnabled() { return settings().vigilance.enabled; }
    public boolean isVigilanceEnabled() { return getVigilanceEnabled(); }
    public StealthConfig setVigilanceEnabled(boolean value) {
        tag.getCompoundTag("Vigilance").setBoolean("Enabled", value); return this;
    }
    public int getVigilanceBehavior() { return settings().vigilance.behavior.id; }
    public StealthConfig setVigilanceBehavior(int value) {
        range(value, 0, 3, "VigilanceBehavior");
        tag.getCompoundTag("Vigilance").setInteger("Behavior", value); return this;
    }
    public boolean getVigilanceCallCompanions() { return settings().vigilance.callCompanions; }
    public boolean isVigilanceCallCompanions() { return getVigilanceCallCompanions(); }
    public StealthConfig setVigilanceCallCompanions(boolean value) {
        tag.getCompoundTag("Vigilance").setBoolean("CallCompanions", value); return this;
    }
    public double getVigilanceMultiplier() { return settings().vigilance.multiplier; }
    public StealthConfig setVigilanceMultiplier(double value) {
        range(value, 1, 1000, "VigilanceMultiplier");
        tag.getCompoundTag("Vigilance").setDouble("Multiplier", value); return this;
    }
    public double getVigilanceDuration() { return settings().vigilance.duration; }
    public StealthConfig setVigilanceDuration(double value) {
        range(value, 0.05, 86400, "VigilanceDuration");
        tag.getCompoundTag("Vigilance").setDouble("Duration", value); return this;
    }
    public double getVigilanceCooldown() { return settings().vigilance.cooldown; }
    public StealthConfig setVigilanceCooldown(double value) {
        range(value, 0, 86400, "VigilanceCooldown");
        tag.getCompoundTag("Vigilance").setDouble("Cooldown", value); return this;
    }

    public int getPreAlertBehavior() { return tag.getInteger("PreAlertBehavior"); }
    public StealthConfig setPreAlertBehavior(int value) {
        range(value, 0, 3, "PreAlertBehavior");
        tag.setInteger("PreAlertBehavior", value);
        return this;
    }

    public boolean getShowAwarenessIcon() { return tag.getBoolean("ShowAwarenessIcon"); }
    public boolean isShowAwarenessIcon() { return getShowAwarenessIcon(); }
    public StealthConfig setShowAwarenessIcon(boolean value) {
        tag.setBoolean("ShowAwarenessIcon", value);
        return this;
    }

    public int getIconSize() { return tag.getInteger("IconSize"); }
    public StealthConfig setIconSize(int value) {
        range(value, 8, 32, "IconSize");
        tag.setInteger("IconSize", value);
        return this;
    }

    public int getIconOffset() { return tag.getInteger("IconOffset"); }
    public StealthConfig setIconOffset(int value) {
        range(value, 0, 48, "IconOffset");
        tag.setInteger("IconOffset", value);
        return this;
    }

    public boolean getHideIconInCombat() { return tag.getBoolean("HideIconInCombat"); }
    public boolean isHideIconInCombat() { return getHideIconInCombat(); }
    public StealthConfig setHideIconInCombat(boolean value) {
        tag.setBoolean("HideIconInCombat", value);
        return this;
    }

    public int getAlertPoints() { return tag.getInteger("AlertPoints"); }
    public StealthConfig setAlertPoints(int value) {
        tag.setInteger("AlertPoints", value);
        return this;
    }

    public int getDetectedPoints() { return tag.getInteger("DetectedPoints"); }
    public StealthConfig setDetectedPoints(int value) {
        tag.setInteger("DetectedPoints", value);
        return this;
    }

    public double getStationaryMultiplier() { return tag.getDouble("StationaryMultiplier"); }
    public StealthConfig setStationaryMultiplier(double value) {
        range(value, 0, 1000, "StationaryMultiplier");
        tag.setDouble("StationaryMultiplier", value);
        return this;
    }

    public double getSneakingMultiplier() { return tag.getDouble("SneakingMultiplier"); }
    public StealthConfig setSneakingMultiplier(double value) {
        range(value, 0, 1000, "SneakingMultiplier");
        tag.setDouble("SneakingMultiplier", value);
        return this;
    }

    public double getWalkingMultiplier() { return tag.getDouble("WalkingMultiplier"); }
    public StealthConfig setWalkingMultiplier(double value) {
        range(value, 0, 1000, "WalkingMultiplier");
        tag.setDouble("WalkingMultiplier", value);
        return this;
    }

    public double getSprintingMultiplier() { return tag.getDouble("SprintingMultiplier"); }
    public StealthConfig setSprintingMultiplier(double value) {
        range(value, 0, 1000, "SprintingMultiplier");
        tag.setDouble("SprintingMultiplier", value);
        return this;
    }

    public String getStageLine(int slot) { checkSlot(slot); return tag.getString("Line" + slot); }
    public String getStageSound(int slot) { checkSlot(slot); return tag.getString("Sound" + slot); }
    public StealthConfig setStageLine(int slot, String text) {
        checkSlot(slot); tag.setString("Line" + slot, text(text));
        cn.cnpcstealth.config.DialogueSettings d=settings().dialogues;cn.cnpcstealth.config.DialogueSettings.Action a=cn.cnpcstealth.config.DialogueSettings.Action.values()[slot];
        tag.setTag("Dialogues",d.with(a,0,text,d.get(a,0).sound).toTag());return this;
    }
    public StealthConfig setStageSound(int slot, String sound) {
        checkSlot(slot); tag.setString("Sound" + slot, text(sound));
        cn.cnpcstealth.config.DialogueSettings d=settings().dialogues;cn.cnpcstealth.config.DialogueSettings.Action a=cn.cnpcstealth.config.DialogueSettings.Action.values()[slot];
        tag.setTag("Dialogues",d.with(a,0,d.get(a,0).text,sound).toTag());return this;
    }
    public String[] getStageLines() { return settings().stageLines.clone(); }
    public String[] getStageSounds() { return settings().stageSounds.clone(); }
    public StealthConfig setStageLines(String[] lines) {
        checkLines(lines);
        for (int slot = 0; slot < lines.length; slot++) setStageLine(slot, lines[slot]);
        return this;
    }
    public StealthConfig setStageSounds(String[] sounds) {
        checkLines(sounds);
        for (int slot = 0; slot < sounds.length; slot++) setStageSound(slot, sounds[slot]);
        return this;
    }
    private static void checkLines(String[] values) {
        if (values == null || values.length != StealthSettings.STAGE_LINE_COUNT)
            throw new IllegalArgumentException("Exactly five stage slots are required");
        for (String value : values) text(value);
    }
    private static void checkSlot(int slot) {
        if (slot < 0 || slot >= StealthSettings.STAGE_LINE_COUNT)
            throw new IllegalArgumentException("Stage line slot must be 0 through 4");
    }
    private static String text(String value) {
        if (value == null) return "";
        if (value.length() > 128) throw new IllegalArgumentException("Stage text and sound ids must be at most 128 characters");
        return value;
    }
    private static void range(double value, double min, double max, String name) {
        if (!Double.isFinite(value) || value < min || value > max)
            throw new IllegalArgumentException(name + " must be finite and between " + min + " and " + max);
    }
}
