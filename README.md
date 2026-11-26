# LOD to Map

A client-side NeoForge mod (Minecraft 1.21.1) that fills in your world map beyond render distance using
[Distant Horizons](https://modrinth.com/mod/distanthorizons) LOD data. Areas you've only seen as LODs are drawn
tinted and desaturated, so you can tell them apart from terrain you've actually explored.

> Status: skeleton. The data pipeline and JourneyMap overlay are wired up but untested in game.
> Xaero's World Map is included only for side-by-side comparison (see below).

## How it works

```
Distant Horizons API ──► DhLodSource ──► LodScanner ──► LodColorizer ──► LodTileStore (512×512 regions)
  (terrain data repo)    (surface/top      (spiral around    (vanilla MapColor,              │
                          block per column) player, worker    height shading,          ┌─────┴──────────┬──────────────┐
                                            thread)           unexplored tint)       JourneyMap      LOD preview     Xaero (TODO)
                                                                                    image overlays   screen (N key)
```

- **Explored vs unexplored:** any chunk the client actually receives is marked explored (saved per world under
  `<gamedir>/lodtomap/`). Explored chunks stay transparent in our tiles, so the map mod's real data shows through.
  Everything else in range is filled from LOD data and tinted.
- **Colors:** vanilla map colors (`BlockState#getMapColor`) with vanilla-style north-neighbour shading and water
  depth shading. No biome tinting yet.

## Layout

| Path | What |
| --- | --- |
| `lod/LodSource`, `lod/dh/DhLodSource` | LOD data access. DH-specific code is isolated so Voxy could be added later. |
| `map/LodScanner` | Chooses which chunks to sample, runs sampling off-thread. |
| `map/LodColorizer` | Surface sample → ARGB pixels + tint. |
| `map/LodTileStore`, `map/LodRegion` | Shared 512×512 tile store used by every map integration. |
| `map/ExploredChunks` | Tracks and persists explored chunks. |
| `integration/journeymap` | JourneyMap plugin (API v2), draws regions as `ImageOverlay`s. |
| `integration/xaero` | Placeholder: notes on how to integrate (no public API). |
| `client/LodPreviewScreen` | Map-mod-independent debug view of the generated tiles. |

## Development

Requires JDK 21.

```bash
./gradlew runClient
```

The dev client runs with Distant Horizons, JourneyMap and Xaero's World Map (pulled from Modrinth's maven,
versions pinned in `gradle.properties`). Default keys:

| Key | Action |
| --- | --- |
| `J` | JourneyMap fullscreen map (shows LOD overlays) |
| `M` | Xaero's World Map (explored areas only, for comparison) |
| `N` | LOD to Map preview screen |
| unbound | Toggle LOD map filling |

All of them can be rebound under Controls.

Config: `run/client/config/lodtomap-client.toml` (radius, chunks per tick, tint color/strength, desaturation).

## TODO

- Verify the DH chunk data array order (`[x][z][column]`) and detail-level behaviour in game.
- Shade the first row of each chunk using its northern neighbour.
- Biome tinting for grass, foliage and water.
- Confirm JourneyMap frees replaced overlay images; batch updates.
- Xaero's World Map integration (likely a mixin into its region render pass).
- Voxy as a second LOD source.
