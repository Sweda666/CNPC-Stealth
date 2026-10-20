package cn.cnpcstealth.config;

import java.util.*;
import net.minecraft.sounds.SoundEvent;

/** Exact event snapshots; categories here only help browse and build presets. */
public enum SoundFilterPreset {
    THROWN("thrown"), IDLE("idle"), ENVIRONMENT("environment"), DOORS("doors"), BLOCKS("blocks");
    public static final String THROWN_CLUE = "cnpcstealth:thrown_item_launch";
    public final String id;
    SoundFilterPreset(String id) { this.id = id; }
    public static SoundFilterPreset of(String id) {
        for (SoundFilterPreset preset : values()) if (preset.id.equals(id)) return preset;
        throw new IllegalArgumentException("Unknown sound filter preset: " + id);
    }
    public boolean matches(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        switch (this) {
            case THROWN: return thrownEvents().contains(id);
            case IDLE: return path.startsWith("entity.") && (path.endsWith(".ambient") || path.contains(".ambient."));
            case ENVIRONMENT: return path.startsWith("ambient.") || path.startsWith("weather.")
                || path.equals("entity.lightning.thunder") || path.equals("entity.lightning.impact");
            case DOORS: return path.contains("door") || path.contains("gate") || path.contains("chest")
                || path.contains("shulker_box") || id.equals("cnpcstealth:container") || isDoorWorldEvent(id);
            case BLOCKS: return path.startsWith("block.") && (path.endsWith(".break") || path.endsWith(".place"))
                || id.equals("cnpcstealth:block_break") || id.equals("cnpcstealth:block_place") || id.equals("minecraft:world_event_2001");
            default: return false;
        }
    }
    public static Set<String> thrownEvents() {
        return new LinkedHashSet<>(Arrays.asList("minecraft:entity.egg.throw", "minecraft:entity.snowball.throw",
            "minecraft:entity.enderpearl.throw", "minecraft:entity.experience_bottle.throw",
            "minecraft:entity.splash_potion.throw", "minecraft:entity.lingering_potion.throw", THROWN_CLUE));
    }
    public static boolean isDoorWorldEvent(String id) {
        return Arrays.asList(1005,1006,1007,1008,1011,1012,1013,1014,1036,1037).stream()
            .anyMatch(n -> id.equals("minecraft:world_event_" + n));
    }
    public static Set<String> candidates() {
        Set<String> ids = new TreeSet<>();
        net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getKeys().forEach(id -> ids.add(id.toString()));
        ids.addAll(thrownEvents());
        for (String path : new String[]{"block_break","block_place","door","container","hurt","melee","death",
                "landing","impact","projectile_launch","swim"}) ids.add("cnpcstealth:" + path);
        for (int id : new int[]{1000,1001,1002,1003,1004,1005,1006,1007,1008,1009,1010,1011,1012,1013,1014,
                1015,1016,1017,1018,1019,1020,1021,1022,1023,1024,1025,1026,1027,1028,1029,1030,1031,1032,1033,
                1034,1035,1036,1037,2001}) ids.add("minecraft:world_event_" + id);
        return ids;
    }
    public Set<String> events(Iterable<String> candidates) {
        Set<String> result = new LinkedHashSet<>();
        if (this == THROWN) result.addAll(thrownEvents());
        for (String id : candidates) if (matches(id)) result.add(id);
        return result;
    }
}
