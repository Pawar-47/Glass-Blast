# Asset requirements

## What is in the APK

| Asset | Source | Licence |
| --- | --- | --- |
| Wix Madefor Display | Google Fonts | SIL Open Font License 1.1 |
| Instrument Sans | Google Fonts | SIL Open Font License 1.1 |
| Spline Sans Mono | Google Fonts | SIL Open Font License 1.1 |
| Glass, shards, board, icons | Drawn in code | Project-owned |
| Sound effects (13) | Synthesised at first run | Project-owned |
| Ambient loop | Synthesised at first run | Project-owned |
| Launcher icon | Vector, hand-authored | Project-owned |

There is no bitmap artwork, no sprite sheet, no recorded audio and no third-party visual
asset of any kind.

## What deliberately does not exist

- **No glass textures.** The material is drawn in four layers by `GlassSurface`. A texture
  would have to be re-authored for every colour, material and screen density, and would look
  worse at small sizes.
- **No particle sprite sheets.** Fragments are generated geometry.
- **No shop, banner or advert assets**, because there is no monetisation surface.

## Fonts

The three typefaces are declared in `com.glassblast.app.ui.theme.GlassTheme` as `FontFamily`
instances over variable TTFs in `app/src/main/res/font/`. Android applies weights through the
family declaration; the variable axis is not pinned, so very heavy weights rely on synthetic
emboldening. Shipping static instances per weight is an improvement, not a fix for a defect.

## Procedural 3D source (not yet shipped)

The repository includes `tools/blender/render_glass_blast_assets.py`, a procedural Blender scene builder for a hero crystal cluster, a sculpted gold/amethyst trophy and an achievement medallion. It creates transparent PNG renders without third-party meshes or textures.

The script is a source pipeline only. Blender is not installed in the current CI runner, and the rendered PNGs have not yet been generated, inspected or added to the APK. Do not describe these renders as shipped artwork until the output files exist and pass visual review. The results screen currently uses a Compose-drawn dimensional trophy as an interim placeholder.

## If assets are ever added

Keep them in `app/src/main/res` with density buckets, prefer vectors for icons, and record
the licence and source next to the file. The project has no asset pipeline and should not
grow one until there is a reason.
