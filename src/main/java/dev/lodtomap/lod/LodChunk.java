package dev.lodtomap.lod;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Top-down surface sample of one 16x16 chunk, built from LOD data.
 * Arrays are indexed {@code x + z * 16} (local chunk coordinates).
 *
 * @param surfaceY    Y of the top non-air block, or {@link Integer#MIN_VALUE} if unknown
 * @param surface     top non-air block state, null if unknown
 * @param waterDepth  blocks of liquid above the first solid block (0 if not liquid)
 * @param detailLevel DH detail level the data came from (0 = full block resolution)
 */
public record LodChunk(int chunkX, int chunkZ, int[] surfaceY, BlockState[] surface, int[] waterDepth, byte detailLevel) {
    public static final int SIZE = 16;
    public static final int AREA = SIZE * SIZE;

    public static int index(int x, int z) {
        return x + z * SIZE;
    }

    public boolean has(int x, int z) {
        return surface[index(x, z)] != null;
    }
}
