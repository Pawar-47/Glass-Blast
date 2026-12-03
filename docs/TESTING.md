# Testing strategy

## Layers

**1. Engine unit tests** (`engine/src/test`) — the bulk. Pure Kotlin, run on a desktop JVM
in seconds, no emulator. They cover every rule in [GAME_RULES.md](GAME_RULES.md) and
[SPECIALS.md](SPECIALS.md).

**2. Simulation tests** — whole games played by a headless greedy agent. They answer
structural questions (does a game end, does the shape mix drift, does the generator strand
an empty board) that no single-function test can.

**3. Instrumented tests** (`app/src/androidTest`) — not written yet. Touch accuracy, drag
handling and lifecycle restoration are exercised by hand; the harness is a task, not a
claim.

**4. Visual acceptance** — not done. The glass material and the fracture animation can only
be judged by looking at a running game, and this project was built without a device.

## What the engine tests actually assert

| File | Covers |
| --- | --- |
| `BoardAndPlacementTest` | Board model, bounds, immutability, content equality, 9×9, legal origins, preview/apply agreement, shape normalisation |
| `ClearingTest` | Single/double/simultaneous lines, cell accounting, reinforced hold and break, prism colour pull, explosive 3×3, quake cracks, quake threshold, chain termination, scoring formula, combo cap |
| `GameEngineTest` | New game, dock consumption and refill, sequence continuity across a save, illegal placement rejection, undo fidelity, undo credits, no double scoring, game over only when nothing fits, objectives, move limits, frosted thaw adjacency, hints |
| `GeneratorTest` | Reproducibility, three distinct instances, every piece placeable on an empty board, playable set on a crowded board, preference for playable sets, shape coverage, colour variety, specials profile, RNG continuation, honest candidate count |
| `SaveTest` | Exact round trip including undo stack, continuation after restore, undo after restore, level presets, title sanitisation, rejection of garbage/truncated/future saves |
| `ModesTest` | Level library validation, every level starts playable, unlock order, level reproducibility, classic has no limits, Zen never loses and has unlimited undo, daily seed stability and divergence, identical daily puzzle across engines, level ends on budget, interrupted level restore, preset painted, greedy classic completes |
| `SimulationTest` | Six full games complete with varied results, seed reproducibility, most games end on a full board, broad shape coverage, no shape dominates, Zen survives long, solver terminates on a nearly full board |

Design notes:

- Expectations are hand-worked consequences of the documented rule order, not recorded
  snapshots, so a deliberate rule change produces a readable failure.
- Statistical assertions are deliberately loose and are about *structure*, not balance.
- Fixtures build boards through the public API, so a test cannot use a shortcut production
  code lacks.

## Honest status

At the time of writing, the test suite compiles against the engine source as written but has
**not been executed** — this environment has no JDK, no Gradle and no shell. The first real
run is the CI workflow in `.github/workflows/android.yml`, which runs `:engine:test` and
`:app:assembleDebug` on every push.

Anything reported as "tested" in a commit message or a report means CI ran it green. Nothing
in this repository has been reported as tested on that basis yet.

## What passing tests would not prove

- That the game is fun, or that a level is interesting.
- That the glass looks like glass.
- That a drag reliably lands where the player intended on a 5-inch screen.
- That the audio does not sound cheap.

Those need a person, a device and a build. They are listed as outstanding in the release
report rather than glossed over.
