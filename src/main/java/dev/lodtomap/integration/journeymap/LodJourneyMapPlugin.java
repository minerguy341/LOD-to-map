package dev.lodtomap.integration.journeymap;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lodtomap.LodToMap;
import dev.lodtomap.LodToMapConfig;
import dev.lodtomap.client.RegionTextures;
import dev.lodtomap.map.LodRegion;
import dev.lodtomap.map.LodTileStore;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.display.ImageOverlay;
import journeymap.api.v2.client.model.MapImage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Discovered by JourneyMap through the annotation; only loaded when JourneyMap is present.
 * Pushes each {@link LodRegion} as one 512x512 image overlay under JourneyMap's own tiles' level.
 */
@JourneyMapPlugin(apiVersion = IClientAPI.API_VERSION)
public final class LodJourneyMapPlugin implements IClientPlugin {
    private static final int SYNC_INTERVAL_TICKS = 20;

    private record Shown(ImageOverlay overlay, int version) {}

    private IClientAPI api;
    private final Long2ObjectMap<Shown> shown = new Long2ObjectOpenHashMap<>();
    private ResourceKey<Level> shownDimension;
    private int ticks;

    @Override
    public void initialize(IClientAPI api) {
        this.api = api;
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onLogout);
        LodToMap.LOGGER.info("[LOD to Map] JourneyMap integration active");
    }

    @Override
    public String getModId() {
        return LodToMap.MOD_ID;
    }

    private void onTick(ClientTickEvent.Post event) {
        if (++ticks < SYNC_INTERVAL_TICKS) return;
        ticks = 0;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!LodToMapConfig.JOURNEYMAP_OVERLAY.get() || !LodToMapConfig.ENABLED.get()) {
            removeAll();
            return;
        }
        ResourceKey<Level> dim = mc.level.dimension();
        if (dim != shownDimension) {
            removeAll();
            shownDimension = dim;
        }

        for (LodRegion region : LodTileStore.INSTANCE.regions(dim)) {
            long key = LodRegion.key(region.regionX, region.regionZ);
            Shown old = shown.get(key);
            int version = region.version();
            if (old != null && old.version == version) continue;

            // TODO: check whether JourneyMap frees the NativeImage when an overlay is replaced.
            NativeImage img = new NativeImage(LodRegion.SIZE, LodRegion.SIZE, true);
            RegionTextures.copyInto(region.snapshot(), img);

            BlockPos nw = new BlockPos(region.minBlockX(), 0, region.minBlockZ());
            BlockPos se = new BlockPos(region.minBlockX() + LodRegion.SIZE, 0, region.minBlockZ() + LodRegion.SIZE);
            ImageOverlay overlay = new ImageOverlay(LodToMap.MOD_ID, nw, se, new MapImage(img));
            overlay.setDimension(dim)
                    .setOverlayGroupName("LOD to Map")
                    .setTitle("LOD (unexplored)")
                    .setDisplayOrder(-1000)
                    .setActiveUIs(Context.UI.Fullscreen, Context.UI.Minimap)
                    .setActiveMapTypes(Context.MapType.Day, Context.MapType.Night, Context.MapType.Topo);

            try {
                if (old != null) api.remove(old.overlay);
                api.show(overlay);
                shown.put(key, new Shown(overlay, version));
            } catch (Exception e) {
                LodToMap.LOGGER.warn("[LOD to Map] JourneyMap rejected overlay", e);
            }
        }
    }

    private void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        removeAll();
        shownDimension = null;
        RegionTextures.clear();
    }

    private void removeAll() {
        if (!shown.isEmpty()) {
            api.removeAll(LodToMap.MOD_ID);
            shown.clear();
        }
    }
}
