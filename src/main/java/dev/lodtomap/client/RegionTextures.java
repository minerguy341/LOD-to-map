package dev.lodtomap.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lodtomap.LodToMap;
import dev.lodtomap.map.LodRegion;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** GPU textures for {@link LodRegion}s, re-uploaded when a region's version changes. Render thread only. */
public final class RegionTextures {
    private record Entry(ResourceLocation id, DynamicTexture texture, int version) {}

    private static final Long2ObjectMap<Entry> ENTRIES = new Long2ObjectOpenHashMap<>();

    public static ResourceLocation get(LodRegion region) {
        long key = LodRegion.key(region.regionX, region.regionZ);
        Entry e = ENTRIES.get(key);
        int version = region.version();
        if (e != null && e.version == version) return e.id;

        if (e == null) {
            DynamicTexture tex = new DynamicTexture(LodRegion.SIZE, LodRegion.SIZE, false);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(LodToMap.MOD_ID,
                    "region/" + region.regionX + "_" + region.regionZ);
            Minecraft.getInstance().getTextureManager().register(id, tex);
            e = new Entry(id, tex, -1);
        }
        NativeImage img = e.texture.getPixels();
        if (img != null) {
            copyInto(region.snapshot(), img);
            e.texture.upload();
        }
        ENTRIES.put(key, new Entry(e.id, e.texture, version));
        return e.id;
    }

    /** Writes ARGB pixels into a NativeImage (which stores ABGR). */
    public static void copyInto(int[] argb, NativeImage img) {
        for (int z = 0; z < LodRegion.SIZE; z++) {
            for (int x = 0; x < LodRegion.SIZE; x++) {
                img.setPixelRGBA(x, z, argbToAbgr(argb[z * LodRegion.SIZE + x]));
            }
        }
    }

    public static int argbToAbgr(int c) {
        return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16);
    }

    public static void clear() {
        for (Entry e : ENTRIES.values()) Minecraft.getInstance().getTextureManager().release(e.id);
        ENTRIES.clear();
    }

    private RegionTextures() {}
}
