package cn.cnpcstealth.ai;

import cn.cnpcstealth.config.GlobalConfig;
import cn.cnpcstealth.config.VisionRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** One line of sight for awareness, tracking and corpse evidence; never loads chunks. */
public final class BlockVision {
    private BlockVision() { }
    public static boolean canSee(Level world, Vec3 from, Vec3 to) {
        return canSee(world, from, to, GlobalConfig.vision());
    }
    public static boolean canSee(Level world, Vec3 from, Vec3 to, VisionRules rules) {
        if (!finite(from) || !finite(to)) return false;
        int x = Mth.floor(from.x), y = Mth.floor(from.y), z = Mth.floor(from.z);
        int endX = Mth.floor(to.x), endY = Mth.floor(to.y), endZ = Mth.floor(to.z);
        long cells = Math.abs((long) endX - x) + Math.abs((long) endY - y) + Math.abs((long) endZ - z) + 1;
        // Configured NPC vision is at most 128 horizontal blocks. Never report visibility if a ray is truncated.
        if (cells > 1024) return false;
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        int stepX = Double.compare(dx, 0), stepY = Double.compare(dy, 0), stepZ = Double.compare(dz, 0);
        double deltaX = dx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dx);
        double deltaY = dy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dy);
        double deltaZ = dz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dz);
        double nextX = dx == 0 ? Double.POSITIVE_INFINITY : ((dx > 0 ? x + 1.0 : x) - from.x) / dx;
        double nextY = dy == 0 ? Double.POSITIVE_INFINITY : ((dy > 0 ? y + 1.0 : y) - from.y) / dy;
        double nextZ = dz == 0 ? Double.POSITIVE_INFINITY : ((dz > 0 ? z + 1.0 : z) - from.z) / dz;
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        int checkedChunkX = Integer.MIN_VALUE, checkedChunkZ = Integer.MIN_VALUE;
        for (long visited = 0; visited < cells; visited++) {
            position.set(x, y, z);
            int chunkX = x >> 4, chunkZ = z >> 4;
            if (chunkX != checkedChunkX || chunkZ != checkedChunkZ) {
                if (!world.hasChunkAt(position)) return false;
                checkedChunkX = chunkX; checkedChunkZ = chunkZ;
            }
            BlockState state = world.getBlockState(position);
            Block block = state.getBlock();
            ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block);
            if (rules.blocks(id)) return false;
            if (!rules.passes(id) && !state.getCollisionShape(world,position).isEmpty()
                && state.getCollisionShape(world,position).clip(from,to,position)!=null) return false;
            if (x == endX && y == endY && z == endZ) return true;
            double next = Math.min(nextX, Math.min(nextY, nextZ));
            if (next > 1) return true;
            // Advance all tied axes to preserve exact diagonals without accumulating an epsilon offset.
            if (nextX == next) { x += stepX; nextX += deltaX; }
            if (nextY == next) { y += stepY; nextY += deltaY; }
            if (nextZ == next) { z += stepZ; nextZ += deltaZ; }
        }
        return false;
    }
    private static boolean finite(Vec3 point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }
}
