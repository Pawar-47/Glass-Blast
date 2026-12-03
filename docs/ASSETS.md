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
| `img_glass_blast_logo.jpg` | The upgraded design export's render | Project-owned design asset |
| `img_hero_jewel_cluster.jpg` | The upgraded design export's render | Project-owned design asset |
| `img_fantasy_backdrop.jpg` | The upgraded design export's canvas | Project-owned design asset |
| `img_ambient_backdrop.jpg` | The upgraded design export's alternate canvas | Project-owned design asset |

Four renders came with the upgraded design export, and they are the only bitmaps in the APK.
Each is used the way that export uses it: the wordmark with `BlendMode.Screen` so its black
backdrop disappears, the jewel cluster behind an offscreen radial `DstIn` mask, the fantasy
backdrop cover-fitted under the night canvas, and the ambient backdrop under the light one —
so a light-polarity screen keeps its own horizon rather than a night photograph washed pale.

They are photographs of props the app cannot draw itself — a rendered crown, a rendered jewel
cluster, a fantasy horizon — and they replace the export's inline base64 with files the APK can
load. Everything else on every screen is still drawn in code.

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

## If assets are ever added

Keep them in `app/src/main/res` with density buckets, prefer vectors for icons, and record
the licence and source next to the file. The project has no asset pipeline and should not
grow one until there is a reason.
