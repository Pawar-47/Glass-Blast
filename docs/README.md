# Documentation

Technical documentation for Glass Blast. Each document is written as the corresponding
system is built, and updated when the system changes — not drafted speculatively ahead
of the code.

## Planned documents

| Document | Contents | Status |
| --- | --- | --- |
| `PRODUCT.md` | Vision, audience, modes, feature scope, non-goals | Planned |
| `ARCHITECTURE.md` | Module boundaries, engine/UI split, state flow, major decisions and why | Planned |
| `GAME_STATE.md` | Logical state model, turn progression, undo snapshot contents | Planned |
| `BOARD_AND_PIECES.md` | Board model, cell model, shape library, rotation policy | Planned |
| `SCORING.md` | Scoring model, bonuses, configurable value table | Planned |
| `SPECIALS.md` | Prism Blast, Glass Resonance, reinforced/frosted/prism/explosive glass | Planned |
| `GENERATOR.md` | Candidate generation, solver, seeded determinism, fairness policy, known limits | Planned |
| `MODES.md` | Classic Blast, Glass Journey, Daily Challenge, Zen Glass | Planned |
| `RENDERING.md` | Glass material approach, fracture system, quality tiers, performance budget | Planned |
| `PERSISTENCE.md` | Save schema, versioning and migration, restoration guarantees | Planned |
| `TESTING.md` | Test strategy across engine, UI and device; simulation approach | Planned |
| `BUILD.md` | Toolchain, build, signing and release instructions | Planned |

## Decision records

Significant technical choices are recorded as short entries in `decisions/` — context,
options considered, choice, and the consequences accepted. Anything a reviewer would
reasonably question gets a record.
