# Generator, solver and fairness

## The generator

Random draws are not enough. Three pieces drawn uniformly from 35 shapes will regularly
produce a set that cannot fit a half-full board, which reads as cheating even though it is
merely arithmetic.

`PieceGenerator.nextSet` therefore:

1. draws `candidateSets` (24) complete three-piece sets, weighted by the shape table and
   coloured so a set is rarely monochrome;
2. evaluates each candidate against the **real** placement rules on the **current** board;
3. rejects candidates where fewer than `minimumPlaceablePieces` (1) pieces fit;
4. among the survivors, prefers candidates where at least 2 pieces fit;
5. picks uniformly at random from that preferred pool.

If no candidate clears the bar, the board genuinely has nowhere to put a piece, and the pool
falls back to the candidates drawn — a set with nothing placeable, which ends the game. That
is the honest outcome, not a manipulated one.

The generator never reads the score, the session length, the elapsed time, or any advertising
state. It has no such inputs.

## Determinism

The whole RNG is one `ULong` (SplitMix64). The state after each deal is stored in
`GameState.rngState` and saved with the game, so:

- the same seed deals the same game;
- a restored game continues the *same* future sequence, not a new one;
- the Daily Challenge is identical for every player on the same version.

`mixSeed` derives independent streams where correlation would matter (daily seeds, level
seeds).

## The solver

`Solver` answers, exhaustively and exactly:

- `hasAnyMove(board, pieces)` — used for game over;
- `placementCount` — used by fairness analysis;
- `rankedPlacements` — every legal move scored by a one-ply heuristic, used by the simulation
  agents and by the in-game hint.

The heuristic rewards shattered glass, lines, chains and specials, and penalises isolated
single-cell holes. It is **one ply deep**. It does not search, and it is not a solver in the
constraint-satisfaction sense — it cannot tell you whether a position is winnable.

## What fairness does and does not mean

| Claim | Status |
| --- | --- |
| A generated piece never violates the placement rules | Guaranteed and tested |
| A dealt set contains at least one placeable piece whenever any candidate could | Guaranteed by the filter and tested |
| Game over is detected by checking every piece against every origin | Guaranteed and tested |
| Every game is winnable | **Not claimed.** A board can close through the player's own play |
| The generator gets stricter over time to force endings | **False by construction** |

## Simulation

`Simulation` plays complete games with a greedy one-ply agent, headlessly. It exists to
answer questions no single-function test can: does a game last? Does the shape mix drift?
Does a run reach a real ending?

**Read the numbers with the agent in mind.** A greedy agent is a weak player: it never plans
a setup, never preserves a corner, and never defers a clear for a bigger one. Its scores are
a floor, not a target. The tests therefore assert structural properties (games end, coverage
is broad, no shape dominates) rather than balance figures.

Known limits of the approach:

- A one-ply greedy agent cannot detect a position that is doomed but not yet stuck.
- Simulations use the same engine as play, so a systematic rule error would be invisible to
  them; only hand-worked unit tests can catch that.
- Difficulty is a human judgement. The simulation can show a board is *playable*; it cannot
  show that a level is *interesting*.
