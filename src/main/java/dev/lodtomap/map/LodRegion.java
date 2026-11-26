package dev.lodtomap.map;

import java.util.Arrays;

/**
 * A 512x512 block (32x32 chunk) tile of ARGB pixels. Transparent pixels mean
 * "no LOD data / explored, let the map mod draw it".
 */
public final class LodRegion {
    public static final int CHUNKS = 32;
    public static final int SIZE = CHUNKS * 16;

    public final int regionX;
    public final int regionZ;
    private final int[] argb = new int[SIZE * SIZE];
    private volatile int version;

    LodRegion(int regionX, int regionZ) {
        this.regionX = regionX;
        this.regionZ = regionZ;
    }

    public static long key(int regionX, int regionZ) {
        return ((long) regionX << 32) | (regionZ & 0xFFFFFFFFL);
    }

    public int minBlockX() { return regionX * SIZE; }
    public int minBlockZ() { return regionZ * SIZE; }

    /** Bumped on every change; consumers compare against their last seen version. */
    public int version() { return version; }

    synchronized void writeChunk(int chunkX, int chunkZ, int[] chunkArgb) {
        int ox = Math.floorMod(chunkX, CHUNKS) * 16;
        int oz = Math.floorMod(chunkZ, CHUNKS) * 16;
        for (int z = 0; z < 16; z++) {
            System.arraycopy(chunkArgb, z * 16, argb, (oz + z) * SIZE + ox, 16);
        }
        version++;
    }

    synchronized void clearChunk(int chunkX, int chunkZ) {
        int ox = Math.floorMod(chunkX, CHUNKS) * 16;
        int oz = Math.floorMod(chunkZ, CHUNKS) * 16;
        for (int z = 0; z < 16; z++) {
            int row = (oz + z) * SIZE + ox;
            Arrays.fill(argb, row, row + 16, 0);
        }
        version++;
    }

    /** Copies the pixels out; call from the render thread when uploading. */
    public synchronized int[] snapshot() {
        return argb.clone();
    }
}
