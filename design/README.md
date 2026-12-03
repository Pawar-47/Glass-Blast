# Design

Google Stitch exports and the approved visual specification live here.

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
