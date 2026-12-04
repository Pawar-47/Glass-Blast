# Glass Blast

An original mobile block-puzzle game built around realistic coloured glass, precise
placement mechanics and satisfying glass destruction.

**Platform:** Android (native, API 26+)
**Stack:** Kotlin · Jetpack Compose · single Activity · MVVM · independent Kotlin puzzle engine
**Status:** Playable vertical slice — all five modes, the full rule set, glass rendering and
fracture, audio, haptics, persistence and settings are implemented. Built and verified so far
only by the compiler-free path described under [Status](#status).

## What makes it different

- Glass blocks that read as real glass: a tinted body gradient, a specular rim, an internal
  caustic sheen and a coloured shadow beneath — not a glossy plastic tile.
- Destruction rather than deletion: cleared blocks crack, fracture into irregular shards that
  keep their colour and catch the light, and tumble away.
- Simple to learn, strategically deep: three pieces at a time, full row/column clears, combos,
  and slow unlock of special glass.
- Five modes: Classic Blast, Falling Blocks (blocks fall from above on an 8×12 field),
  Glass Journey, Daily Challenge and Zen Glass.
- Fully offline. No accounts, no forced advertising, no unfair generation — the app declares
  no network permission at all.

## Repository layout

```
app/            Android application module (Compose UI, view model, DataStore, audio, haptics)
engine/         Pure-Kotlin puzzle engine: board, pieces, rules, clearing, scoring,
                generator, solver, fairness checks, special mechanics, save codec
design/         Google Stitch exports and the approved visual specification
docs/           Technical documentation (rules, architecture, scoring, testing, build)
```

The engine is presentation-agnostic and unit-testable without an Android device or emulator.
Core game rules never live inside Compose screens.

## Documentation

Start at [docs/](docs/). The rules are in [docs/GAME_RULES.md](docs/GAME_RULES.md), the
special mechanics in [docs/SPECIALS.md](docs/SPECIALS.md), the falling mode in
[docs/CASCADE.md](docs/CASCADE.md), and the reasoning behind the major technical choices in
[docs/DECISIONS.md](docs/DECISIONS.md).

## Design

Visual design is produced in Google Stitch. All exports are committed under `design/`, the
current ones in `design/stitch_glass_blast_design_system_latest/` and
`design/glass_blast_upgraded_screens/`, and both are implemented: the
Rich Luminous Royal Purple canvas with its violet, magenta and lilac pools, the translucent
royal-violet Liquid Glass panels with their illuminated lilac rims, the 3D faceted jewel blocks
with a 2dp catchlight and a 3dp shadow bevel, the score board, both level briefings, the
adventure map's connected path, the game-over and results celebrations, the daily board and the
zen flow counter. The token palette, typography, spacing, radii, motion tokens and the
per-colour facet glyphs all come from that specification.

Every screen now follows the export's own structure as well as its tokens: the two-line header
(a small eyebrow over the title) on the mode selection, settings, daily, map and briefing
screens; the crowned wordmark, the best-score and level pills, the 2×2 crystal mode grid and
the three-tab dock on the home screen; the stage-score and achievement cards on results; the
objective, move-limit and special-glass rows on the level briefing; and the facet-symbol and
music controls inside gameplay. Those deliberate deviations — the home screen keeps an entry to
the full mode list, and the mode cards carry the player's own progress — are stated in the
screen's own documentation comment.

The fourth export, the fifteen upgraded screens, is implemented on top of that: its jewel art
drawn as vectors (trophy, star, flame, treasure map, calendar, lotus, medal, play triangle),
its renders (the crowned wordmark, the jewel cluster and the fantasy canvas) and its lighting —
the pyramid-bevelled glass cell, the lilac-to-indigo panels with near-white rims, the glossed
capsules, the recessed violet wells and trays, the dashed placement and ghost cues, and the
embossed type. The screens and specification were taken from the AI Studio export into
`design/glass_blast_upgraded_screens/`, and the rest of that export was deleted. It has no
engine, no rules and no offline guarantee of its own: the engine, the tests, the audio and the
haptics are this repository's, and nothing from its prototype app was taken.

## Build

```bash
gradle :engine:test        # the rules, no Android SDK needed
gradle :app:assembleDebug  # debug APK
```

Requires JDK 17 and the Android SDK (compile SDK 35). `gradle-wrapper.jar` is not committed;
open the project in Android Studio, run `gradle wrapper` once, or use a local Gradle as CI
does. Full instructions, signing and the release checklist are in
[docs/BUILD.md](docs/BUILD.md).

CI (`.github/workflows/android.yml`) runs the engine unit tests, the app unit tests (the dock
sizing maths needs no device) and assembles a debug APK on every push, uploading the APK as a
workflow artefact.

## Status

Written and covered by engine unit tests — the tests are written but have not been executed
in the authoring environment, which has no JDK or shell. CI is the first real run.

- Board, pieces, placement rules, line clearing, specials, chain reactions, scoring, undo,
  generator, solver, all four placement modes, save/restore.
- Glass Cascade: the field with panes and the black hole, gravity driven by elapsed time, the
  seven-bag queue, rotation with kicks, locking, in-place clears, twelve levels, its own save
  format, and an agent that plays whole runs (see [docs/CASCADE.md](docs/CASCADE.md)).

Implemented but unverified without a device:

- The Compose UI, glass rendering, fracture animation, drag and tap placement, the synthesised
  sound effects, the CC0 *Heavenly Loop* music track, haptics, settings and lifecycle restoration.
- The trophy HUD, the celebration layer and the new move / milestone / achievement sounds,
  which are all UI and audio code with no test beyond the compiler.
- The dock glyph layout, which is pure arithmetic and has its own JVM unit test.

Not implemented:

- Instrumented UI tests, visual acceptance passes, release signing configuration.
- Undo in Glass Cascade: a falling position cannot be rewound without also unwinding the
  gravity accumulator, and the mode offers pause and restart instead.

The honest inventory is in [docs/TESTING.md](docs/TESTING.md).

## Licence

Not yet decided. All rights reserved until a licence file is added.
