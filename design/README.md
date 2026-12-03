# Design

Google Stitch exports and the approved visual specification live here.

## The exports, in order

- `stitch_glass_blast_design_system/` — the first export.
- `stitch_glass_blast_design_system_updated/` — the second.
- `stitch_glass_blast_design_system_latest/` — the third, Royal Purple Liquid Glass.
- The fourth, the 15 upgraded screens, arrived inside the AI Studio export
  `glass-blast-dec-4-2026-1-25-48-am/`: its screens are the fifteen HTML files under
  `public/upgraded_screens/`, and its specification is
  `public/assets/aistudio/glass_blast_design_system_588b427f.md`. Its renders — the crowned
  wordmark, the jewel cluster and the fantasy backdrop — are in `app/src/main/res/drawable`
  and are listed in [docs/ASSETS.md](../docs/ASSETS.md). That export's own prototype app is
  not used: the game, its engine, its tests, its audio and its haptics stay this repository's.

## How to add a design

Drop the Stitch export into this folder — screenshots, a screen-by-screen PDF, an
exported HTML/`index.html` bundle, or plain images. Any of these work.

Suggested layout once the design arrives:

```
design/
  stitch/            raw Google Stitch export, unchanged
  screens/           one image per screen, named after the screen
  SPEC.md            written visual specification derived from the export
```

## What implementation needs from each screen

- Layout and hierarchy (what sits where, at what proportion).
- Colours (hex values) and where each is used.
- Typography: family, weight, size, letter spacing.
- Spacing and corner radii.
- Component states: default, pressed, disabled, selected, drag, invalid placement.
- Motion intent: what animates, on what trigger, roughly how long.
- Responsive behaviour: phone portrait, large phone, tablet.

Where a screen only shows a static mock-up, gameplay states that the design does not
cover (drag preview, line-clear flash, fracture, combo burst, pause, game over) will be
proposed in `design/SPEC.md` for approval rather than invented silently.
