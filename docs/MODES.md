# Game modes

All four modes run on the same engine. A mode is a `GameConfig`: board size, seed, undo
allowance, move limit, objective, specials profile and starting board.

## Classic Blast

Endless. No timer, no move limit, no objective. Three pieces at a time, normal glass only,
three undos per run. Ends when no piece fits. Personal best is kept.

## Glass Journey

Fourteen levels in `LevelLibrary`. A level is data: objective, move limit, optional preset
board, specials profile and star thresholds.

Objectives come in four kinds — reach a score, clear N lines, shatter N blocks of a colour,
or survive N moves — so new levels are a table entry rather than an engine change.

Materials are introduced in a fixed order: normal glass, then reinforced (level 4), frosted
(level 6), prism (level 8) and explosive (level 9). Resonance is not a material — it is
always available and becomes worth planning around from level 10, where the board starts
pre-cracked.

**Moves** are the failure condition: spend the budget without meeting the objective and the
level is lost. Winning awards up to three stars from the level's own score thresholds.

**Undo** costs two credits per level. Levels are reproducible: each derives its seed from its
own id, so replaying level 7 deals the same pieces.

Adding level 15 requires one entry in `LevelLibrary.levels` and nothing else.

## Daily Challenge

One puzzle per calendar day, generated entirely on the device:

```
seed = mixSeed(date.toEpochDay(), DAILY_SALT, RULES_VERSION)
```

Consequences worth stating:

- No network at any point. The app declares no `INTERNET` permission at all.
- Every player on the same rules version gets identical starting conditions.
- Bumping `RULES_VERSION` is the only legitimate way to change the puzzle for everyone.
- The date is displayed, so the player always knows which puzzle they are on.
- Scores are stored locally per date; a streak counts consecutive days played.

Replaying a day replaces that day's score.

## Zen Glass

No game over. When the dock cannot be placed, the two lowest rows breathe away and a fresh
dock is drawn, repeating up to three times; if the board is still unplayable the board
empties. Undo is unlimited.

This is a deliberate relaxation of the game-over rule rather than a separate game: the same
placement rules, the same clearing, the same glass.

## Mode reuse

Nothing in `GameEngine` branches on the mode except the Zen refresh and the objective check.
Everything else — placement, clearing, chains, scoring, the dock, the generator — is shared,
which is why a rule fixed once is fixed in all four modes.


## Falling Blocks

The fifth mode is the falling one: pieces enter from the top of an 8×12 field and the player
steers, turns and drops them. It is a separate engine (`com.glassblast.engine.fall`), a
separate map, a level briefing and a separate playfield, not a flag on the placement game, so
that nothing in Classic Blast had to change to make room for it. Levels, gravity, obstacles,
the black hole and the save format are documented in [CASCADE.md](CASCADE.md).

The other four modes are unchanged: the same board rules, the same generator, the same
specials, the same saves.
