package dev.lodtomap.client;

import dev.lodtomap.lod.LodSource;
import dev.lodtomap.lod.LodSources;
import dev.lodtomap.map.LodRegion;
import dev.lodtomap.map.LodTileStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Debug view of exactly what LOD to Map generated, independent of any map mod.
 * Scroll to zoom, drag to pan. Use it to compare against the JourneyMap / Xaero views.
 */
public final class LodPreviewScreen extends Screen {
    private double blocksPerPixel = 4;
    private double panX, panZ;

    public LodPreviewScreen() {
        super(Component.translatable("lodtomap.preview.title"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        double centerX = mc.player.getX() + panX;
        double centerZ = mc.player.getZ() + panZ;
        int sizePx = (int) Math.ceil(LodRegion.SIZE / blocksPerPixel);

        for (LodRegion region : LodTileStore.INSTANCE.regions(mc.level.dimension())) {
            int sx = (int) Math.floor(width / 2.0 + (region.minBlockX() - centerX) / blocksPerPixel);
            int sy = (int) Math.floor(height / 2.0 + (region.minBlockZ() - centerZ) / blocksPerPixel);
            if (sx > width || sy > height || sx + sizePx < 0 || sy + sizePx < 0) continue;
            ResourceLocation tex = RegionTextures.get(region);
            g.blit(tex, sx, sy, sizePx, sizePx, 0, 0, LodRegion.SIZE, LodRegion.SIZE, LodRegion.SIZE, LodRegion.SIZE);
        }

        // Player marker at their real position.
        int px = (int) (width / 2.0 - panX / blocksPerPixel);
        int py = (int) (height / 2.0 - panZ / blocksPerPixel);
        g.fill(px - 2, py - 2, px + 2, py + 2, 0xFFFF3030);

        LodSource src = LodSources.active();
        String status = src == null ? "No LOD source" : src.name() + (src.isReady() ? "" : " (not ready)");
        g.drawString(font, title.getString() + " - " + status + " - 1px = " + fmt(blocksPerPixel) + " blocks", 6, 6, 0xFFFFFF);
        g.drawString(font, "Scroll: zoom, drag: pan. Transparent = explored (map mod's own data).", 6, 18, 0xAAAAAA);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF101010);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        blocksPerPixel = Math.max(0.25, Math.min(64, blocksPerPixel * (scrollY > 0 ? 0.8 : 1.25)));
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        panX -= dragX * blocksPerPixel;
        panZ -= dragY * blocksPerPixel;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.format("%.2f", d);
    }
}
