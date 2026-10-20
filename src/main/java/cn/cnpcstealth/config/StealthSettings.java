package cn.cnpcstealth.config;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

public final class StealthSettings {
    public static final String KEY = "CNPCStealth";
    public static final int DEFAULT_ALERT_POINTS = 35, DEFAULT_DETECTED_POINTS = 100;
    public static final double DEFAULT_STATIONARY_MULTIPLIER = 0.15;
    public static final double DEFAULT_SNEAKING_MULTIPLIER = 0.35;
    public static final double DEFAULT_WALKING_MULTIPLIER = 1.0;
    public static final double DEFAULT_SPRINTING_MULTIPLIER = 40.0;
    public static final double DEFAULT_COMPANION_CALL_RADIUS = 16.0, MAX_COMPANION_CALL_RADIUS = 128.0;
    public static final int STAGE_LINE_COUNT = 5;
    public final boolean enabled;
    public final boolean ignoreFriendlyPlayers, ignoreNeutralPlayers;
    public final double distance, angle, speed;
    public final double stationaryMultiplier, sneakingMultiplier, walkingMultiplier, sprintingMultiplier;
    public final SearchBehavior searchBehavior;
    public final boolean callCompanionsOnSearch;
    public final DetectedBehavior detectedBehavior;
    public final double companionCallRadius;
    public final VigilanceSettings vigilance;
    public final boolean showAwarenessIcon;
    public final PreAlertBehavior preAlertBehavior;
    public static final int DEFAULT_ICON_SIZE = 16, DEFAULT_ICON_OFFSET = 12;
    public final int iconSize, iconOffset;
    public final boolean hideIconInCombat;
    public final int alertPoints, detectedPoints;
    public final String[] stageLines, stageSounds;
    public final HearingSettings hearing;
    public final DialogueSettings dialogues;

