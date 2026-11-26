package dev.lodtomap;

import com.mojang.logging.LogUtils;
import dev.lodtomap.client.LodToMapKeys;
import dev.lodtomap.lod.LodSources;
import dev.lodtomap.map.LodScanner;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Client-only mod: reads LOD data from Distant Horizons and turns it into
 * tinted map tiles for areas the player hasn't actually loaded.
 */
@Mod(value = LodToMap.MOD_ID, dist = Dist.CLIENT)
public final class LodToMap {
    public static final String MOD_ID = "lodtomap";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LodToMap(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, LodToMapConfig.SPEC);

        modBus.addListener(LodToMapKeys::register);
        modBus.addListener(this::clientSetup);

        NeoForge.EVENT_BUS.register(LodScanner.INSTANCE);
        NeoForge.EVENT_BUS.addListener(LodToMapKeys::onClientTick);
    }

    private void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(LodSources::init);
    }
}
