# Special mechanics

Every mechanic here is independently testable, data-driven, and introduced by progression
rather than thrown at a new player. A first Classic game contains normal glass only.

## Materials

| Material | id | Rule |
| --- | --- | --- |
| Glass | 1 | Clears with its line. |
| Reinforced glass | 2 | Survives the first clear; the tempered frame strips and the cell stays. Breaks on the next clear through it. |
| Frosted glass | 3 | Thaws to clear glass when a piece is placed orthogonally beside it. |
| Prism glass | 4 | When cleared, shatters every block of its own colour on the board. |
| Explosive glass | 5 | When cleared, shatters the surrounding 3×3 block. |

Each material ships with its own visual layer (a dark inner bevel, an etched matte pane, a
conic spectrum, a hot core), its own sound, and its own scoring bonus.

## Prism Blast

**Activation:** the prism cell is part of a clear (a completed line, an explosive blast, or
another prism's pull).

**Effect:** every occupied cell of the prism's own colour shatters, anywhere on the board.

**Interactions:** pulled cells are queued, so a second prism of that colour also fires.
Colour matching is deliberately *not* a region — "all of this colour" is a rule a player can
predict at a glance, and an unpredictable blast is worse than no mechanic.

**Scoring:** the shattering is normal `pointsPerClearedCell`, plus 80 per activation.

## Explosive glass

**Activation:** the explosive cell is cleared.

**Effect:** the 3×3 block around it, subject to the board edge.

**Reinforced interaction:** an explosive blast strips a reinforced neighbour's frame instead
of destroying it. One blast, one layer.

**Scoring:** normal cell points plus 60 per activation.

## Glass Resonance

**Qualifying event:** a wave that shatters at least `resonanceCellThreshold` (4) cells.

**Effect:** every occupied orthogonal neighbour of a shattered cell gains one crack level.

**Cracking:** at crack level 1 the block is visibly fractured and still playable. At
`Cell.MAX_CRACK_LEVEL` (2) it shatters in the *next* wave of the same resolution, which can
quake again.

**Combination:** cracks accumulate across moves. A block cracked in one move and caught by a
quake two moves later breaks — that is the point of the mechanic.

**Termination:** waves are capped at 12. Every wave either removes cells or raises crack
levels, both monotonic, so the loop cannot cycle. A block that reaches maximum crack always
shatters in the following wave, so a resolution never leaves a "ripe" cell behind unless the
cap was hit.

**Scoring:** the shattered cells score normally; each break caused by resonance adds 30, and
each wave beyond the first adds 120 as a chain bonus.

## Deliberate simplifications

- Resonance propagates orthogonally only. Diagonal contact on a touch board is hard to read,
  and ambiguity in a mechanic that changes the board is a fairness cost, not a feature.
- Prism matches colour globally rather than by region, for the same readability reason.
- There is no material that affects *placement* rules. Materials change destruction only, so
  the placement preview stays a simple green/red contract.
