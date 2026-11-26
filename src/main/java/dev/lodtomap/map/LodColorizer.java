package dev.lodtomap.map;

import dev.lodtomap.LodToMapConfig;
import dev.lodtomap.lod.LodChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Turns a {@link LodChunk} into ARGB pixels using vanilla map colors and
 * vanilla-style height shading, then applies the "unexplored" tint.
 */
public final class LodColorizer {
    // Vanilla MapColor.Brightness modifiers.
    private static final int LOW = 180, NORMAL = 220, HIGH = 255;

    public static int[] colorize(LodChunk chunk, BlockGetter level) {
        int[] out = new int[LodChunk.AREA];
        int tint = LodToMapConfig.UNEXPLORED_TINT_RGB.get();
        float strength = LodToMapConfig.UNEXPLORED_TINT_STRENGTH.get().floatValue();
        float desat = LodToMapConfig.UNEXPLORED_DESATURATION.get().floatValue();

        for (int z = 0; z < LodChunk.SIZE; z++) {
            for (int x = 0; x < LodChunk.SIZE; x++) {
                int i = LodChunk.index(x, z);
                BlockState state = chunk.surface()[i];
                if (state == null) continue; // transparent

                MapColor mapColor;
                try {
                    mapColor = state.getMapColor(level, BlockPos.ZERO);
                } catch (RuntimeException e) {
                    mapColor = MapColor.NONE;
                }
                if (mapColor == MapColor.NONE) continue;

                int brightness = shade(chunk, x, z);
                int rgb = applyBrightness(mapColor.col, brightness);
                rgb = desaturate(rgb, desat);
                rgb = blend(rgb, tint, strength);
                out[i] = 0xFF000000 | rgb;
            }
        }
        return out;
    }

    private static int shade(LodChunk chunk, int x, int z) {
        int i = LodChunk.index(x, z);
        int checker = (x + z) & 1;
        int depth = chunk.waterDepth()[i];
        if (depth > 0) {
            double d = depth * 0.1 + checker * 0.2;
            return d < 0.5 ? HIGH : d > 0.9 ? LOW : NORMAL;
        }
        // Compare to the block north of this one, like vanilla maps.
        // TODO: use the neighbouring chunk's south row for z == 0 instead of flat shading.
        if (z == 0 || !chunk.has(x, z - 1)) return NORMAL;
        int dh = chunk.surfaceY()[i] - chunk.surfaceY()[LodChunk.index(x, z - 1)];
        double d = dh * 0.8 + (checker - 0.5) * 0.4;
        return d > 0.6 ? HIGH : d < -0.6 ? LOW : NORMAL;
    }

    private static int applyBrightness(int rgb, int mod) {
        int r = ((rgb >> 16) & 0xFF) * mod / 255;
        int g = ((rgb >> 8) & 0xFF) * mod / 255;
        int b = (rgb & 0xFF) * mod / 255;
        return (r << 16) | (g << 8) | b;
    }

    private static int desaturate(int rgb, float amount) {
        if (amount <= 0) return rgb;
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int grey = (r * 77 + g * 150 + b * 29) >> 8;
        return (lerp(r, grey, amount) << 16) | (lerp(g, grey, amount) << 8) | lerp(b, grey, amount);
    }

    private static int blend(int rgb, int tint, float amount) {
        if (amount <= 0) return rgb;
        return (lerp((rgb >> 16) & 0xFF, (tint >> 16) & 0xFF, amount) << 16)
                | (lerp((rgb >> 8) & 0xFF, (tint >> 8) & 0xFF, amount) << 8)
                | lerp(rgb & 0xFF, tint & 0xFF, amount);
    }

    private static int lerp(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }

    private LodColorizer() {}
}
