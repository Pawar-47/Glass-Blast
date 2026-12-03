# Product and gameplay specification

## What Glass Blast is

An original Android block-placement puzzle. Three pieces at a time, an 8×8 board, and full
lines clear. Its identity is the material: coloured glass that transmits, refracts and
shatters, rather than opaque tiles that blink out of existence.

**Platform:** Android, API 26 and above.
**Stack:** Kotlin, Jetpack Compose, single Activity, MVVM, and a pure-Kotlin engine module
with no Android dependency.
**Connectivity:** none. The app declares no network permission.

## Who it is for

Children through mature adults, in short sessions. The first minute has to be
self-explanatory; the hundredth game has to still offer something to think about. Those two
requirements pull in opposite directions, and the resolution is in [SPECIALS.md](SPECIALS.md)
and [MODES.md](MODES.md): depth arrives by progression, never by surprise.

## What is deliberately not here

- No advertising of any kind, and no interstitials or banners over the board.
- No accounts, no sign-in, no cloud save.
- No timer in any launch mode.
- No "hint" sold back to the player, and no generator that quietly tightens when a session
  runs long.
- No energy system.

## The loop

1. Three pieces are dealt into the dock, each a single colour and a single material.
2. The player drags a piece onto the board, or taps a piece and then a cell.
3. The preview shows the exact cells the drop will fill, whether it is legal, and which
   lines would clear. The preview and the placement share one code path.
4. Completed rows and columns shatter. Special materials fire. Large clears crack their
   neighbours, and cracked glass shatters on the next quake.
5. Placing the third piece deals three more.
6. The game ends when no piece in the dock fits anywhere. Not when one piece does not fit.

## Fairness posture

Stated plainly because the alternative is a bad game:

- The generator draws 24 candidate sets and prefers sets whose pieces actually fit the
  current board. It does not know the score, the session length, or whether an advert is
  available.
- It does **not** claim every game is winnable. A board can close through the player's own
  decisions, and that is the correct end of a puzzle game.
- What it does guarantee is honest: a piece is never generated in a state where the rules
  say it cannot be placed, and the game-over check tests every piece against every origin
  rather than a sample.

See [GENERATOR.md](GENERATOR.md) for the algorithm and the limits of its claim.

## Modes at a glance

| Mode | Ends when | Undo | Introduces |
| --- | --- | --- | --- |
| Classic Blast | No legal move remains | 3 per run | Normal glass only |
| Glass Journey | Objective met, or moves spent | 2 per level | One material at a time, in order |
| Daily Challenge | No legal move remains | 2 per attempt | Normal glass; date-derived seed |
| Zen Glass | Never | Unlimited | Whatever the profile allows |

## Non-goals for this release

- No rotation of pieces. Fixed orientation is a balancing decision, not an omission; the
  shape API supports rotation so it can be evaluated later without a rewrite.
- No online leaderboards.
- No profile pictures, currencies or cosmetics beyond the glass itself.
