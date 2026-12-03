# Glass Blast

An original mobile block-puzzle game built around realistic coloured glass, precise
placement mechanics and satisfying glass destruction.

**Platform:** Android (native, API 26+)
**Stack:** Kotlin · Jetpack Compose · single Activity · MVVM · independent Kotlin puzzle engine
**Status:** Project initialised — engine, gameplay systems and UI integration in progress.

## What makes it different

- Glass blocks that read as real glass: transparency, thickness, refraction, coloured
  edges and specular highlights — not glossy plastic tiles.
- Destruction rather than deletion: cleared blocks crack, fracture into irregular
  fragments and shatter.
- Simple to learn, strategically deep: three pieces at a time, full row/column clears,
  combos, and slow unlock of special glass.
- Four modes: Classic Blast, Glass Journey, Daily Challenge, Zen Glass.
- Fully offline. No mandatory accounts, no forced advertising, no unfair generation.

## Repository layout

```
app/            Android application module (Compose UI, view models, platform glue)
engine/         Pure-Kotlin puzzle engine: board, pieces, rules, clearing, scoring
              generator, solver, fairness checks, special mechanics (no Android deps)
design/         Google Stitch exports and the visual specification
docs/           Technical documentation (architecture, rules, scoring, testing)
gradle/         Version catalogue and wrapper
```

The engine is presentation-agnostic and unit-testable without an Android device or
emulator. Core game rules never live inside Compose screens.

## Documentation

See [docs/](docs/) for the product and gameplay specification, architecture overview,
game-state model, scoring specification, special-mechanics specification, generator and
fairness specification, testing strategy and build/release instructions.

## Design

Visual design is produced in Google Stitch. Exports are committed under `design/` and
implemented faithfully in the Compose UI; gameplay systems are built against the
documented layouts and states.

## Build

Build instructions will be documented in `docs/BUILD.md` once the Gradle project
scaffold lands. Local development requires JDK 17 and the Android SDK; nothing else is
required to run the engine tests.

## Licence

Not yet decided. All rights reserved until a licence file is added.
