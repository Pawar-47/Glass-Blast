# Glass Cascade — the falling mode

Glass Cascade is the game's second way to play. Classic Blast asks you to place three
pieces into a board that never moves; Cascade asks you to steer a single piece downwards
while the board fills from below your hands. Both share the same board, the same glass
renderer, the same shatter animation, the same audio and the same save discipline. Neither
shares the other's rules.

The placement mode was not changed to make room for it. `GameMode.CASCADE` exists for
labelling and storage; the falling rules live in `com.glassblast.engine.fall` and never touch
`GameEngine`, `Resolver` or `PlacementRules`.

## The field

A Cascade field is an 8×8 (or 9×9) board of locked glass, plus the cells that are not
playable at all:

| Kind | Counts to a row | Cleared with its row | Can be entered |
| --- | --- | --- | --- |
| Empty | — | — | yes |
| Locked glass | yes | yes | no |
| Obstacle pane | **yes** | **yes** | no |
| Black hole | **never** | never | no |

Obstacles living *inside* the field rather than beside it is the same decision `Cell` makes
for cracks: one structure means a save, a snapshot and a line clear can never leave the glass
and the obstacles disagreeing about what is where.

Three rules follow from that table, and all three are pinned by tests:

1. **A pane counts towards its row.** A row of sealed panes is a full row and clears. Without
   this, any level with a wall of panes across the board would be permanently unsolvable, and
   the difficulty would come from an impossible board rather than from play.
2. **A row that crosses the void can never clear.** That is the whole cost of the black hole,
   and it is why every level with a void still leaves at least three clearable rows — checked
   by `CascadeLibrary.validationProblems()`.
3. **Clearing happens in place.** A cleared row does not collapse and nothing above it moves
   down. This is deliberate: the void and the pane layout are *authored positions*, and a
   collapsing board would slide them around under the player's hands. It also matches the
   game's own identity — Glass Blast shatters glass where it is.

## Gravity, without a clock

The engine never reads a clock. `CascadeEngine.advance(state, elapsedMs)` adds the elapsed
time to an accumulator carried *in the state*, and takes one gravity step for each whole
interval. Consequences worth stating plainly:

- A unit test plays a thousand rows of fall without sleeping, and every timing claim in
  `CascadeEngineTest` is exact.
- A restored save resumes with the same accumulator, so no time is lost or invented across a
  process death.
- A frame that arrives after a long stall is worth at most 200 ms (`MAX_ELAPSED_MS`), and a
  single call can never take more than 24 steps (`MAX_STEPS_PER_CALL`), so a stall cannot
  make the piece teleport to the floor.

The gravity curve is a table, not a formula: `CascadeSpeed.intervalsMs` runs from 1000 ms at
level 1 to 180 ms at level 20, getting strictly faster at every step. A table is reviewable
and exactly testable; a `pow()` expression is neither, and its rounding can differ between
platforms.

## Shapes and the bag

Seven shapes — bar, square, tee, two zigzags, jay and ell — each with four orientation
states precomputed from its own geometry through `PieceShape.rotateClockwise()`. A shape's
colour is fixed for the whole run, so a piece is recognisable after it locks and a colour
objective counts something a player can see.

The queue is a **seven-bag**: every seven pieces contain each shape exactly once. That is the
same fairness promise the placement generator makes in a different form — no shape is withheld
while another arrives four times — and it is deterministic from the saved RNG state. Rotations
are tried with a short, fixed kick list (in place, then sideways, then up one), so a turn is
never a surprise.

### Where a piece appears

A new piece appears in the **centre column if it fits**, then in the nearest column outward,
alternating left and right. It never appears overlapping anything, and a run ends only when no
column on the board can take the next piece at all.

That rule exists because of the void. The first version spawned in the centre column and ended
the run when that column was blocked, which meant a 5-tall bar dealt on a level with a central
void ended the run instantly with the board still half empty. A central void is a cost — the
rows through it can never clear — and it must not be an immediate loss, so the spawn searches
outwards. `CascadeLibrary.validationProblems()` now checks the weaker, correct property: every
shape has *somewhere* to appear on every level.

## Levels

`CascadeLibrary` holds twelve descents in teaching order:

