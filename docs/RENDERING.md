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
- **The trophy HUD** (`ui/game/ScoreHud.kt`). Score, stored best, level inside a drawn trophy
  cup, the combo multiplier, the consecutive-clear streak, the lines cleared and the next
  score milestone as a fraction earned. Every value is live: the mode-specific trailing value
  (moves left, or the daily best) is passed in rather than guessed, and a milestone the
  player has not reached is never shown as reached.
