# Asset requirements

## What is currently in the APK

| Asset | Source | Licence |
| --- | --- | --- |
| Wix Madefor Display | Google Fonts | SIL Open Font License 1.1 |
| Instrument Sans | Google Fonts | SIL Open Font License 1.1 |
| Spline Sans Mono | Google Fonts | SIL Open Font License 1.1 |
| Glass, shards, board, icons | Drawn in code | Project-owned |
| Sound effects (13) | Synthesised at first run | Project-owned |
| Ambient loop | Synthesised at first run | Project-owned |
| Launcher icon | Vector, hand-authored | Project-owned |

The Blender artwork pipeline is being validated. Do not treat generated images as shipped APK assets until they are committed under Android resources, referenced by the app, and pass visual review.

## Existing procedural visuals

- Glass cells and board effects are drawn in Compose.
- Shards and particle fragments are generated geometry.
- The Compose trophy is an interim results-screen illustration.
- No shop, banner or advert assets exist; there is no monetisation surface.

## Fonts

The three typefaces are declared in `com.glassblast.app.ui.theme.GlassTheme` as `FontFamily` instances over variable TTFs in `app/src/main/res/font/`. Android applies weights through the family declaration; the variable axis is not pinned, so very heavy weights rely on synthetic emboldening. Shipping static instances per weight is an improvement, not a fix for a defect.

## Procedural 3D source and render pipeline

The repository includes `tools/blender/render_glass_blast_assets.py`, a procedural Blender scene builder for:

- A multi-gem hero crystal cluster.
- A sculpted gold trophy with amethyst and sapphire details.
- An achievement medallion with a faceted jewel setting.

The script uses original procedural geometry and materials, with no embedded third-party meshes or textures. GitHub Actions workflow `.github/workflows/render-blender-assets.yml` installs Blender 4.2 in a headless runner, renders transparent PNGs, verifies the expected output set, uploads a review artifact, and commits changed output to this feature branch.

**Android resource path:** `app/src/main/res/drawable-nodpi/`. Do not put drawable files inside a nested folder under `res/drawable-nodpi`; Android resource directories must use supported resource qualifiers directly.

Run locally from the repository root:

```bash
blender -b --python tools/blender/render_glass_blast_assets.py -- --output-dir app/src/main/res/drawable-nodpi --resolution 1024
```

The earlier prototype renders were inspected and judged not yet premium enough: the glass lacked optical depth, and the trophy and medal looked generic. The glass material and output path have since been improved. The corrected render run must still complete and the new images must be visually inspected before integration. A successful CI render is a pipeline check, not a visual acceptance decision.

## Integration and licensing gates

- Keep artwork local and offline; never use remote runtime image URLs.
- Use original Blender artwork for identity-defining hero assets, trophies and medals.
- Any external HDRI, material or supporting asset must have its individual licence checked and recorded. CC0 sources may be considered, but do not assume every asset on a site has identical terms.
- Integrate only artwork that passes inspection at actual UI scale and on the target device.
- Preserve the Compose implementation until an approved replacement is integrated and tested.
- Record provenance and licence alongside any third-party asset.