| Level | Introduces | Speed |
| --- | --- | --- |
| 1 First Descent | the fall itself | 1 |
| 2 Falling Faster | speed alone | 3 |
| 3 Pillars | obstacle panes | 3 |
| 4 The Void | the black hole, alone | 4 |
| 5 Squeeze | a sealed wall | 5 |
| 6 Colour Rush | a colour objective | 5 |
| 7 Void Walls | void + panes | 6 |
| 8 Choke Point | narrow passages | 7 |
| 9 Speed Cut | speed alone, no obstacles | 9 |
| 10 Hollow Core | a 3×3 void | 9 |
| 11 Rush | fast + panes, score objective | 12 |
| 12 Final Descent | 9×9, void, panes, fastest | 14 |

No level introduces two unfamiliar mechanics at once: 1–2 are speed, 3 is panes, 4 is the
void, and 5–8 harden each of those on its own terms before 9–12 combine them.

`validationProblems()` is a structural test of the data, run by `CascadeLibraryTest`:

- nothing sits in rows 0 and 1, because a piece spawns there and a pane in the spawn band
  would end every run on its first piece;
- no cell is painted twice, and the void does not overlap a pane;
- at least three rows can ever clear, and every clearable row has somewhere to put glass;
- the starting speed is one the curve actually has, and a line target is not larger than the
  field could ever be made to clear.

## Scoring

`CascadeScoring` keeps every constant in a config: per landed cell, per soft and hard drop
cell, per line, a super-linear multi-line bonus, a combo bonus that rises and is capped,
per shattered cell, a per-pane bonus, and a level multiplier on the whole subtotal. Every
award is itemised into `ScoreLine`s, so the toast can say *why* points were earned, exactly as
the placement mode's award does.

## Saving

`CascadeCodec` records the logical position — the field's glass and panes, the piece in
flight, the queue and the remaining bag, the gravity accumulator, the RNG state and every
counter — in a versioned, line-based, dependency-free format. It refuses rather than draws:

- a version mismatch;
- glass sealed inside a pane or in the void;
- a piece that overlaps a filled cell or sits off the board;
- a truncated line.

The position is written after every lock, so the process being killed loses at most the piece
in flight. The tests decode a played-in game and replay it six pieces further, asserting the
same pieces, the same score and the same accumulator.

## Presentation

