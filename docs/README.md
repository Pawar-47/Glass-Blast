# Documentation

Technical documentation for Glass Blast. Each document describes a system that exists in the
code; where something is not yet built or not yet verified, the document says so rather than
describing intent.

| Document | Contents |
| --- | --- |
| [PRODUCT.md](PRODUCT.md) | Vision, audience, the core loop, fairness posture, non-goals |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Module boundary, data model, state flow, why the engine is separate |
| [GAME_RULES.md](GAME_RULES.md) | Board model, pieces, placement, clearing order, game over, scoring, undo |
| [SPECIALS.md](SPECIALS.md) | Prism Blast, Glass Resonance, and the five glass materials |
| [GENERATOR.md](GENERATOR.md) | Candidate generation, determinism, the solver, and what fairness does and does not mean |
| [MODES.md](MODES.md) | Classic Blast, Glass Journey, Daily Challenge, Zen Glass |
| [RENDERING.md](RENDERING.md) | The four-layer glass material, fracture, quality tiers, performance |
| [PERSISTENCE.md](PERSISTENCE.md) | What is stored, the save format, failure handling, lifecycle |
| [ASSETS.md](ASSETS.md) | Every asset, its source and its licence |
| [TESTING.md](TESTING.md) | Test layers, what is covered, what is explicitly unverified |
| [BUILD.md](BUILD.md) | Toolchain, commands, signing, release checklist |
| [DECISIONS.md](DECISIONS.md) | Decision records: context, options, choice, consequence |

## Reading order for a new engineer

PRODUCT → ARCHITECTURE → GAME_RULES → SPECIALS → then the file you were asked to change.

## Keeping these honest

A document that describes a feature which does not exist is worse than no document. When a
system changes, its document changes in the same commit. When something is outstanding — a
missing test, an unverified visual, an unimplemented mode — it is written down in
[TESTING.md](TESTING.md) rather than quietly omitted.