    public StealthSettings(boolean enabled, double distance, double angle, double speed) {
        this(enabled, distance, angle, speed, SearchBehavior.LOOK_AROUND);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed, SearchBehavior searchBehavior) {
        this(enabled, distance, angle, speed, searchBehavior, true);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, PreAlertBehavior.NONE);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            DEFAULT_ICON_SIZE, DEFAULT_ICON_OFFSET, true);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            iconSize, iconOffset, hideIconInCombat, DEFAULT_ALERT_POINTS, DEFAULT_DETECTED_POINTS,
            new String[STAGE_LINE_COUNT], new String[STAGE_LINE_COUNT]);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            iconSize, iconOffset, hideIconInCombat, alertPoints, detectedPoints, stageLines, stageSounds,
            DEFAULT_STATIONARY_MULTIPLIER, DEFAULT_SNEAKING_MULTIPLIER,
            DEFAULT_WALKING_MULTIPLIER, DEFAULT_SPRINTING_MULTIPLIER);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds,
                           double stationaryMultiplier, double sneakingMultiplier,
                           double walkingMultiplier, double sprintingMultiplier) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            iconSize, iconOffset, hideIconInCombat, alertPoints, detectedPoints, stageLines, stageSounds,
            stationaryMultiplier, sneakingMultiplier, walkingMultiplier, sprintingMultiplier,
            false, DetectedBehavior.NONE);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds,
                           double stationaryMultiplier, double sneakingMultiplier,
                           double walkingMultiplier, double sprintingMultiplier,
                           boolean callCompanionsOnSearch, DetectedBehavior detectedBehavior) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            iconSize, iconOffset, hideIconInCombat, alertPoints, detectedPoints, stageLines, stageSounds,
            stationaryMultiplier, sneakingMultiplier, walkingMultiplier, sprintingMultiplier,
            callCompanionsOnSearch, detectedBehavior, DEFAULT_COMPANION_CALL_RADIUS);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds,
                           double stationaryMultiplier, double sneakingMultiplier,
                           double walkingMultiplier, double sprintingMultiplier,
                           boolean callCompanionsOnSearch, DetectedBehavior detectedBehavior, double companionCallRadius) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            iconSize, iconOffset, hideIconInCombat, alertPoints, detectedPoints, stageLines, stageSounds,
            stationaryMultiplier, sneakingMultiplier, walkingMultiplier, sprintingMultiplier,
            callCompanionsOnSearch, detectedBehavior, companionCallRadius, VigilanceSettings.defaults());
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds,
                           double stationaryMultiplier, double sneakingMultiplier,
                           double walkingMultiplier, double sprintingMultiplier,
                           boolean callCompanionsOnSearch, DetectedBehavior detectedBehavior, double companionCallRadius,
                           VigilanceSettings vigilance) {
        this(enabled,distance,angle,speed,searchBehavior,showAwarenessIcon,preAlertBehavior,iconSize,iconOffset,hideIconInCombat,alertPoints,detectedPoints,stageLines,stageSounds,stationaryMultiplier,sneakingMultiplier,walkingMultiplier,sprintingMultiplier,callCompanionsOnSearch,detectedBehavior,companionCallRadius,vigilance,HearingSettings.defaults(),null);
    }
    public StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds,
                           double stationaryMultiplier, double sneakingMultiplier,
                           double walkingMultiplier, double sprintingMultiplier,
                           boolean callCompanionsOnSearch, DetectedBehavior detectedBehavior, double companionCallRadius,
                           VigilanceSettings vigilance, HearingSettings hearing, DialogueSettings dialogues) {
        this(enabled, distance, angle, speed, searchBehavior, showAwarenessIcon, preAlertBehavior,
            iconSize, iconOffset, hideIconInCombat, alertPoints, detectedPoints, stageLines, stageSounds,
            stationaryMultiplier, sneakingMultiplier, walkingMultiplier, sprintingMultiplier,
            callCompanionsOnSearch, detectedBehavior, companionCallRadius, vigilance, hearing, dialogues, false, false);
    }
    private StealthSettings(boolean enabled, double distance, double angle, double speed,
                           SearchBehavior searchBehavior, boolean showAwarenessIcon, PreAlertBehavior preAlertBehavior,
                           int iconSize, int iconOffset, boolean hideIconInCombat,
                           int alertPoints, int detectedPoints, String[] stageLines, String[] stageSounds,
                           double stationaryMultiplier, double sneakingMultiplier,
                           double walkingMultiplier, double sprintingMultiplier,
                           boolean callCompanionsOnSearch, DetectedBehavior detectedBehavior, double companionCallRadius,
                           VigilanceSettings vigilance, HearingSettings hearing, DialogueSettings dialogues,
                           boolean ignoreFriendlyPlayers, boolean ignoreNeutralPlayers) {
        this.enabled = enabled;
        this.ignoreFriendlyPlayers = ignoreFriendlyPlayers;
        this.ignoreNeutralPlayers = ignoreNeutralPlayers;
        this.distance = clamp(distance, 1, 128, 16);
        this.angle = clamp(angle, 1, 360, 90);
        this.speed = clamp(speed, 1, 1000, 25);
        this.stationaryMultiplier = clamp(stationaryMultiplier, 0, 1000, DEFAULT_STATIONARY_MULTIPLIER);
        this.sneakingMultiplier = clamp(sneakingMultiplier, 0, 1000, DEFAULT_SNEAKING_MULTIPLIER);
        this.walkingMultiplier = clamp(walkingMultiplier, 0, 1000, DEFAULT_WALKING_MULTIPLIER);
        this.sprintingMultiplier = clamp(sprintingMultiplier, 0, 1000, DEFAULT_SPRINTING_MULTIPLIER);
        this.searchBehavior = searchBehavior == null ? SearchBehavior.LOOK_AROUND : searchBehavior;
        this.callCompanionsOnSearch = callCompanionsOnSearch;
        this.detectedBehavior = detectedBehavior == null ? DetectedBehavior.NONE : detectedBehavior;
        this.companionCallRadius = clamp(companionCallRadius, 0, MAX_COMPANION_CALL_RADIUS, DEFAULT_COMPANION_CALL_RADIUS);
        this.vigilance = vigilance == null ? VigilanceSettings.defaults() : vigilance;
        this.showAwarenessIcon = showAwarenessIcon;
        this.preAlertBehavior = preAlertBehavior == null ? PreAlertBehavior.NONE : preAlertBehavior;
        this.iconSize = Math.max(8, Math.min(32, iconSize));
        this.iconOffset = Math.max(0, Math.min(48, iconOffset));
        this.hideIconInCombat = hideIconInCombat;
        this.detectedPoints = detectedPoints;
        this.alertPoints = alertPoints;
        this.hearing = hearing == null ? HearingSettings.defaults() : hearing;
        this.dialogues = dialogues == null ? DialogueSettings.migrate(normalizeLines(stageLines),normalizeLines(stageSounds)) : dialogues;
        this.stageLines = normalizeLines(stageLines);
        this.stageSounds = normalizeLines(stageSounds);
    }
    private static String[] normalizeLines(String[] values) {
        String[] result = new String[STAGE_LINE_COUNT];
        for (int i = 0; i < result.length; i++) {
            String value = values != null && i < values.length && values[i] != null ? values[i] : "";
            result[i] = value.length() > 128 ? value.substring(0, 128) : value;
        }
        return result;
    }
    private static double clamp(double v, double min, double max, double fallback) {
        return Double.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }
    public static StealthSettings defaults() { return new StealthSettings(false, 16, 90, 25); }
    public boolean sameAiSettings(StealthSettings other) {
        return enabled == other.enabled && distance == other.distance && angle == other.angle
            && ignoreFriendlyPlayers == other.ignoreFriendlyPlayers && ignoreNeutralPlayers == other.ignoreNeutralPlayers
            && speed == other.speed && searchBehavior == other.searchBehavior && preAlertBehavior == other.preAlertBehavior
            && callCompanionsOnSearch == other.callCompanionsOnSearch && detectedBehavior == other.detectedBehavior
            && companionCallRadius == other.companionCallRadius
            && vigilance.same(other.vigilance) && hearing.sameAiSettings(other.hearing)
            && alertPoints == other.alertPoints && detectedPoints == other.detectedPoints
            && stationaryMultiplier == other.stationaryMultiplier && sneakingMultiplier == other.sneakingMultiplier
            && walkingMultiplier == other.walkingMultiplier && sprintingMultiplier == other.sprintingMultiplier;
    }
    public static StealthSettings read(Entity npc) {
        if (!npc.getEntityData().hasKey(KEY, 10)) return defaults();
        return fromTag(npc.getEntityData().getCompoundTag(KEY));
    }
    public static StealthSettings fromTag(NBTTagCompound tag) {
        return new StealthSettings(tag.getBoolean("Enabled"), tag.getDouble("Distance"),
            tag.getDouble("Angle"), tag.getDouble("Speed"), SearchBehavior.fromId(tag.getInteger("SearchBehavior")),
            !tag.hasKey("ShowAwarenessIcon", 1) || tag.getBoolean("ShowAwarenessIcon"),
            PreAlertBehavior.fromId(tag.getInteger("PreAlertBehavior")),
            tag.hasKey("IconSize", 3) ? tag.getInteger("IconSize") : DEFAULT_ICON_SIZE,
            tag.hasKey("IconOffset", 3) ? tag.getInteger("IconOffset") : DEFAULT_ICON_OFFSET,
            !tag.hasKey("HideIconInCombat", 1) || tag.getBoolean("HideIconInCombat"),
            tag.hasKey("AlertPoints", 3) ? tag.getInteger("AlertPoints") : DEFAULT_ALERT_POINTS,
            tag.hasKey("DetectedPoints", 3) ? tag.getInteger("DetectedPoints") : DEFAULT_DETECTED_POINTS,
            readLines(tag, "Line"), readLines(tag, "Sound"),
            tag.hasKey("StationaryMultiplier", 6) ? tag.getDouble("StationaryMultiplier") : DEFAULT_STATIONARY_MULTIPLIER,
            tag.hasKey("SneakingMultiplier", 6) ? tag.getDouble("SneakingMultiplier") : DEFAULT_SNEAKING_MULTIPLIER,
            tag.hasKey("WalkingMultiplier", 6) ? tag.getDouble("WalkingMultiplier") : DEFAULT_WALKING_MULTIPLIER,
            tag.hasKey("SprintingMultiplier", 6) ? tag.getDouble("SprintingMultiplier") : DEFAULT_SPRINTING_MULTIPLIER,
            tag.getBoolean("CallCompanionsOnSearch"), DetectedBehavior.fromId(tag.getInteger("DetectedBehavior")),
            tag.hasKey("CompanionCallRadius", 99) ? tag.getDouble("CompanionCallRadius") : DEFAULT_COMPANION_CALL_RADIUS,
            VigilanceSettings.fromTag(tag.getCompoundTag("Vigilance")),
            new HearingSettings(tag.getCompoundTag("Hearing")),
            tag.hasKey("Dialogues",10) ? new DialogueSettings(tag.getCompoundTag("Dialogues")) : null,
            tag.getBoolean("IgnoreFriendlyPlayers"), tag.getBoolean("IgnoreNeutralPlayers"));
    }
    private static String[] readLines(NBTTagCompound tag, String prefix) {
        String[] values = new String[STAGE_LINE_COUNT];
        for (int i = 0; i < values.length; i++) values[i] = tag.getString(prefix + i);
        return values;
    }
    public void write(Entity npc) {
        npc.getEntityData().setTag(KEY, toTag());
    }
    public NBTTagCompound toTag() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Enabled", enabled);
        tag.setBoolean("IgnoreFriendlyPlayers", ignoreFriendlyPlayers);
        tag.setBoolean("IgnoreNeutralPlayers", ignoreNeutralPlayers);
        tag.setDouble("Distance", distance);
        tag.setDouble("Angle", angle);
        tag.setDouble("Speed", speed);
        tag.setInteger("SearchBehavior", searchBehavior.id);
        tag.setBoolean("CallCompanionsOnSearch", callCompanionsOnSearch);
        tag.setInteger("DetectedBehavior", detectedBehavior.id);
        tag.setDouble("CompanionCallRadius", companionCallRadius);
        tag.setTag("Vigilance", vigilance.toTag());
        tag.setBoolean("ShowAwarenessIcon", showAwarenessIcon);
        tag.setInteger("PreAlertBehavior", preAlertBehavior.id);
        tag.setInteger("IconSize", iconSize);
        tag.setInteger("IconOffset", iconOffset);
        tag.setBoolean("HideIconInCombat", hideIconInCombat);
        tag.setInteger("AlertPoints", alertPoints);
        tag.setInteger("DetectedPoints", detectedPoints);
        tag.setDouble("StationaryMultiplier", stationaryMultiplier);
        tag.setDouble("SneakingMultiplier", sneakingMultiplier);
        tag.setDouble("WalkingMultiplier", walkingMultiplier);
        tag.setDouble("SprintingMultiplier", sprintingMultiplier);
        for (int i = 0; i < STAGE_LINE_COUNT; i++) {
            tag.setString("Line" + i, stageLines[i]);
            tag.setString("Sound" + i, stageSounds[i]);
        }
        tag.setTag("Hearing", hearing.toTag());
        tag.setTag("Dialogues", dialogues.toTag());
        return tag;
    }
    public StealthSettings withExtras(HearingSettings hearing, DialogueSettings dialogues) {
        NBTTagCompound tag=toTag(); tag.setTag("Hearing",hearing.toTag()); tag.setTag("Dialogues",dialogues.toTag()); return fromTag(tag);
    }
    public StealthSettings withPlayerFilters(boolean friendly, boolean neutral) {
        NBTTagCompound tag = toTag();
        tag.setBoolean("IgnoreFriendlyPlayers", friendly); tag.setBoolean("IgnoreNeutralPlayers", neutral);
        return fromTag(tag);
    }
}
