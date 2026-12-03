# Glass Blast — Android Engineering Handoff (iOS 27 Liquid Glass Edition)

## 1. Visual Identity & Theme Polarity
- **Primary Canvas Polarity:** Rich Luminous Dark-Aurora (`dark-surface: #0A1628`) with 4-corner radial aurora pools (Cyan, Amethyst, Sapphire, Emerald/Amber) so translucent frosted Liquid Glass panels and backlit crystal blocks shine with high contrast.
- **Liquid Glass Surface Spec (Jetpack Compose / Android 13+ RenderEffect):**
  - Background fill: `Color.White.copy(alpha = 0.11f)`
  - Backdrop blur: `RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)` + saturation boost
  - Specular rim: `1.dp` top/left border `Color.White.copy(alpha = 0.28f)` + inner top highlight `0.42f`
- **Glossy Crystal Block Spec:**
  - Saturated jewel fills (`glass-ruby`, `glass-sapphire`, `glass-emerald`, `glass-amber`, `glass-amethyst`, `glass-cyan`)
  - `1.5.dp` top/left white rim + `42%` height glossy dome highlight gradient + optional colorblind-safe center geometric facet symbol.

## 2. Game Modes & Screen Inventory (15 Screens)
1. **Home Screen** (`screens/home/HomeScreen.html`) — Trophy summary card, glossy 2×2 jewel cluster, Play Classic CTA, All Game Modes (5), Daily Challenge entry.
2. **Game Mode Selection** (`screens/mode-selection/GameModeSelection.html`) — Classic Blast, Falling Blocks, Adventure Journey, Daily Challenge, Zen Flow.
3. **Classic Blast** (`screens/gameplay-classic/GameplayClassic.html`) — Trophy HUD, combo/streak badges, 8×8 board, 3-piece tray, Undo + Symbol/Audio toggles.
4. **Falling Blocks Mode** (`screens/gameplay-falling/FallingBlocksGameplay.html`) — 10×16 vertical gravity board, Next piece preview, Level/Speed HUD, Left/Rotate/Right/Hard-Drop arcade controls.
5. **Adventure Journey Map** (`screens/journey-map/GlassJourneyMap.html`) — Connected SVG progression path, chapter progress card, star counter, active stage node.
6. **Level Introduction** (`screens/level-intro/LevelIntro.html`) — Stage briefing, target block goals, Black Hole hazard callout, 3-star thresholds.
7. **Level Gameplay (Central Black Hole)** (`screens/gameplay-level/GameplayLevel.html`) — 8×8 board with non-placeable 2×2 Central Black Hole obstacle (`R4C4–R5C5`) + Frosted Ice objectives.
8. **Daily Challenge** (`screens/daily-challenge/DailyChallenge.html`) — Deterministic daily seed, mini puzzle preview, 7-day streak strip.
9. **Zen Flow** (`screens/gameplay-zen/ZenGameplay.html`) — Softer sea-glass aurora, no timer, Refresh Tray button.
10. **Pause Menu** (`screens/pause-menu/PauseMenu.html`) — Frosted modal with quick SFX/Music/Haptics pills.
11. **Game Over** (`screens/game-over/GameOver.html`) — Trophy celebration, Personal Best badge, Lines/Combo/Crystals summary.
12. **Results & Achievements** (`screens/results-achievements/ResultsAchievements.html`) — 3-star burst, crystal rewards, achievement unlock card.
13. **Settings** (`screens/settings/Settings.html`) — Audio, haptics, facet symbols, reduce motion toggles.
14. **Tutorial Onboarding** (`screens/tutorial/TutorialOnboarding.html`) — 3-step interactive drag-to-clear lesson.
15. **Special Glass & VFX Spec** (`screens/special-mechanics/SpecialGlassStates.html`) — Frosted, Armored, Bomb Prism, Rainbow Wildcard, Central Black Hole, and 4-step Shatter & Sparkle sequence.

## 3. Motion, Sound & Haptic Triggers
| Event | Trigger | Visual Motion | Sound / Haptic |
|---|---|---|---|
| Piece Pickup | `ACTION_DOWN` on tray | Scale `1.08x`, `-12dp` lift, `80ms` | Soft crystal click / `CLOCK_TICK` |
| Valid Snap | Drop on valid cells | Spring snap `160ms`, `0.34, 1.56, 0.64, 1` | Crisp glass clink / `CONFIRM` |
| Line Clear | Full row or column | `300ms` 4-step Flash → Fracture → Shards → Sparkle burst | Harmonic chord scaled by combo / `LONG_PRESS` |
| Black Hole Pull | Adjacent clear on Lv 14+ | Swirling violet accretion pulse `240ms` | Deep sub-bass shimmer |
