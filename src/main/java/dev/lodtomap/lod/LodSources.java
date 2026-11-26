package dev.lodtomap.lod;

import dev.lodtomap.LodToMap;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/** Picks the active LOD source. Classes for optional mods are only touched when the mod is loaded. */
public final class LodSources {
    private static @Nullable LodSource active;

    public static void init() {
        if (ModList.get().isLoaded("distanthorizons")) {
            active = dev.lodtomap.lod.dh.DhLodSource.create();
            LodToMap.LOGGER.info("[LOD to Map] Using Distant Horizons as LOD source");
        } else {
            LodToMap.LOGGER.warn("[LOD to Map] No supported LOD mod found (Distant Horizons); map filling disabled");
        }
        // TODO: Voxy support (Fabric-only today; would need its internal storage format).
    }

    public static @Nullable LodSource active() {
        return active;
    }

    private LodSources() {}
}
