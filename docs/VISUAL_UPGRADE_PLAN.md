# Glass Blast — Premium Visual Experience Upgrade

## Scope and protected behaviour

This work upgrades the presentation and usability of the existing Android game. The puzzle engine, piece generation, four-block behaviour, scoring rules, progression, persistence, game modes, drag/drop rules and existing interactions are out of scope and must remain unchanged.

The current source of truth is the latest Google Stitch export under `design/stitch_glass_blast_design_system_latest/`. Older exports are historical references only. The target is the Royal Purple Liquid Glass identity, but colour changes alone do not satisfy the quality bar.

## Visual quality target

Glass Blast should feel like a premium crystal-world puzzle game: richly lit, jewel-coloured, glossy, dimensional, carefully composed and easy to use. UI materials need visible construction (layering, bevels, specular highlights, controlled translucency, shadows and depth), not flat tinted cards.

## Experience areas

1. **Home / brand** — replace the current crown-and-orbit placeholder with a memorable faceted crystal centrepiece and a more deliberate brand composition.
2. **Gameplay HUD** — make score, best score, streak, combo and progress immediately legible, visually distinctive and trophy-inspired. Values must remain real game state.
3. **Board environment** — frame the board as the primary play surface; retain readable empty wells and high-contrast jewel blocks.
4. **Piece tray** — present the three existing pieces inside a constructed recessed crystal vault with individual compartments, illuminated rims and clear selected/used/dragging states. Preserve current hit targets and drag/tap behaviour.
5. **Achievements and results** — replace generic icon treatment with a consistent collectible medal/trophy language. Achievement unlocks must remain tied to actual earned events.
6. **All remaining screens** — mode selection, Journey, daily, Zen, pause, game over, settings and tutorial must share the same material, lighting, icon and spacing system.
7. **Accessibility and usability** — maintain readable contrast, minimum touch targets, safe areas, reduced-motion support and responsive layouts.

## Asset production strategy

Prefer a hybrid offline-friendly pipeline:

- Create original hero artwork, trophies, medals, decorative crystals and selected backgrounds as high-quality 3D assets in Blender.
- Use physically based materials, bevelled geometry, controlled studio lighting, HDRI illumination and multiple render passes where useful.
- Render transparent assets at appropriate resolutions and package them as local Android resources (WebP/PNG or vector where suitable); do not depend on remote image URLs at runtime.
- Evaluate Poly Haven and ambientCG for CC0 lighting environments and materials. Evaluate Kenney or other prebuilt packs only for supporting elements; do not let generic pack styling define the game.
- Prototype Filament only if pre-rendered artwork cannot meet the visual or interaction requirement. Do not migrate the app or replace Compose/game-engine architecture merely to obtain 3D assets.
- Record source, exact licence, attribution requirements, modifications and destination for every external asset. No asset is approved for commercial use until its individual licence is verified.

### Procedural Blender starter pipeline

A reproducible Blender script now lives at `tools/blender/render_glass_blast_assets.py`. It builds original faceted crystal geometry and renders three transparent PNG targets: the hero jewel cluster, a sculpted trophy and an achievement medallion. The geometry/materials are authored procedurally; the script does not embed third-party meshes or textures.

Run it from the repository root with Blender 4.2+:

```bash
blender -b --python tools/blender/render_glass_blast_assets.py -- --output-dir app/src/main/res/drawable-nodpi/generated
```

The current coding environment does not have Blender installed, so the script is committed as a reproducible production starter but its renders have **not** yet been generated or visually approved. Generated PNGs must be inspected before they are added to Android resources; do not ship unreviewed procedural output.

Licence research checkpoint:
- Poly Haven confirms its downloadable HDRIs, textures and models are CC0 and can be used commercially without attribution. <https://polyhaven.com/license>
- ambientCG assets are published under CC0 1.0. Verify the asset's own page/metadata when downloading and retain a local provenance record.
- Download and package assets locally. Do not make the game fetch art from a live asset API at runtime.

## Current implementation checkpoint

This branch begins the first visual pass:

- Replaced the simple crown/orbit home emblem with a layered faceted three-jewel cluster rendered in Compose.
- Rebuilt the piece dock as a recessed purple crystal vault with a heading, piece count and individual illuminated compartments. Existing piece data and drag/tap callbacks are retained.
- Upgraded the score HUD into a more dimensional purple glass trophy capsule with more prominent icon medallions and real score/best/streak values.
- Elevated the shared card component with a layered violet glass gradient, brighter multi-tone rim and deeper elevation; this carries the material treatment into mode, settings, journey, daily and other card-based screens without changing their actions or state.
- Refined the results reward presentation with jewel-lit gold star medallions and a distinct achievement-unlock panel. Stars and achievements still derive only from actual run results.
- Replaced the flat star row on the results screen with a custom-drawn dimensional gold-and-amethyst trophy. The result stats now also report the actual final clear streak; no best-streak value is invented or persisted.

CI checkpoint:
- Run #43 passed, including the engine tests, app tests and debug APK assembly, after fixing two Kotlin compilation errors from the first pass.
- Run #45 passed with the new Compose-drawn crystal trophy and results-screen integration; engine tests, app tests and debug APK assembly all succeeded.
- Commit 7135112 adds the final run-streak statistic and synchronizes this asset documentation. A fresh CI run is being triggered for that final checkpoint.

These are Compose-rendered material improvements, not the final Blender 3D asset pipeline. They must be visually reviewed on an actual device before being considered accepted.

## Acceptance gates

- No gameplay or engine behaviour changes.
- All displayed scores, streaks, achievements and piece counts use real state.
- Piece selection, dragging, dropping and tap-to-place remain functional.
- No clipping or overlap on supported screen sizes.
- Text remains readable on every translucent surface.
- No network access is required to load visual assets.
- CI passes; visual quality and touch usability still require physical-device review.
