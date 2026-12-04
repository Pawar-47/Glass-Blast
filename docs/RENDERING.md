# Rendering: glass, fracture and performance

## The material

A block is drawn in four layers, in this order, by `GlassSurface.paintCell`:

1. **Ambient colour shadow** beneath the pane, tinted by the family's deep tone, so the block
   sits physically above the tray.
2. **Translucent tinted body** — a diagonal gradient from the family's base tone at 88%
   alpha to its deep tone. The gradient is what reads as *thickness*; a flat fill reads as
   paint.
3. **Internal caustic sheen** — a second diagonal gradient (white 48% → 8% → transparent →
   16%), the light that appears to pass *through* the material.
4. **Specular rim** — a bright top-left stroke and a dark bottom bevel. This single cue does
   more than anything else to separate glass from plastic.

Materials add one layer each on top of that same base: a dark inner bevel for reinforced
glass, an etched matte pane for frosted, a conic spectrum for prism, a hot radial core for
explosive. Cracks are drawn last so damage reads as damage to the whole block.

The whole thing is `Canvas` drawing with `Brush`, no bitmaps and no shader assets. That keeps
the APK small, keeps the material resolution-independent, and makes a new colour a palette
entry rather than a texture.

## Colour is never the only signal

Six colours, six facet glyphs: diamond, filled dot, rounded square, triangle, hollow square,
hollow ring. The setting is on by default. A colour-blind player can read the board by shape
alone.

## Fracture

Cleared cells do not vanish. Each produces 4–10 irregular shards:

- shards are radial wedges with jittered rim radii around a jittered impact point, which is
  the shape real impact fractures take — long splinters, not dust;
- each has its own velocity, spin, weight and opacity curve;
- each keeps the family's base tint, a bright edge stroke and one internal sliver of the deep
  tone, so a flying shard still reads as glass;
- patterns are seeded from the cell coordinate and the clear's sequence number, so no two
  clears look identical and none of them is random noise.

The sequence the design specifies — identify, crack, break, fly, fade, play sound, leave no
artefacts — is driven by the engine's own ordered `ResolveStep` list, so the animation cannot
disagree with the rules about what was destroyed.

## Performance

- The shatter layer is its own `Canvas` with its own frame loop. Fragments never recompose
  the board; the loop invalidates one draw phase.
- Fragment geometry is generated once per burst, never per frame.
- Quality tiers pick a shard budget (`LOW` 4, `MEDIUM` 7, `HIGH` 10) and can disable spin.
  The tier is chosen from the process heap class at screen creation.
- The board draws 64–81 cells in a single `Canvas`. State read inside the draw lambda
  invalidates drawing only, so dragging does not recompose the tree.
- Reduced motion replaces fragments with an opacity fade and slides with crossfades.

## What has and has not been verified

The renderer is written to the design system's four-layer specification and the application
draws everything through it. It has **not** been inspected on a device or emulator from here;
visual acceptance is the one item in this project that genuinely requires eyes. See
[TESTING.md](TESTING.md).


## The updated design: dark-aurora canvas and liquid glass

The second design export changes the canvas, not the material model. Three additions:

- **The atmospheric canvas.** Every screen draws `Modifier.auroraBackground(palette)`: the
  surface colour, then four radial pools (cyan, sapphire, amethyst, emerald) as data in
  `GlassAurora.pools`. It is drawn behind a screen's own content rather than in the
  application root, so each screen owns its canvas and can still be previewed alone. On the
  light polarity the same pools are drawn at 28% strength, which keeps a translucent panel
  refracting colour instead of sitting on flat paper.
- **Liquid-glass panels.** Cards, modals, HUDs and buttons take `glassPanelFill` /
  `glassPanelRim`: translucent white (11% on the dark polarity, 68% on the light one) with a
  1dp specular rim. Compose has no backdrop blur before API 31, so the panels are translucent
  over the aurora rather than blurred; that is the honest approximation, and it is why the
  aurora pools are drawn slightly soft rather than as hard circles.
- **The glossy dome.** `paintCell` now draws the design's fifth optical layer: a dome across
  the upper 42% of every crystal block, brightest along its top edge. It sits between the
  body gradient and the caustic sheen, which is the order the design describes, and it is the
  layer that stops a block reading as a tinted square.

The six glass families are now one set of jewel tones on both polarities, exactly as the
design system gives them. The `dark` argument stays on `glassFamilyOf` because every caller
already knows its polarity and a future variant needs the hook, not a new signature.


## Light, celebration and the trophy HUD

Three more parts of the improvement pass, all of them in the presentation layer:

- **Thickness.** `paintCell` now draws an inner shadow along the bottom and right edges on
  top of the dome, so a pane reads as a slab rather than a film. It is one more rounded
  rect per cell — bounded work, and the same call for every board, dock and emblem.
