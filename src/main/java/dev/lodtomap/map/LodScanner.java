package dev.lodtomap.map;

import dev.lodtomap.LodToMap;
import dev.lodtomap.LodToMapConfig;
import dev.lodtomap.lod.LodChunk;
import dev.lodtomap.lod.LodSource;
import dev.lodtomap.lod.LodSources;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Walks outward from the player in a spiral, asking the LOD source for chunks
 * that haven't been explored, and writes colorized results into {@link LodTileStore}.
 */
public final class LodScanner {
    public static final LodScanner INSTANCE = new LodScanner();

    private static final int MAX_CHECKS_PER_TICK = 4096;
    private static final int RESCAN_INTERVAL_TICKS = 20 * 30;

    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LodToMap-Sampler");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    /** Chunks we've sampled successfully or have in flight, per current dimension. */
    private final LongSet requested = new LongOpenHashSet();
    private int[] spiral = new int[0];
    private int spiralRadius = -1;
    private int cursor;
    private int centerX, centerZ;
    private ResourceKey<Level> dimension;
    private int ticksSinceReset;
    private final AtomicInteger inFlight = new AtomicInteger();

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LodSource source = LodSources.active();
        if (level == null || mc.player == null || source == null || !LodToMapConfig.ENABLED.get() || !source.isReady()) {
            return;
        }

        int radius = LodToMapConfig.RADIUS_CHUNKS.get();
        if (radius != spiralRadius) buildSpiral(radius);

        ChunkPos pos = mc.player.chunkPosition();
        boolean moved = Math.abs(pos.x - centerX) > 4 || Math.abs(pos.z - centerZ) > 4;
        if (level.dimension() != dimension) {
            dimension = level.dimension();
            synchronized (requested) { requested.clear(); }
            moved = true;
        }
        if (moved || ++ticksSinceReset > RESCAN_INTERVAL_TICKS) {
            centerX = pos.x;
            centerZ = pos.z;
            cursor = 0;
            ticksSinceReset = 0;
        }

        int budget = LodToMapConfig.CHUNKS_PER_TICK.get();
        int checks = 0;
        // Keep the queue short so we react quickly when the player moves.
        while (budget > 0 && inFlight.get() < budget * 4 && cursor < spiral.length / 2 && checks++ < MAX_CHECKS_PER_TICK) {
            int cx = centerX + spiral[cursor * 2];
            int cz = centerZ + spiral[cursor * 2 + 1];
            cursor++;
            if (ExploredChunks.INSTANCE.isExplored(dimension, cx, cz)) continue;
            long key = ChunkPos.asLong(cx, cz);
            synchronized (requested) {
                if (!requested.add(key)) continue;
            }
            budget--;
            submit(source, level, dimension, cx, cz, key);
        }
    }

    private void submit(LodSource source, ClientLevel level, ResourceKey<Level> dim, int cx, int cz, long key) {
        inFlight.incrementAndGet();
        worker.execute(() -> {
            try {
                if (Minecraft.getInstance().level != level) return;
                LodChunk chunk = source.sampleChunk(level, cx, cz);
                if (chunk == null) {
                    // No LOD data yet; allow a retry on the next rescan.
                    synchronized (requested) { requested.remove(key); }
                    return;
                }
                if (ExploredChunks.INSTANCE.isExplored(dim, cx, cz)) return;
                LodTileStore.INSTANCE.putChunk(dim, cx, cz, LodColorizer.colorize(chunk, level));
            } catch (Throwable t) {
                LodToMap.LOGGER.debug("[LOD to Map] Failed sampling chunk {},{}", cx, cz, t);
                synchronized (requested) { requested.remove(key); }
            } finally {
                inFlight.decrementAndGet();
            }
        });
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ClientLevel level)) return;
        ChunkPos pos = event.getChunk().getPos();
        if (ExploredChunks.INSTANCE.markExplored(level.dimension(), pos.x, pos.z)) {
            // Real data exists now; drop our LOD pixels so the map mod's own render shows.
            LodTileStore.INSTANCE.clearChunk(level.dimension(), pos.x, pos.z);
        }
    }

    @SubscribeEvent
    public void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        ExploredChunks.INSTANCE.onJoinWorld();
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ExploredChunks.INSTANCE.saveAndClear();
        LodTileStore.INSTANCE.clear();
        synchronized (requested) { requested.clear(); }
        dimension = null;
    }

    private void buildSpiral(int radius) {
        List<int[]> offsets = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) offsets.add(new int[]{dx, dz});
            }
        }
        offsets.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        spiral = new int[offsets.size() * 2];
        for (int i = 0; i < offsets.size(); i++) {
            spiral[i * 2] = offsets.get(i)[0];
            spiral[i * 2 + 1] = offsets.get(i)[1];
        }
        spiralRadius = radius;
        cursor = 0;
    }

    private LodScanner() {}
}
