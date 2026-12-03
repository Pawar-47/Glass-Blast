# Glass Blast — Android Engineering Handoff (Royal Purple Liquid Glass Edition)

## 1. Visual Identity & Theme Polarity
- **Primary Canvas Polarity:** Rich Luminous Royal Purple (`dark-surface: #13072B` → `#2E1563`) with soft magenta-pink and lavender atmospheric lighting, twinkling stars, and subtle purple horizon depth so translucent purple Liquid Glass panels and 3D faceted jewel blocks shine with high contrast.
- **Purple Liquid Glass Surface Spec (Jetpack Compose / Android 13+ RenderEffect):**
  - Background gradient: `Brush.linearGradient(listOf(Color(0xFF7C3AED).copy(alpha = 0.36f), Color(0xFF3B0764).copy(alpha = 0.54f)))`
  - Backdrop blur: `RenderEffect.createBlurEffect(24f, 24f, Shader.TileMode.CLAMP)`
  - Illuminated border: `1.5.dp` `Color(0xFFE9D5FF).copy(alpha = 0.42f)` + inner top specular highlight `0.45f`
- **3D Faceted Jewel Glass Block Spec:**
  - Distinct jewel fills (`glass-sapphire`, `glass-emerald`, `glass-ruby`, `glass-amber`, `glass-amethyst`, `glass-cyan`) — blocks retain their jewel hues against the unified purple UI.
  - `2.dp` top/left white catchlight bevel + `3.dp` bottom shadow bevel + diagonal facet sheen + `1.dp` inner crystal bevel frame (`inset 3.dp`).

## 2. Game Modes & Screen Inventory (15 Screens)
1. **Home Screen** (`screens/home/HomeScreen.html`) — Trophy summary card, 3D jewel 2×2 cluster, Play Classic CTA, All Game Modes (5), Daily Challenge entry.
2. **Game Mode Selection** (`screens/mode-selection/GameModeSelection.html`) — Classic Blast, Falling Blocks, Adventure Journey, Daily Challenge, Zen Flow.
3. **Classic Blast** (`screens/gameplay-classic/GameplayClassic.html`) — Trophy/Best/Streak purple glass capsule HUD, combo badge, 8×8 board, 3-piece tray, Undo + Symbol/Audio toggles.
4. **Falling Blocks Mode** (`screens/gameplay-falling/FallingBlocksGameplay.html`) — Vertical gravity board, Next piece preview, Score/Level/Lines side rail, Left/Rotate/Right/Hard-Drop arcade controls.
5. **Adventure Journey Map** (`screens/journey-map/GlassJourneyMap.html`) — Connected lavender SVG progression path, chapter progress card, star counter, active stage node.
6. **Level Introduction** (`screens/level-intro/LevelIntro.html`) — Stage briefing, target block goals, Central Black Hole hazard callout, 3-star thresholds.
7. **Level Gameplay (Central Black Hole)** (`screens/gameplay-level/GameplayLevel.html`) — 8×8 board with non-placeable 2×2 Central Black Hole obstacle (`R4C4–R5C5`) + Frosted Ice objectives.
8. **Daily Challenge** (`screens/daily-challenge/DailyChallenge.html`) — Deterministic daily seed, mini puzzle preview, 7-day streak strip.
9. **Zen Flow** (`screens/gameplay-zen/ZenGameplay.html`) — Softer lavender-purple calm atmosphere, no timer, Refresh Tray button.
10. **Pause Menu** (`screens/pause-menu/PauseMenu.html`) — Reference-matched frosted purple glass modal with glowing pause badge, quick SFX/Music/Haptics pills, and glossy Resume/Restart/Home buttons.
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
| Line Clear | Full row or column | `300ms` 4-step Flash → Fracture → Shards → Purple/Gold Sparkle burst | Harmonic chord scaled by combo / `LONG_PRESS` |
| Black Hole Pull | Adjacent clear on Lv 14+ | Swirling violet accretion pulse `240ms` | Deep sub-bass shimmer |
