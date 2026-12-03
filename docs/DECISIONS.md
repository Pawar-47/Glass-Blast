# Decision records

Short entries: context, options, choice, consequence accepted.

## D1 — Immutable board

**Context.** Undo, save/restore and the drag preview all need a previous position.
**Options.** Mutable board with an operation log and inverse operations; copy-on-write
immutable board.
**Choice.** Immutable. Every write returns a new `IntArray`.
**Consequence.** Snapshots are cheap enough (64–81 ints) that undo is a stack of whole states
and the preview can simulate freely. A mutable board would need an inverse for every rule,
which is exactly where subtle undo bugs live.

## D2 — Cracks stored in the cell

**Context.** Glass Resonance needs a per-cell 0–2 crack level that survives undo and loading.
**Options.** A parallel `IntArray` of crack levels; bits in the cell encoding.
**Choice.** Bits 8–9 of the cell.
**Consequence.** No second structure to keep in sync, and no way to desynchronise a save.
Cost: the encoding is slightly denser than it looks and is documented in `Cell`.

## D3 — No piece rotation

**Context.** Rotation doubles the vocabulary and the placements a player must consider.
**Options.** Free rotation; fixed orientation.
**Choice.** Fixed. Every launch shape has one orientation.
**Consequence.** The board stays readable, the generator's fairness filter stays cheap, and
balance is easier to reason about. The shape API supports rotation (`rotateClockwise`,
`rotationAllowed`) so this is reversible as an evaluated feature rather than baked in.

## D4 — DataStore, not Room

**Context.** Durable data is: settings, counters, two small maps, and one opaque save string.
**Options.** Room; DataStore preferences.
**Choice.** DataStore.
**Consequence.** No schema, no migration framework, no query layer for data that is always
read and written whole. If structured history (per-move telemetry) is ever needed, that is a
different store and a different decision.

## D5 — Hand-rolled save codec

**Context.** Losing a player's game to a deserialisation edge case is unacceptable, and the
codec sits in the critical path of every launch.
**Options.** kotlinx.serialization; hand-written line format.
**Choice.** Hand-written, versioned, dependency-free.
**Consequence.** ~280 lines to maintain, in exchange for: no plugin, no runtime reflection,
no library version to keep aligned, and a version gate that fails loudly instead of
reinterpreting an old save. The codec is directly unit-tested.

## D6 — Procedural audio

**Context.** The brief requires original, licensed-clear glass sounds and lists thirteen
categories, with independent music and effects settings.
**Options.** Commission or source samples; synthesise at first run.
**Choice.** Synthesise: sine partials for struck-glass tones, shaped noise for shatter, a
12-second pad for ambience, written once to a WAV in the cache.
**Consequence.** Zero licensing risk, zero media in the APK, and sounds that are
parameterised by the same code that describes the glass. Cost: they are synthesised rather
than recorded, and a professional sound designer would do better.

## D7 — No navigation library

**Context.** Eight screens, no deep links, no back stack beyond "go back".
**Options.** Navigation Compose; a sealed `Screen` plus `AnimatedContent`.
**Choice.** The sealed state machine.
**Consequence.** The entire flow is one readable file and one dependency fewer. If deep
links or nested navigation arrive, this is the first thing to replace.

## D8 — Game state decided last within a move

**Context.** A single move can complete an objective, empty the dock, and leave no legal
placement for the new pieces.
**Options.** Check each condition immediately after it could change; evaluate in a fixed
order.
**Choice.** Fixed order: place, thaw, resolve, score, advance dock, then decide status.
**Consequence.** The player is never punished by a refill check that fired before their
objective was credited. The order is documented and tested.

## D9 — Zen refreshes rather than ending

**Context.** Zen promises no game-over pressure, but the board can still fill.
**Options.** Soft-reset the board; declare a gentle ending; disable the mechanic.
**Choice.** Clear the two lowest rows and re-deal, up to three attempts, then empty the board
as a last resort.
**Consequence.** Zen is genuinely endless and never traps a player, at the cost of a small
rule exception in the engine. It is isolated in one function.

## D10 — Portrait, single Activity

**Context.** The design is a fluid vertical grid sized for 360–430dp widths.
**Options.** Support landscape and tablets with a second layout; lock portrait.
**Consequence of the choice** (portrait, `configChanges` declared): no rotation thrash, no
second layout to keep in sync, and the board always has the vertical room it needs. Tablets
render the same grid, larger. If landscape is required later, the layouts are all
`fillMaxWidth` + `aspectRatio`, so the work is contained.
