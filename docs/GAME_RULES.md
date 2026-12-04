# Board, pieces, clearing and scoring

## Board

8×8 by default, 9×9 supported and used by one level. Sizes from 4 to 12 are accepted by the
model; nothing above the board's own dimensions assumes 8.

A cell is a packed `Int`:

| bits | meaning |
| --- | --- |
| 0–3 | colour id, 1–6, or 0 for empty |
| 4–7 | material id, 1–5 |
| 8–9 | crack level, 0–2 |

The board is immutable. Reads are `cellAt(x, y)`; out-of-bounds reads as empty so probes near
an edge need no guard. Writes return a new board.

## Pieces

Three slots. Each piece has one shape, one colour and one material for all of its cells.

The library is 35 shapes authored as character rows in `ShapeLibrary`, each with a generation
weight. Small flexible pieces are common; 3×3 blocks, five-long bars and the plus are rare.
Rotation is **not** applied: every launch shape is fixed-orientation.

`PlacementRules` is the single definition of "legal":

- every cell of the piece must be inside the board;
- every cell must be empty;
- the piece must be no larger than the board.

`PlacementRules.canPlace`, the generator's fairness filter, the placement preview, the
solver and the game-over check all call this one function.

## A move

The order is fixed and every step is a pure function:

1. **Place.** Write the piece into the cells the preview showed.
2. **Thaw.** Frosted glass orthogonally adjacent to a placed cell becomes clear glass.
3. **Resolve.** Find completed rows and columns on the board *after* placement; run the
   specials and chain reactions (see [SPECIALS.md](SPECIALS.md)).
4. **Score.**
5. **Advance the dock.** Null out the used slot; when all three are null, deal three more
   from the saved RNG state.
6. **Decide the status.** Objective met → won. Move budget spent → lost. Otherwise, if no
   piece in the dock has a legal origin → lost (Zen instead refreshes the board).

The status is decided last on purpose: a move can complete an objective and empty the dock
at once, and the player must be credited rather than caught by a refill check.

## Clearing

A full row or full column clears. If one placement completes several lines, **all** lines
are identified before the board is modified, so a simultaneous row-and-column clear counts
as two lines and the shared cell shatters once.

The resolver guarantees termination: it runs at most `ResolveRules.maxWaves` (12) waves, and
each wave strictly removes cells or raises crack levels, both of which are monotonic.

## Game over

Lost when **none** of the currently available pieces has a legal placement. Not when one
particular piece does not fit — the check sweeps every piece against every origin, and each
piece is tested by its own cell offsets, so empty cells that are not a hole for the shape do
not count as room.

The decision is made after every placement **and on entry to the game**: a restored save, a
resumed pause and a level that opens on a painted board are all resolved by
`GameEngine.checkStatus`, so a playing session can never hold a dock with no legal move. A
save written while the pause sheet was open restores as playing, and a restored position that
is genuinely stuck ends rather than waiting for a move that can never happen.

## Scoring

All values live in `ScoringConfig`. The default model:

| Event | Points |
| --- | --- |
| Per placed cell | 1 |
| Per shattered cell | 10 |
| Per cleared line | 100 |
| Multi-line bonus (2, 3, 4, 5+) | 60, 180, 400, 700 |
| Combo step (2nd, 3rd… capped at 8) | 50 each |
| Chain wave beyond the first | 120 |
| Prism activation | 80 |
| Explosive activation | 60 |
| Reinforced frame stripped | 20 |
| Resonance break | 30 |
| Board emptied | 500 |

Combo increments when a placement clears anything and resets to zero when it does not.
Every award is returned as an itemised `ScoreBreakdown`, and the HUD shows the largest line
plus the total, so the player can always see *why* the number moved.

## Undo

Undo restores the entire previous position: board, dock, score, combo, move count, colour
tallies and RNG state. It costs one credit; Zen has no limit. Because the restored state is
a complete snapshot and the RNG is restored with it, replaying the same move produces
exactly the same result — it cannot be farmed for a different deal.
