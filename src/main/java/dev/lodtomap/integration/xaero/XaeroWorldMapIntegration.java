package dev.lodtomap.integration.xaero;

/**
 * Placeholder. Xaero's World Map has no public API for injecting tiles or overlays,
 * so it currently runs alongside only for side-by-side comparison (it shows just
 * what you've explored, which is the baseline we're trying to beat).
 *
 * Options, roughly from least to most invasive:
 *  1. Mixin into the world map's region/tile render pass and draw {@link dev.lodtomap.map.LodTileStore}
 *     regions underneath its own tiles (needs reading Xaero's classes for each version).
 *  2. Feed LOD-derived columns into Xaero's own map writer so it caches them as if explored
 *     (seamless, but mixes LOD data into its real cache, hard to undo and to tint).
 *  3. Write Xaero's region cache files directly (fragile, format is undocumented).
 *
 * Option 1 keeps the tint and doesn't pollute Xaero's saved data, so it's the likely choice.
 */
public final class XaeroWorldMapIntegration {
    private XaeroWorldMapIntegration() {}
}
