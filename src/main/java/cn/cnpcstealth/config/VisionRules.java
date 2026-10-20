package cn.cnpcstealth.config;

import java.util.*;
import net.minecraft.resources.ResourceLocation;

/** Server-wide immutable block policy. Explicit blockers take precedence over transparent blocks. */
public final class VisionRules {
    public static final String[] DEFAULT_TRANSPARENT_BLOCKS = {
        "minecraft:glass",
        "minecraft:glass_pane",
        "minecraft:iron_bars",
        "minecraft:water",
        "minecraft:grass",
        "minecraft:tall_grass",
        "minecraft:fern",
        "minecraft:large_fern",
        "minecraft:dead_bush",
        "minecraft:vine",
        "minecraft:lily_pad",
        "minecraft:sugar_cane",
        "minecraft:bamboo",
        "minecraft:bamboo_sapling",
        "minecraft:brown_mushroom",
        "minecraft:red_mushroom",
        "minecraft:dandelion",
        "minecraft:poppy",
        "minecraft:blue_orchid",
        "minecraft:allium",
        "minecraft:azure_bluet",
        "minecraft:red_tulip",
        "minecraft:orange_tulip",
        "minecraft:white_tulip",
        "minecraft:pink_tulip",
        "minecraft:oxeye_daisy",
        "minecraft:cornflower",
        "minecraft:lily_of_the_valley",
        "minecraft:wither_rose",
        "minecraft:sunflower",
        "minecraft:lilac",
        "minecraft:rose_bush",
        "minecraft:peony",
        "minecraft:nether_brick_fence",
        "minecraft:oak_sapling",
        "minecraft:spruce_sapling",
        "minecraft:birch_sapling",
        "minecraft:jungle_sapling",
        "minecraft:acacia_sapling",
        "minecraft:dark_oak_sapling",
        "minecraft:cherry_sapling",
        "minecraft:mangrove_propagule",
        "minecraft:oak_fence",
        "minecraft:oak_fence_gate",
        "minecraft:spruce_fence",
        "minecraft:spruce_fence_gate",
        "minecraft:birch_fence",
        "minecraft:birch_fence_gate",
        "minecraft:jungle_fence",
        "minecraft:jungle_fence_gate",
        "minecraft:acacia_fence",
        "minecraft:acacia_fence_gate",
        "minecraft:dark_oak_fence",
        "minecraft:dark_oak_fence_gate",
        "minecraft:mangrove_fence",
        "minecraft:mangrove_fence_gate",
        "minecraft:cherry_fence",
        "minecraft:cherry_fence_gate",
        "minecraft:bamboo_fence",
        "minecraft:bamboo_fence_gate",
        "minecraft:crimson_fence",
        "minecraft:crimson_fence_gate",
        "minecraft:warped_fence",
        "minecraft:warped_fence_gate",
        "minecraft:white_stained_glass",
        "minecraft:white_stained_glass_pane",
        "minecraft:orange_stained_glass",
        "minecraft:orange_stained_glass_pane",
        "minecraft:magenta_stained_glass",
        "minecraft:magenta_stained_glass_pane",
        "minecraft:light_blue_stained_glass",
        "minecraft:light_blue_stained_glass_pane",
        "minecraft:yellow_stained_glass",
        "minecraft:yellow_stained_glass_pane",
        "minecraft:lime_stained_glass",
        "minecraft:lime_stained_glass_pane",
        "minecraft:pink_stained_glass",
        "minecraft:pink_stained_glass_pane",
        "minecraft:gray_stained_glass",
        "minecraft:gray_stained_glass_pane",
        "minecraft:light_gray_stained_glass",
        "minecraft:light_gray_stained_glass_pane",
        "minecraft:cyan_stained_glass",
        "minecraft:cyan_stained_glass_pane",
        "minecraft:purple_stained_glass",
        "minecraft:purple_stained_glass_pane",
        "minecraft:blue_stained_glass",
        "minecraft:blue_stained_glass_pane",
        "minecraft:brown_stained_glass",
        "minecraft:brown_stained_glass_pane",
        "minecraft:green_stained_glass",
        "minecraft:green_stained_glass_pane",
        "minecraft:red_stained_glass",
        "minecraft:red_stained_glass_pane",
        "minecraft:black_stained_glass",
        "minecraft:black_stained_glass_pane"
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
