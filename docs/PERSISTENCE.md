# Persistence

## What is stored

| Data | Where | Written |
| --- | --- | --- |
| Live game position | DataStore, one string | After every move |
| Best score, games, lines, shards | DataStore scalars | At the end of a run |
| Journey progress and stars | DataStore, one `id=stars` string | On level completion |
| Daily scores and streak | DataStore, one `date=score` string | On daily completion |
| Settings | DataStore booleans | On change |

Nothing leaves the device. There is no cloud save, no account and no network permission.

## The save string

Produced by `StateCodec`, versioned, line-based, dependency-free:

```
GBSAVE 1
<config line>
<state line>
U <undo snapshot line>
U <undo snapshot line>
```

The config line carries mode, board size, seed, undo allowance, move limit, objective,
specials weights, preset cells, level id and titles. The state line carries the board's 64
raw cell ints, the three dock slots, score, combo, best combo, moves, lines, cells cleared,
per-colour tallies, undo credits, status, RNG state and the next piece id.

Three properties matter and are tested:

- **Exact.** A restored state equals the original by value, including the dock and the undo
  stack.
- **Continuous.** The RNG state is saved, so the *next* pieces after a restore are the same
  ones the player would have seen.
- **Total.** Every rule datum lives in the cell encoding, so cracks, materials and colours
  survive with no parallel structure to keep in step.

## Failure handling

A malformed, truncated or future-versioned save raises `SaveFormatException`. The repository
catches it, discards the save and reports it rather than loading half a board. There is no
partial restore.

## Lifecycle

- The position is written after every single move, not on pause or on exit, so a `kill -9`
  costs at most the move in progress.
- `android:configChanges` keeps the Activity alive across rotation, and the view model
  survives configuration changes regardless.
- On restart the home screen offers **Resume game** when a valid save exists.
- The Activity is locked to portrait; the layouts are built for a fluid vertical grid.

## Schema evolution

The version field is a hard gate: an unrecognised version is rejected, never guessed at. A
future change adds a version and a decode path; it must not reinterpret an existing one, or
players lose the games they are in the middle of.
