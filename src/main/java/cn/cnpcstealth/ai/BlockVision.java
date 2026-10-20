package cn.cnpcstealth.ai;

import cn.cnpcstealth.config.GlobalConfig;
import cn.cnpcstealth.config.VisionRules;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** One line of sight for awareness, tracking and corpse evidence; never loads chunks. */
public final class BlockVision {
    private BlockVision() { }
    public static boolean canSee(World world, Vec3d from, Vec3d to) {
        return canSee(world, from, to, GlobalConfig.vision());
    }
    public static boolean canSee(World world, Vec3d from, Vec3d to, VisionRules rules) {
        if (!finite(from) || !finite(to)) return false;
        int x = MathHelper.floor(from.x), y = MathHelper.floor(from.y), z = MathHelper.floor(from.z);
        int endX = MathHelper.floor(to.x), endY = MathHelper.floor(to.y), endZ = MathHelper.floor(to.z);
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
            position.setPos(x, y, z);
            int chunkX = x >> 4, chunkZ = z >> 4;
            if (chunkX != checkedChunkX || chunkZ != checkedChunkZ) {
                if (!world.isBlockLoaded(position, false)) return false;
                checkedChunkX = chunkX; checkedChunkZ = chunkZ;
            }
            IBlockState state = world.getBlockState(position);
            Block block = state.getBlock();
            ResourceLocation id = block.getRegistryName();
            if (rules.blocks(id)) return false;
            if (!rules.passes(id) && state.getCollisionBoundingBox(world, position) != Block.NULL_AABB
                && block.canCollideCheck(state, false) && state.collisionRayTrace(world, position, from, to) != null)
                return false;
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
    private static boolean finite(Vec3d point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }
}