- **Celebration** (`ui/glass/Celebration.kt`). A burst whose tier is decided by real events
  only: 1 for a combo, 2 for a multi-line clear, 3 for a streak or a score milestone, 4 for a
  completed level. The tier sets the particle count (6 to 18), the ring count and the length,
  so a routine clear stays quick. It is drawn in the top portion of the screen, above the
  board's own cells, so a burst can never hide the move it celebrates; with reduced motion it
  draws one soft ring and no sparks.
- **The trophy HUD** (`ui/game/ScoreHud.kt`). One glass capsule, as the latest export draws
  it: the score under a trophy, the stored best (or the mode's own trailing value, such as the
  moves left) under a star, and the streak under a flame. Every value is live, and the
  mode-specific value is passed in rather than guessed at. The milestone bar the game promises
  sits inside the capsule as a slim line and is left out entirely when the mode has no
  milestone; the falling mode passes its level and its combo instead of a streak.



## The latest edition's screen grammar

The third export (`design/stitch_glass_blast_design_system_latest/`) changes how a screen is
assembled rather than how a block is drawn. Five rules run through every screen that follows
it, and each is one shared composable rather than a copy per screen:

- **The two-line header.** `ScreenHeader` draws a round glass back button, then a small
  eyebrow in `labelSmall` above the title in `headlineSmall` — "Choose your play style" over
  "Game Modes", "Preferences" over "Settings", "Chapter 2 · Nebula Rift" over "Adventure
  Map". The eyebrow is optional, so a screen without one is unchanged.
- **Glass tiles, not flat icons.** A mode, a stage objective or a next piece is a pane of
  real glass: `drawGlassCell` at 36–48dp with the same families, dome and rim as the board.
  `ModeTile` and `ObjectiveTile` draw the four-tone tile the export shows; the falling mode's
  home tile draws three cells of a cluster, exactly as the export draws it.
- **One capsule per action, pills for state.** Actions are 56dp full-radius capsules; a
  score, a streak, a level or a reward is a pill (`GlassBadge`) or a `HeaderPill` — the home
  screen's best-score and level pills are `HeaderPill`, drawn as translucent glass with a
  jewel icon, the label and the value.
- **Cards divided by hairlines.** `GlassDivider` is the export's `divide-y` inside a card:
  settings rows, the mode cards' sections and the briefing tiles are separated by one 1dp
  illuminated hairline rather than by spacing alone.
- **A dock for navigation.** `HomeDock` is the export's bottom capsule: three tabs separated
  by hairlines, each a filled icon over its `labelSmall` name.

Two deviations are deliberate and documented at the screen that makes them: the home screen
keeps one entry to the full mode list (the export's grid has four tiles and the app has five
modes plus progress), and the mode cards state the player's own progress under each tagline
(the export has no such line, but a picker that hides progress is opened one mode at a time).
The export's photographic jewel cluster on the home screen is not reproduced — it is a bitmap
of a prop, and the screen draws its own glass instead.

Verified against the export: the token values and the component shapes. Not verified: how any
of it looks on a real screen — that still needs a device.



## The upgraded edition: colour and light

The fourth export keeps the layout and re-lights it. Everything below is in `GlassTheme.kt`
unless it is the cell itself, which is in `GlassSurface.kt`.

- **The canvas.** `Modifier.auroraBackground` is now `@Composable`: it loads the export's
  fantasy backdrop, cover-fits it, and lays four washes over it — a plum rectangle, a violet
  ellipse across the middle, the four nebula pools and a soft inner bloom — then draws the
  stars, whose positions, tints and sizes are data in `GlassStars`. The photograph is the one
  place a bitmap replaces a drawn gradient, because it is a horizon rather than a colour.
- **The panels.** `glassPanelBrush` is the export's `purple-glass`: lilac 34%, violet 24% and
  deep indigo 40% along one diagonal. The fill is its mid tone and the rim is near-white at
  84%, so a pane has a lit edge rather than a lavender one. Cards and pills catch the light
  along their top edge with a gloss drawn across their upper 45% and 38%.
- **The action.** `glassCtaBrush` is `purple-cta`: a lit lilac crown fading through violet
  to deep indigo, with a 2dp white rim, a 16dp glow and a 44% gloss, and a white label.
- **The cell.** `paintCell` draws the export's 4-facet pyramid: the family's three tones
  along the body's 155° diagonal, a four-quadrant conic bevel (bright top-left, shadowed
  bottom-right), the raised inner gem table at 19% inset with its own hairline and specular
  gleam, a near-white rim, the inner bottom-right shadow, and the jewel's own coloured glow.
  The jewel tones are the export's: sapphire #4CC3FF→#0E7BFF→#003CC2, ruby
  #FF5C8A→#F00C42→#9E0025, amber #FFEA59→#FFA200→#CC5C00, emerald
  #4AF788→#05C758→#007A33, amethyst #E879F9→#9D1EFF→#5806A8, cyan
  #6FF4FF→#00C8EA→#007494.
