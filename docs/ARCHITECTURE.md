# Architecture

## Module boundary

```
app/      Android: Compose UI, view model, DataStore, audio, haptics, lifecycle
engine/   Pure Kotlin/JVM: board, pieces, rules, clearing, scoring, generator,
          solver, specials, modes, simulation, save codec
```

`engine` has no Android dependency, no `android.*` import, no coroutine, no clock and no
I/O. Its Gradle module is a `kotlin("jvm")` library, so `./gradlew :engine:test` runs the
entire rule set on a desktop JVM in seconds — no emulator, no device, no flakiness.

The dependency arrow points one way: `app` depends on `engine`, never the reverse.

## Why the engine is separate

The single most expensive class of bug in a game like this is a disagreement between what
the player sees and what the rules do. Keeping every rule in a module that cannot reach the
screen removes the possibility structurally: the UI can only ask, never decide.

It also makes the hard parts testable. Chain reactions, reinforced glass, the generator's
fairness filter and the game-over sweep are all pure functions over immutable data, so they
are tested exhaustively rather than by playing.

## Data model

**`Cell`** — a value class over an `Int`: colour (bits 0–3), material (bits 4–7), crack
level (bits 8–9). A board is one `IntArray`. Cracks live in the cell, so saving, loading and
undoing never have to keep two structures in step.

**`Board`** — immutable. Every mutation returns a new board. At 64–81 cells, copying costs
less than the bookkeeping a mutable board would need for undo and preview. Equality is by
content, which is what makes "restore is exact" a testable statement.

**`PieceShape`** — data: an id, normalised cell offsets, a generation weight, a rotation
policy. The library is authored as rows of `#` characters in `ShapeLibrary`, so balance is
edited as a table.

**`GameState`** — the whole logical position: config, board, three dock slots, score, combo,
counters, undo credits, status, and the RNG state that continues the piece sequence.

**`GameSession`** — a `GameState` plus a bounded stack of previous states.

## State flow

```
Compose screen ──intent──▶ GameViewModel ──call──▶ GameEngine (pure)
      ▲                        │                        │
      └──── UiState ◀──────────┘◀───── MoveResult ◀─────┘
```

- `GameViewModel` holds one immutable `UiState` in a `StateFlow`.
- Intents (`place`, `undo`, `pause`, `startLevel`, …) are thin: they call the engine and
  republish the result.
- After every move the encoded session is written to DataStore. Nothing else is durable in
  the presenter.
- Sound and haptics are driven centrally in `GlassBlastApp` from the engine's own result
  object, so a screen cannot forget to play the right thing.

## Rendering boundary

Rendering reads `Board.cellAt(x, y)` and owns every visual concern. The glass material is a
drawing routine, not a data property — `GlassSurface` maps a `GlassFamily` (base, edge, deep)
plus a material to four optical layers. Adding a seventh colour is a palette entry; it does
not touch the renderer.

## Undo

Undo is a stack of whole previous states, not an inverse log of operations. A state is a
board and a few counters; the memory cost is trivial and the correctness guarantee is exact
— there is no way to restore a board without its combo, or to award a reward twice. Credits
are per-game and are consumed on use; Zen configures an unlimited allowance.

## Persistence choice

DataStore, not Room. Every durable record is a scalar or a small map written as a whole, and
the live position is one opaque string produced by the engine's own codec. A relational
database would add a schema and a migration story for no query benefit. The rationale for
the codec itself is in [PERSISTENCE.md](PERSISTENCE.md).

## Decisions worth questioning

Full records are in [DECISIONS.md](DECISIONS.md). The short version:

| Decision | Why |
| --- | --- |
| Immutable board | Undo and preview become free and exact |
| No rotation of pieces | Fixed orientation keeps an 8×8 board readable and the fairness maths honest |
| Fixed orientation as *data* | The shape API supports rotation so the decision can be revisited, not reversed by rewrite |
| Damage in the cell | Cracks survive save/load/undo with no parallel structure |
| One Activity, no nav library | Eight screens, no deep links; a sealed state machine is smaller than the dependency |
| Procedural audio | No licensing risk, no media in the APK, and glass tones are cheap to synthesise |
| Hand-rolled save codec | No serialisation library in the critical path of "did the player lose their game?" |