`ui/cascade/CascadeBoard` draws six layers and gets every rule from the field: empty wells,
panes (opaque, hatched, deliberately unlike glass), the void (dark core, slow swirl that stops
for reduced motion), locked glass through the same `drawGlassCell` as the placement board, the
rows that would clear (highlighted from the engine's own `rowsAtLanding`), the ghost, and the
piece in flight eased towards its next row by `dropProgress`.

Input is two-way, as in the placement table: drag horizontally to steer one column per cell of
travel, drag down to nudge, tap to turn, and exact buttons for left, turn, nudge, right and
drop. The buttons reverse for left-handed play.

`CascadeGameScreen` owns the one thing the engine cannot: the clock. A frame loop asks the
view model to advance gravity by the frame's delta, so a paused or finished run costs nothing.

## What is not here

Cascade has no undo. A falling position cannot be rewound without also unwinding the gravity
timing that produced it, and the mode offers pause and restart instead of a limited undo that
could disagree with the accumulator. It is listed as not implemented in `docs/TESTING.md` rather
than implied by a button that does nothing.

## The dock-sizing fix

The placement dock drew each piece with `fillMaxWidth().aspectRatio(width / height)`, so a piece
taller than it was wide was measured taller than its slot and clipped — and pieces were sized
differently from each other. `ui/game/DockSizing.kt` replaces that with arithmetic: one cell
size from the measured container and the piece's own span, then centred, with padding and gap as
fractions. A cell that fits always produces a glyph that fits, at any screen size, and the
property is tested on the JVM for every shape in the library from a 48 px slot to a 240 px one
(`app/src/test/.../DockSizingTest.kt`).


## The updated design's field and screens

The design system's second export fixes the falling arena at **8 columns by 12 rows**, with a
side pod column for next pieces, score and level, and a footer of four arcade tiles. That
shape is implemented rather than approximated:

- `CascadeConfig` carries `columns` and `rows` separately, so a field is not assumed square.
  The save format is version 2 and records both; a version 1 save is rejected cleanly.
- `CascadeBoard` derives one cell size from *both* axes, then sizes its frame as
  `cell × columns` by `cell × rows`, so a taller field is drawn whole instead of clipped.
- The falling screen is the design's layout: a "Falling Blocks" pill and a "Speed 1.4x" pill,
  the arena at two thirds of the width, a pod column of next / score / level tiles, and the
  four arcade tiles — left, rotate, right, and a filled primary hard drop.

Obstacle panes are authored in the **bottom rows** of the taller field. A pane under a piece
creates a well, and a well two rows deep can never be refilled; keeping every pane within
two rows of the floor bounds that cost to one row, which is the recurring risk a falling game
is allowed to have. The level data above obeys it, and `validationProblems()` does not have to
enforce what the authoring rule already prevents.

The **level briefing** (the design's screen 7b) is where a level explains itself: its chapter,
its objective, its obstacle — named and sized — and its reward, before the player starts. It is
a screen of its own rather than a dialog because the design gives it one, and because a level
that introduces a void should be able to say so without a timer running behind it.

Deleting a level's briefing from the flow is a one-line change: `CascadeScreen` opens the
briefing, and the briefing starts the level.


## The layout failure that hid the board

The falling screen once showed four enormous control panels and no board at all. The cause was
not transparency and not rendering: the control row had **no height**, and each control's inner
`fillMaxSize` took all of the remaining height. A Compose `Column` measures its non-weighted
children first, so the weighted arena above was then measured at zero height, the board's cell
size became zero, `CascadeBoard` returned early, and nothing was drawn — while the panels filled
the screen.

Three rules now hold, and each is a rule rather than a size that happened to work once:

1. **The footer has a fixed height** (48dp) and each control is a compact 48dp tile. Nothing in
   the footer may grow into the available space, and no button is stretched across the screen.
2. **The arena takes what is left**, through `weight(1f)`, and the board sizes itself from both
   axes. When a caller gives it no bounded height it falls back to the field's own proportions
   instead of measuring at zero, so the board cannot disappear again.
3. **The board is the largest element**: one row of header badges above it, a narrow column of
   pods beside it, one row of control tiles beneath it. In landscape the same three areas are
   used, so the board keeps the height and the pods keep their column.

The HUD carries the mode's real state and nothing else: score, stored best, level, lines
cleared, the speed multiplier and the next three pieces. The speed pill reads "Speed ×1.0" at
the first level — with an explicit times sign, because a small "1.0x" is easily misread as
"10x", which is what prompted the question about it. The multiplier is the ratio of the slowest
interval to the current one, so it is 1.0 at level 1 and rises with the level; nothing in the
engine starts a game at a high speed.


## The screen the mode is given now

The falling screen spends its space in exactly three places, and the board gets everything
that is left:

- **Top:** the same `ScoreHud` Classic Blast uses — score, stored best, the level inside the
  trophy cup, the combo, the lines cleared — followed by one compact row for the real speed
  multiplier, the next three pieces and pause. The HUD hides its milestone bar when a mode
  passes no milestone, so Falling Blocks shows the Classic scoreboard without a bar it could
  never fill.
- **Main:** the board alone, with no side column and no weight split. It is handed the whole
  remaining box and sizes its cells to the largest grid that fits inside it, so the playfield
  is the largest element on the screen by construction rather than by a chosen size.
- **Bottom:** five compact 48dp control tiles — left, clockwise, right, soft drop and hard
  drop — in a row that has a fixed height and can never grow into the board's space.

The field is **8 columns of 12 rows**, and the screen takes the board's size from the
layout rather than from the field: the board fills the height it is given, and the small
width it cannot use is inherent to a grid that is taller than it is wide.

A 10-column field was tried and reverted. It filled a portrait phone almost exactly, but a
ten-wide row needs ten cells to complete, and the simulation agent can no longer clear level
1's four lines on it — the level targets were balanced against eight columns. Widening the
field is therefore a balance change, not a layout change, and it is not made here.
