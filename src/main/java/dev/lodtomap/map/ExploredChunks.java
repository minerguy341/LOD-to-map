package dev.lodtomap.map;

import dev.lodtomap.LodToMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Chunks the client has actually received. These are "explored": the map mods
 * already have real data for them, so we leave them transparent.
 * Persisted per world so areas explored in earlier sessions aren't covered by LOD tiles.
 */
public final class ExploredChunks {
    public static final ExploredChunks INSTANCE = new ExploredChunks();

    private final Map<ResourceKey<Level>, LongSet> explored = new HashMap<>();
    private @Nullable Path worldDir;

    public synchronized boolean isExplored(ResourceKey<Level> dim, int chunkX, int chunkZ) {
        LongSet s = load(dim);
        return s.contains(ChunkPos.asLong(chunkX, chunkZ));
    }

    /** @return true if this chunk was newly marked explored */
    public synchronized boolean markExplored(ResourceKey<Level> dim, int chunkX, int chunkZ) {
        return load(dim).add(ChunkPos.asLong(chunkX, chunkZ));
    }

    public synchronized void onJoinWorld() {
        explored.clear();
        worldDir = resolveWorldDir();
    }

    public synchronized void saveAndClear() {
        if (worldDir != null) {
            for (var e : explored.entrySet()) save(e.getKey(), e.getValue());
        }
        explored.clear();
        worldDir = null;
    }

    private LongSet load(ResourceKey<Level> dim) {
        return explored.computeIfAbsent(dim, d -> {
            LongSet set = new LongOpenHashSet();
            Path f = file(d);
            if (f != null && Files.exists(f)) {
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(f)))) {
                    int n = in.readInt();
                    for (int i = 0; i < n; i++) set.add(in.readLong());
                } catch (IOException e) {
                    LodToMap.LOGGER.warn("[LOD to Map] Failed to read {}", f, e);
                }
            }
            return set;
        });
    }

    private void save(ResourceKey<Level> dim, LongSet set) {
        Path f = file(dim);
        if (f == null) return;
        try {
            Files.createDirectories(f.getParent());
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(f)))) {
                out.writeInt(set.size());
                for (long l : set) out.writeLong(l);
            }
        } catch (IOException e) {
            LodToMap.LOGGER.warn("[LOD to Map] Failed to save {}", f, e);
        }
    }

    private @Nullable Path file(ResourceKey<Level> dim) {
        if (worldDir == null) return null;
        String name = dim.location().toString().replace(':', '_').replace('/', '_');
        return worldDir.resolve(name + ".explored");
    }

    private static @Nullable Path resolveWorldDir() {
        Minecraft mc = Minecraft.getInstance();
        String id;
        if (mc.getSingleplayerServer() != null) {
            id = "sp_" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName();
        } else {
            ServerData server = mc.getCurrentServer();
            if (server == null) return null;
            id = "mp_" + server.ip;
        }
        id = id.replaceAll("[^A-Za-z0-9._-]", "_");
        return mc.gameDirectory.toPath().resolve(LodToMap.MOD_ID).resolve(id);
    }

    private ExploredChunks() {}
}