- **The board and its cues.** Wells are the export's recessed violet with a violet hairline;
  the board's panel is the tray gradient with a 2dp near-white rim; a valid drop is a green
  radial wash with a dashed rim and an invalid one the same in red; the falling ghost is a
  violet radial wash with a dashed lavender rim; a line about to clear gets a wide
  lavender-white halo behind its ring.
- **The type.** Every style carries the export's embossed drop shadow — two lines for the big
  type, one for the small — applied once in `GlassType`.

Not verified: how any of it looks on a device, and whether the photograph's own darkness sits
well under the plum wash. The light polarity keeps its own horizon — the export's ambient
backdrop at 28% pool strength — rather than the night photograph washed pale.



## UI corrections after the review

Six corrections to the presentation layer, all of them in the shared components rather than
per screen:

- **No white rims.** `glassPanelRim` is a violet matched to the panel's own fill (and a violet
  outline on the light polarity), and no pill, card, badge or modal draws a white border. Where
  a control needs an edge it uses that violet, and depth comes from a coloured shadow of the
  control's own light (`ambientColor`/`spotColor`) rather than a white drop shadow.
- **No white layer behind a card or a pill.** The white rim and the white gloss that read as a
  second shape behind every control are gone: the card gloss is a 10% sheen inside the card and
  the pill glosses are 18–28%, all of them inside their own bounds.
- **Readable modals.** `glassModalFill` is 97% opaque and `glassModalScrim` dims the board to
  62–72%, so pause, game over, results, achievements and the settings cards keep their text
  readable over whatever is behind them.
- **Theme keeps its colours.** The light polarity is the same violet game lifted a step —
  `LightPalette` is a tinted violet canvas with light ink, never a white app — so switching theme
  changes brightness rather than the palette.
- **The home screen fills the phone.** The scrollable content takes the height that is left and
  the dock is pinned beneath it, so the dock sits at the bottom of the screen instead of over
  empty space; the jewel cluster keeps its own 1200:896 aspect and bobs inside its box, so no
  block is cropped at the top; and the level pill pairs a 12sp label with a 16sp number.
- **Gameplay controls.** Undo and sound remain in the dock; the hint and the facet-symbol
  buttons are gone from the board (the facet setting stays in Settings), and the board is centred
  in the height above the tray so the screen no longer ends with a tray-height gap.

Not verified: how any of it looks on a device.



## Second review: one derivation, one layer

The second device test found that the corrections had introduced new inconsistencies of their
own. All six of them had the same root cause: a colour was written as a literal somewhere
instead of being derived from the palette.

- **One derivation.** `glassPanelFill`, `glassPanelBrush`, `glassPanelRim`, `glassWellFill`,
  `glassWellRim`, `glassTrayFill`, `glassTrayRim`, `glassGridFill`, `glassGridRim`,
  `glassModalFill`, `glassModalScrim`, `glassCtaBrush` and `glassPillBrush` are all now shades
  of `GlassPalette.background` — darkened for a card or a well, lightened for a rim, at different
  alphas. A card can no longer drift away from the canvas, in either polarity or under a future
  palette, because it has no colour of its own to drift to.
- **One layer.** The gloss canvases inside cards and pills, and the second coloured shadow behind
  icon buttons, are removed: a card is its panel gradient, a pill is its gradient, and an icon
  button is one disc. Nothing is drawn behind anything else.
- **The pause sheet keeps its colour.** `glassModalFill` is the panel colour at 97% alpha; the
  only value that changed since the previous version is the alpha, because the review asked for
  less transparency, not for another colour. `glassModalScrim` dims the board to 68–74%.
- **The light polarity is a step brighter, not another design.** `LightPalette` is the same
  violet family as the dark one, a few steps lighter, so the theme switch changes brightness
  rather than palette. (The first version was white; the second was too deep; this is the middle.)
- **The home art is one picture.** The wordmark's halo no longer breathes — that animation was
  what changed its colour while the screen scrolled — and its bottom edge fades into the cluster,
  which is tucked 26dp up under it, so the two renders meet. The tagline moved beneath the pair.
- **The board, the drawer and the scoreboard are one set.** The board sits on the drawer, so the
  gap that was between them is above the board instead; the drawer is 120dp tall with 96dp slots
  and 76dp glyphs, so its pieces are larger; and the scoreboard is the same panel, at the same
  shape, rim and gradient, with its values at 28sp (18sp in the falling mode's narrow rail).

Not verified: how any of it looks on a device.
