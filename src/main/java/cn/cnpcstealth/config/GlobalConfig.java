package cn.cnpcstealth.config;

import java.io.File;
import java.util.*;
import net.minecraftforge.common.config.Configuration;
import org.apache.logging.log4j.LogManager;

/** File-only global configuration; perception runs on the server, debug display on each client. */
public final class GlobalConfig {
    private static volatile VisionRules vision = VisionRules.defaults();
    private static volatile HearingRules hearing = HearingRules.defaults();
    private static volatile boolean visionDebug = true;
    public static HearingRules hearing() { return hearing; }
    public static boolean visionDebugEnabled() { return visionDebug; }
    public static boolean hearingDebugEnabled() { return hearing.number(HearingSettings.Option.Debug) != 0; }
    private GlobalConfig() { }
    public static VisionRules vision() { return vision; }
    public static void load(File file) {
        vision = read(file);
        Configuration c = new Configuration(file); c.load();
        visionDebug = c.get("debug", "vision", true,
            "Show vision cones for all stealth NPCs while F3 is open. Client-wide display setting; "
            + "does not change NPC perception. Restart the client after editing.")
            .setRequiresMcRestart(true).getBoolean();
        hearing = new HearingRules(c);
        if (c.hasChanged()) c.save();
    }

    public static VisionRules read(File file) {
        Configuration config = new Configuration(file);
        config.load();
        boolean enabled = config.get("vision", "enabled", true,
            "Use global transparent-block sight rules for stealth AI. False restores vanilla block occlusion. "
            + "Applies to every stealth NPC, player vision, corpse evidence and visual tracking. Restart required.")
            .setRequiresMcRestart(true).getBoolean();
        String[] transparent = config.get("vision", "transparentBlocks", VisionRules.DEFAULT_TRANSPARENT_BLOCKS,
            "Sight passes through these blocks completely. One exact namespace:block_name per line; all block states "
            + "are included. Add mod block IDs here. Removing an entry restores its normal shape-based occlusion.")
            .setRequiresMcRestart(true).getStringList();
        String[] blocking = config.get("vision", "blockingBlocks", new String[0],
            "Highest priority: these blocks block sight throughout their whole grid cell, including plants or liquids. "
            + "Overrides transparentBlocks. Empty by default. Lists are ignored when enabled=false.")
            .setRequiresMcRestart(true).getStringList();
        if (config.hasChanged()) config.save();
        return new VisionRules(enabled, validEntries(transparent, "transparentBlocks"), validEntries(blocking, "blockingBlocks"));
    }
    private static List<String> validEntries(String[] values, String property) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (VisionRules.validId(value)) result.add(value.trim());
            else LogManager.getLogger("CNPCStealth").warn("Ignoring invalid vision.{} entry '{}'; use namespace:block_name", property, value);
        }
        return result;
    }
}
