package dev.lodtomap.lod.dh;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper;
import com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataCache;
import com.seibel.distanthorizons.api.interfaces.data.IDhApiTerrainDataRepo;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiWorldProxy;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiAfterDhInitEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import dev.lodtomap.LodToMap;
import dev.lodtomap.lod.LodChunk;
import dev.lodtomap.lod.LodSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/** Reads surface data from Distant Horizons through its public API. */
public final class DhLodSource implements LodSource {
    private volatile boolean dhInitialised;
    private volatile @Nullable IDhApiTerrainDataCache cache;

    public static DhLodSource create() {
        DhLodSource source = new DhLodSource();
        DhApi.events.bind(DhApiAfterDhInitEvent.class, new DhApiAfterDhInitEvent() {
            @Override
            public void afterDistantHorizonsInit(DhApiEventParam<Void> param) {
                source.dhInitialised = true;
                LodToMap.LOGGER.info("[LOD to Map] Distant Horizons {} initialised (API {}.{})",
                        DhApi.getModVersion(), DhApi.getApiMajorVersion(), DhApi.getApiMinorVersion());
            }
        });
        return source;
    }

    @Override
    public String name() {
        return "Distant Horizons";
    }

    @Override
    public boolean isReady() {
        if (!dhInitialised) return false;
        IDhApiWorldProxy proxy = DhApi.Delayed.worldProxy;
        return proxy != null && proxy.worldLoaded() && DhApi.Delayed.terrainRepo != null;
    }

    @Override
    public @Nullable LodChunk sampleChunk(ClientLevel level, int chunkX, int chunkZ) {
        IDhApiTerrainDataRepo repo = DhApi.Delayed.terrainRepo;
        IDhApiLevelWrapper wrapper = findLevel(level);
        if (repo == null || wrapper == null) return null;

        IDhApiTerrainDataCache c = cache;
        if (c == null) cache = c = repo.createSoftCache();

        DhApiResult<DhApiTerrainDataPoint[][][]> result = repo.getAllTerrainDataAtChunkPos(wrapper, chunkX, chunkZ, c);
        if (!result.success || result.payload == null) return null;

        // TODO: confirm the [x][z][column] index order against DH docs / in game.
        DhApiTerrainDataPoint[][][] data = result.payload;
        int[] surfaceY = new int[LodChunk.AREA];
        int[] waterDepth = new int[LodChunk.AREA];
        BlockState[] surface = new BlockState[LodChunk.AREA];
        Arrays.fill(surfaceY, Integer.MIN_VALUE);
        byte detail = Byte.MAX_VALUE;
        boolean any = false;

        for (int x = 0; x < LodChunk.SIZE && x < data.length; x++) {
            DhApiTerrainDataPoint[][] row = data[x];
            if (row == null) continue;
            for (int z = 0; z < LodChunk.SIZE && z < row.length; z++) {
                DhApiTerrainDataPoint[] column = row[z];
                if (column == null || column.length == 0) continue;
                int i = LodChunk.index(x, z);
                if (sampleColumn(column, i, surfaceY, surface, waterDepth)) {
                    any = true;
                    detail = (byte) Math.min(detail, column[0].detailLevel);
                }
            }
        }
        return any ? new LodChunk(chunkX, chunkZ, surfaceY, surface, waterDepth, detail) : null;
    }

    /** Finds the highest non-air point; if it is liquid, measures depth to the first non-liquid below. */
    private static boolean sampleColumn(DhApiTerrainDataPoint[] column, int i, int[] surfaceY, BlockState[] surface, int[] waterDepth) {
        DhApiTerrainDataPoint top = null;
        for (DhApiTerrainDataPoint p : column) {
            if (p == null || p.blockStateWrapper == null || p.blockStateWrapper.isAir()) continue;
            if (top == null || p.topYBlockPos > top.topYBlockPos) top = p;
        }
        if (top == null) return false;
        BlockState state = unwrap(top.blockStateWrapper);
        if (state == null) return false;

        surface[i] = state;
        surfaceY[i] = top.topYBlockPos - 1; // topYBlockPos is exclusive
        if (top.blockStateWrapper.isLiquid()) {
            int floor = Integer.MIN_VALUE;
            for (DhApiTerrainDataPoint p : column) {
                if (p == null || p.blockStateWrapper == null) continue;
                IDhApiBlockStateWrapper w = p.blockStateWrapper;
                if (!w.isAir() && !w.isLiquid() && p.topYBlockPos <= top.bottomYBlockPos) {
                    floor = Math.max(floor, p.topYBlockPos);
                }
            }
            waterDepth[i] = floor == Integer.MIN_VALUE ? 16 : Math.max(1, top.topYBlockPos - floor);
        }
        return true;
    }

    private static @Nullable BlockState unwrap(IDhApiBlockStateWrapper wrapper) {
        Object mc = wrapper.getWrappedMcObject();
        return mc instanceof BlockState bs ? bs : null;
    }

    /** Match the DH level wrapper to the client's current level. */
    private static @Nullable IDhApiLevelWrapper findLevel(ClientLevel level) {
        IDhApiWorldProxy proxy = DhApi.Delayed.worldProxy;
        if (proxy == null || !proxy.worldLoaded()) return null;
        String dim = level.dimension().location().toString();
        IDhApiLevelWrapper byName = null;
        try {
            for (IDhApiLevelWrapper w : proxy.getAllLoadedLevelWrappers()) {
                if (w.getWrappedMcObject() == level) return w;
                if (byName == null && dim.equals(w.getDimensionName())) byName = w;
            }
        } catch (IllegalStateException ignored) {
            return null;
        }
        return byName;
    }
}
