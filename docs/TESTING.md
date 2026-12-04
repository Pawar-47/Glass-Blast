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
| `PlacementCoverageTest` | Every shape against an independent reference scan on ten boards (empty, scattered, several 3×3 regions, 2×3 and 3×2 holes, a 9×9 board): legal origins, counts and availability agree; 4/6/9-cell pieces; a checkerboard with 32 empty cells fits nothing; a near miss snaps to the nearest legal origin within one cell |
| `GameOverCheckTest` | `checkStatus` at entry: a paused save with a move resumes, a paused save without one ends, one unplaceable piece does not end the game while another fits, a 3×3 on scattered empties is a loss, the move that removes the last legal piece ends the game, an objective wins, a move limit loses, Zen refreshes, and forty fresh seeds open playable |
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

The suite is not run on the authoring device — that environment has no JDK, no Gradle and no
shell. Every real run is the CI workflow in `.github/workflows/android.yml`, which runs
`:engine:test`, the app's JVM unit tests and `:app:assembleDebug` on every push. Its results
are read back from the run page, so a compile error or a failing test is fixed rather than
assumed away.

What that means in practice: the code compiles and the tests pass as of the last green run,
and nothing here is claimed beyond that. Instrumented UI tests are still not written, and no
build from these commits has been installed on a device.

## What passing tests would not prove

- That the game is fun, or that a level is interesting.
- That the glass looks like glass.
- That a drag reliably lands where the player intended on a 5-inch screen.
- That the audio does not sound cheap, or that *Heavenly Loop* loops without a seam on a given
  phone's decoder.
- That a haptic strength is felt as the four intended levels on a given device's vibrator.

Those need a person, a device and a build. They are listed as outstanding in the release
report rather than glossed over.


## Glass Cascade

| Test | What it pins |
| --- | --- |
| `CascadeFieldTest` | A pane counts to a row and clears with it; a row crossing the void never clears; clearing is in place; content equality |
| `CascadeEngineTest` | Spawn and the spawn column, gravity per interval, the clamp after a stall, locking, four-row clears, pane destruction, hard and soft drop payment, the ghost, rotation and its kicks, walls, top-out, objectives, level-up, pause, determinism |
| `CascadeBagTest` | Every bag holds each shape once; reproducible from its seed; different seeds differ |
| `CascadeLibraryTest` | All twelve levels structurally valid; spawn band clear for every shape; the speed curve tightens; the void is taught alone; stars ascend |
| `CascadeSaveTest` | A played game round trips exactly; a restored run deals the same pieces and keeps its accumulator; corrupt fields, off-board pieces and truncation are rejected |
| `CascadeSimulationTest` | A heuristic agent plays whole runs: it clears lines on an empty field, completes level 1, scores more over a longer run, speeds up as lines accumulate, plays the same run for the same seed, and keeps every level legal (no glass in a pane or the void, nothing off the board) |

`CascadeSimulationTest` states its own limits: the agent does not look ahead at the queue,
plans one piece at a time, cannot turn a piece whose kicks are blocked, and on a level with
obstacle panes it can bury a well by resting a wide piece on a pillar — a real player
mistake rather than a broken board. So it is only credited with clearing lines on an empty
field and with keeping every level legal; the obstacle levels are validated structurally by
`CascadeLibraryTest`, which proves properties an agent cannot.

## App unit tests

`app/src/test/.../DockSizingTest.kt` runs on the JVM with no device: the dock glyph maths is
pure arithmetic, so every shape in the library is checked against slots from 48 px to 240 px for
fitting, padding, centring, consistent cell size, and the exact overflow that was reported.

`app/src/test/.../PreviewPlacementTest.kt` covers the drop resolver at the board's own pixels:
a tap on a 3×3 hole lands there, a tap inside the hole snaps into it, a tap two cells away is
not moved across the board, 2×2 and 2×3 holes take their own rectangles, a drag centres the
piece, the cell is read from the board's padding rather than a fraction of a cell, and an edge
drop stays on the board.

`app/src/test/.../HapticPatternTest.kt` covers the haptic patterns, which are pure data in
`HapticPatterns`: every event at every strength is short (under 400 ms), even, inside the 0–255
amplitude range, unique per event, and monotonic in strength; celebrations grow with the tier; a
bigger clear hardens without lengthening; and an out-of-range stored index falls back to Medium.
What it cannot show is how a device plays a pattern — that needs the phone.
