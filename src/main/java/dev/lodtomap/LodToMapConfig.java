package dev.lodtomap;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class LodToMapConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue RADIUS_CHUNKS;
    public static final ModConfigSpec.IntValue CHUNKS_PER_TICK;
    public static final ModConfigSpec.IntValue UNEXPLORED_TINT_RGB;
    public static final ModConfigSpec.DoubleValue UNEXPLORED_TINT_STRENGTH;
    public static final ModConfigSpec.DoubleValue UNEXPLORED_DESATURATION;
    public static final ModConfigSpec.BooleanValue JOURNEYMAP_OVERLAY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        ENABLED = b.comment("Master switch for LOD map filling.")
                .define("enabled", true);
        RADIUS_CHUNKS = b.comment("Radius around the player (in chunks) to fill from LOD data.")
                .defineInRange("radiusChunks", 128, 8, 1024);
        CHUNKS_PER_TICK = b.comment("Max chunks queued for LOD sampling per client tick.")
                .defineInRange("chunksPerTick", 16, 1, 512);

        b.push("tint");
        UNEXPLORED_TINT_RGB = b.comment("Tint color (0xRRGGBB) blended over LOD-only (unexplored) areas.")
                .defineInRange("color", 0x3A4A6B, 0, 0xFFFFFF);
        UNEXPLORED_TINT_STRENGTH = b.comment("How strongly to blend the tint color, 0 = none, 1 = solid tint.")
                .defineInRange("strength", 0.35, 0.0, 1.0);
        UNEXPLORED_DESATURATION = b.comment("Desaturate LOD-only areas, 0 = full color, 1 = greyscale.")
                .defineInRange("desaturation", 0.4, 0.0, 1.0);
        b.pop();

        b.push("integrations");
        JOURNEYMAP_OVERLAY = b.comment("Draw LOD tiles as image overlays on JourneyMap.")
                .define("journeymap", true);
        b.pop();

        SPEC = b.build();
    }

    private LodToMapConfig() {}
}
