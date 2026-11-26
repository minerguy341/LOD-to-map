package dev.lodtomap.map;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Holds the generated LOD map tiles, per dimension. Shared by all map integrations. */
public final class LodTileStore {
    public static final LodTileStore INSTANCE = new LodTileStore();

    private final Map<ResourceKey<Level>, Long2ObjectMap<LodRegion>> regions = new HashMap<>();

    private synchronized LodRegion getOrCreate(ResourceKey<Level> dim, int chunkX, int chunkZ) {
        int rx = Math.floorDiv(chunkX, LodRegion.CHUNKS);
        int rz = Math.floorDiv(chunkZ, LodRegion.CHUNKS);
        return regions.computeIfAbsent(dim, d -> new Long2ObjectOpenHashMap<>())
                .computeIfAbsent(LodRegion.key(rx, rz), k -> new LodRegion(rx, rz));
    }

    private synchronized @Nullable LodRegion get(ResourceKey<Level> dim, int chunkX, int chunkZ) {
        Long2ObjectMap<LodRegion> m = regions.get(dim);
        if (m == null) return null;
        return m.get(LodRegion.key(Math.floorDiv(chunkX, LodRegion.CHUNKS), Math.floorDiv(chunkZ, LodRegion.CHUNKS)));
    }

    public void putChunk(ResourceKey<Level> dim, int chunkX, int chunkZ, int[] argb) {
        getOrCreate(dim, chunkX, chunkZ).writeChunk(chunkX, chunkZ, argb);
    }

    public void clearChunk(ResourceKey<Level> dim, int chunkX, int chunkZ) {
        LodRegion r = get(dim, chunkX, chunkZ);
        if (r != null) r.clearChunk(chunkX, chunkZ);
    }

    public synchronized List<LodRegion> regions(ResourceKey<Level> dim) {
        Long2ObjectMap<LodRegion> m = regions.get(dim);
        return m == null ? List.of() : new ArrayList<>(m.values());
    }

    public synchronized void clear() {
        regions.clear();
    }

    private LodTileStore() {}
}
