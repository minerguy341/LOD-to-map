package dev.lodtomap.lod;

import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.Nullable;

/**
 * A provider of LOD terrain data (Distant Horizons now, maybe Voxy later).
 * Implementations must be safe to call from a background thread.
 */
public interface LodSource {
    String name();

    /** True once the backing mod has finished initialising and a world is loaded. */
    boolean isReady();

    /**
     * Sample the surface of a chunk. Returns null if the source has no data for it yet.
     */
    @Nullable
    LodChunk sampleChunk(ClientLevel level, int chunkX, int chunkZ);
}
