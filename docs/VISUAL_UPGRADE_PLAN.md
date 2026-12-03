# Glass Blast — Premium Visual Experience Upgrade

## Scope and protected behaviour

This work upgrades presentation, visual assets and usability only. The puzzle engine, piece generation (including the existing four-block behaviour), scoring rules, progression, persistence, game modes, drag/drop rules, undo, audio and saved data are protected. Do not refactor or alter them as part of this phase.

The current visual reference is the latest Google Stitch export under `design/stitch_glass_blast_design_system_latest/`. The target is a premium Royal Purple / Liquid Glass crystal-world identity. Colour swaps, generic icons and flat primitive illustrations do not meet the quality bar.

## Visual quality target

The game should feel richly lit, colourful, glossy, dimensional and carefully composed while remaining easy to read and operate. Materials need visible construction: thickness, bevels, layered highlights, controlled translucency, reflection, refraction-like depth and deliberate shadows. Keep typography legible on every translucent surface.

## Experience areas

1. **Home / brand:** memorable crystal centrepiece and deliberate brand composition.
2. **Gameplay HUD:** clear score, best, streak, combo and progress hierarchy; values must remain real game state.
3. **Board environment:** board remains the primary play surface, with readable empty wells and high-contrast jewel blocks.
4. **Piece tray:** recessed crystal vault with individual compartments and clear available/selected/used/dragging states. Preserve hit targets and existing drag/tap behaviour.
5. **Results and achievements:** collectible trophy/medal language, with unlocks tied only to actual earned events.
6. **All remaining screens:** mode selection, Journey, daily, Zen, pause, game over, settings and tutorial should share the same material, lighting, icon and spacing system.
7. **Accessibility:** readable contrast, minimum touch targets, safe areas, responsive layouts and reduced-motion support.

## Asset production strategy

Use an offline-friendly hybrid pipeline:

- Original Blender artwork for hero assets, trophies, medals, decorative crystals and selected backgrounds.
- Procedural PBR geometry/materials, bevelled edges, controlled studio lighting and transparent render output.
- Package approved artwork as local Android resources. Never require remote image URLs at runtime.
- Poly Haven and ambientCG may supply CC0 HDRIs/materials after checking the relevant licence. Supporting asset packs must not define the game's visual identity; verify and record each individual asset's licence and attribution requirements.
- Do not migrate the app or replace Compose/game architecture to obtain artwork. Evaluate Filament only if a real interactive 3D requirement cannot be met by pre-rendered assets.

## Blender pipeline

Source: `tools/blender/render_glass_blast_assets.py`

Pipeline documentation: `tools/blender/README.md`

GitHub Actions workflow: `.github/workflows/render-blender-assets.yml`

The workflow renders three transparent PNG targets using Blender 4.2: the hero crystal cluster, trophy and achievement medal. **Important Android resource correction:** generated PNGs must be written directly into `app/src/main/res/drawable-nodpi/`; a nested `generated/` directory is not a valid Android drawable resource directory. The workflow has been corrected accordingly and now validates, uploads and commits the generated PNGs to this feature branch.

An earlier render set was generated and inspected. It proved the procedural pipeline, but the hero crystals lacked convincing optical depth and the trophy/medal still looked generic. Those renders are prototypes, not accepted final art. The corrected resource-path render must be inspected again at actual UI scale before integration. A successful render or build is not visual approval.

Run locally from the repository root:

```bash
blender -b --python tools/blender/render_glass_blast_assets.py -- --output-dir app/src/main/res/drawable-nodpi --resolution 1024
```

## Implementation checkpoint

The current feature branch includes:

- A Compose-rendered faceted multi-jewel home emblem.
- A recessed purple Crystal Vault tray with live piece count and individual compartments; existing piece data and callbacks are retained.
- A dimensional royal-purple score HUD using real score, best and streak values.
- A shared layered violet glass treatment for cards and controls across multiple screens.
- Refined results rewards and a custom Compose trophy; displayed stars and achievements derive from actual run results.
- A procedural Blender source pipeline and automated rendering workflow.

The Compose artwork remains a presentation prototype. Replace it selectively only after the Blender renders meet the quality bar. Do not integrate unreviewed renders just because the files exist.

## Validation checkpoint

- Android CI run **#64** passed on commit `748d297`: engine unit tests, app unit tests, compiler diagnostics, debug APK assembly and artifact upload.
- The subsequent changes correct the Blender output location and document the pipeline; they do not intentionally touch gameplay or app source.
- The corrected Blender workflow needs a fresh run and its resulting images need visual inspection.
- Physical-device visual, responsive-layout and touch acceptance remain outstanding.

## Acceptance gates

- No puzzle-engine or gameplay behaviour changes.
- Scores, streaks, achievements and piece counts remain sourced from real state.
- Piece selection, dragging, dropping and tap-to-place remain functional.
- No clipping, overlap or large unintended blank spaces on supported screen sizes.
- Text remains readable on translucent surfaces.
- Artwork loads locally/offline.
- CI passes after generated assets are added.
- Visual quality and touch usability are accepted by inspecting the actual app on a physical device.
