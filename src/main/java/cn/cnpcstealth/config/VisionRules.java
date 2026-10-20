package cn.cnpcstealth.config;

import java.util.*;
import net.minecraft.util.ResourceLocation;

/** Server-wide immutable block policy. Explicit blockers take precedence over transparent blocks. */
public final class VisionRules {
    public static final String[] DEFAULT_TRANSPARENT_BLOCKS = {
        "minecraft:glass", "minecraft:stained_glass", "minecraft:glass_pane", "minecraft:stained_glass_pane",
        "minecraft:fence", "minecraft:spruce_fence", "minecraft:birch_fence", "minecraft:jungle_fence",
        "minecraft:acacia_fence", "minecraft:dark_oak_fence", "minecraft:nether_brick_fence",
        "minecraft:fence_gate", "minecraft:spruce_fence_gate", "minecraft:birch_fence_gate",
        "minecraft:jungle_fence_gate", "minecraft:acacia_fence_gate", "minecraft:dark_oak_fence_gate",
        "minecraft:iron_bars", "minecraft:water", "minecraft:flowing_water", "minecraft:tallgrass",
        "minecraft:yellow_flower", "minecraft:red_flower", "minecraft:double_plant", "minecraft:deadbush",
        "minecraft:sapling", "minecraft:reeds", "minecraft:vine", "minecraft:waterlily",
        "minecraft:brown_mushroom", "minecraft:red_mushroom"
    };
    public final boolean enabled;
    private final Set<ResourceLocation> transparentBlocks, blockingBlocks;

    public VisionRules(boolean enabled, Collection<String> transparent, Collection<String> blocking) {
        this.enabled = enabled;
        transparentBlocks = parse(transparent);
        blockingBlocks = parse(blocking);
    }
    public static VisionRules defaults() {
        return new VisionRules(true, Arrays.asList(DEFAULT_TRANSPARENT_BLOCKS), Collections.emptyList());
    }
    public static boolean validId(String value) {
        return value != null && value.trim().matches("[a-z0-9_.-]+:[a-z0-9/._-]+");
    }
    private static Set<ResourceLocation> parse(Collection<String> entries) {
        Set<ResourceLocation> result = new HashSet<>();
        for (String value : entries) {
            if (!validId(value)) throw new IllegalArgumentException("Use a block registry id: namespace:block_name: " + value);
            result.add(new ResourceLocation(value.trim()));
        }
        return Collections.unmodifiableSet(result);
    }
    public boolean blocks(ResourceLocation id) { return enabled && blockingBlocks.contains(id); }
    public boolean passes(ResourceLocation id) { return enabled && transparentBlocks.contains(id) && !blockingBlocks.contains(id); }
}
