# Asset requirements

## What is in the APK

| Asset | Source | Licence |
| --- | --- | --- |
| Wix Madefor Display | Google Fonts | SIL Open Font License 1.1 |
| Instrument Sans | Google Fonts | SIL Open Font License 1.1 |
| Spline Sans Mono | Google Fonts | SIL Open Font License 1.1 |
| Glass, shards, board, icons | Drawn in code | Project-owned |
| Sound effects (20) | Synthesised at first run | Project-owned |
| Background music | `res/raw/heavenly_loop.ogg` — *Heavenly Loop* by isaiah658, [OpenGameArt](https://opengameart.org/content/heavenly-loop) | CC0 1.0 (public domain) |
| Launcher icon | Vector, hand-authored | Project-owned |
| `ic_launcher_foreground.xml` (vector) | Hand-authored from the update's three-block cluster |
| `splash_background.xml` | Reuses that vector on the canvas ramp |

Two renders came with the upgraded design export, and they are the only bitmaps in the APK: the
crowned wordmark and the jewel cluster. Both arrived as JPEGs on black, and both are used the
way a cut-out is used — the wordmark through `HeroArt.cutOutFromBlack`, which derives a real
alpha channel from the render's luminance and un-premultiplies its colour by that coverage, and
the cluster behind an offscreen radial `DstIn` mask. A JPEG carries no alpha and no blend mode
invents one: the earlier `BlendMode.Screen` attempt left a black rectangle under the logo
because a blend mode composites against the layer beneath it, and a Canvas draws into its own
transparent layer.

The export's two backdrop photographs were in the APK and have been deleted. The canvas is drawn
from the palette instead (see [RENDERING.md](RENDERING.md)): a photograph and a set of tokens
cannot agree on what colour the game is, and the mismatch is what made a card look like it came
from a different scheme.

They are photographs of props the app cannot draw itself — a rendered crown, a rendered jewel
cluster — and they replace the export's inline base64 with files the APK can load. Everything
else on every screen is still drawn in code.

## What deliberately does not exist

- **No glass textures.** The material is drawn in four layers by `GlassSurface`. A texture
  would have to be re-authored for every colour, material and screen density, and would look
  worse at small sizes.
- **No particle sprite sheets.** Fragments are generated geometry.
- **No shop, banner or advert assets**, because there is no monetisation surface.

## Audio

Every sound effect is synthesised at first run from sine partials and shaped noise (`GlassSynth`):
the glass vocabulary, the achievement stingers and the interface tick. Those WAVs live in the app's
cache, so nothing over them is licensed and nothing is paid for.

The music is the one shipped audio asset: `res/raw/heavenly_loop.ogg`, *Heavenly Loop* by
isaiah658 from OpenGameArt, 1.2 MB of OGG under CC0 1.0 — public domain, free for commercial
use. It is played as one looping track, so there is no music pack and no second music file. The
achievement voice uses the device's own `TextToSpeech` engine — no sample ships — and falls back
silently where the device has no speech engine, which is stated rather than hidden.

## Fonts

The three typefaces are declared in `com.glassblast.app.ui.theme.GlassTheme` as `FontFamily`
instances over variable TTFs in `app/src/main/res/font/`. Android applies weights through the
family declaration; the variable axis is not pinned, so very heavy weights rely on synthetic
emboldening. Shipping static instances per weight is an improvement, not a fix for a defect.

## If assets are ever added

Keep them in `app/src/main/res` with density buckets, prefer vectors for icons, and record
the licence and source next to the file. The project has no asset pipeline and should not
grow one until there is a reason.
