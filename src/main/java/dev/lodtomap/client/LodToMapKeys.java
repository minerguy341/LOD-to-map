package dev.lodtomap.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lodtomap.LodToMapConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Our own keys. JourneyMap (default J) and Xaero's World Map (default M) keep
 * their own bindings, so all three views can be compared side by side.
 */
public final class LodToMapKeys {
    private static final String CATEGORY = "key.categories.lodtomap";

    public static final KeyMapping OPEN_PREVIEW = new KeyMapping(
            "key.lodtomap.open_preview", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
    public static final KeyMapping TOGGLE = new KeyMapping(
            "key.lodtomap.toggle", InputConstants.UNKNOWN.getValue(), CATEGORY);

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_PREVIEW);
        event.register(TOGGLE);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_PREVIEW.consumeClick()) {
            if (mc.screen == null && mc.level != null) mc.setScreen(new LodPreviewScreen());
        }
        while (TOGGLE.consumeClick()) {
            boolean on = !LodToMapConfig.ENABLED.get();
            LodToMapConfig.ENABLED.set(on);
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.translatable(on ? "lodtomap.msg.enabled" : "lodtomap.msg.disabled"), true);
            }
        }
    }

    private LodToMapKeys() {}
}
