# Glass Blast — Android Jetpack Compose Engineering Handoff

## 1. Visual Identity & Art Direction
- **Brand Name:** Glass Blast
- **Core Pillar:** Realistic optical coloured glass + satisfying crystalline destruction + calm, approachable strategy.
- **Surface Polarity:** Light-forward **Alabaster Studio** (`#F8F9FB`) with tonal container steps (`#FFFFFF` lowest, `#F2F4F6` low, `#ECEEF0` standard, `#E1E3E4` highest) so translucent coloured glass blocks pop with natural depth without dark-neon glare.
- **No Forced Ads / Offline-First:** Zero interstitials, zero banner overlays over the board. All modes (including Daily Challenge via deterministic date-seeded PRNG) run 100% offline.

## 2. Complete Colour Token System
- **UI Roles (Light Mode):** `primary: #004659`, `on-primary: #FFFFFF`, `primary-container: #155E75`, `secondary-container: #CEE6F2`, `on-secondary-container: #1D333C`, `tertiary-container: #FFDCBF`, `on-tertiary-container: #4B2800`, `surface: #F8F9FB`, `surface-container-lowest: #FFFFFF`, `surface-container-low: #F2F4F6`, `surface-container-highest: #E1E3E4`, `on-surface: #191C1E`, `on-surface-variant: #40484C`, `outline-variant: #BFC8CC`, `error: #BA1A1A`.
- **Dark Mode (`Soft Dusk`):** `surface: #111415`, `surface-container-lowest: #0C0F10`, `surface-container-low: #191C1E`, `on-surface: #E1E3E4`, `primary: #91CFEA`, `on-primary: #003545`.
- **6 Optical Glass Families (Base / Specular Edge / Deep Shadow):**
  - **Ruby:** `#E11D48` / `#FDA4AF` / `#9F1239`
  - **Sapphire:** `#2563EB` / `#93C5FD` / `#1E40AF`
  - **Emerald:** `#059669` / `#6EE7B7` / `#065F46`
  - **Amber:** `#D97706` / `#FDE68A` / `#92400E`
  - **Amethyst:** `#7C3AED` / `#C4B5FD` / `#5B21B6`
  - **Cyan:** `#0891B2` / `#67E8F9` / `#155E75`

## 3. Optical Glass Block Rendering (`Canvas` / `Modifier.drawBehind`)
Every occupied 8×8 cell must render **four optical layers** (never a flat `Color` fill):
1. **Translucent Tinted Body:** `Brush.linearGradient` from `85%` alpha of the glass family base to `glass-*-deep` at bottom-right.
2. **Specular Rim Highlight:** `1.5.dp` top and left stroke in `Color.White.copy(alpha = 0.85f)` + `2.5.dp` bottom bevel edge in `Color.Black.copy(alpha = 0.24f)`.
3. **Internal Caustic Refraction Sheen:** Diagonal `135°` linear gradient overlay (`White 48% → 8% → Transparent → White 16%`).
4. **Coloured Ambient Drop Shadow:** Soft `4.dp` Y-offset shadow tinted by the block's deep hue (`alpha = 0.24f`).
5. **Accessibility Facet Symbol (Toggleable):** Centered `8.dp` vector glyph (`1.5.dp` stroke, `White 75%`): Ruby (Diamond), Sapphire (Filled Dot), Emerald (Rounded Square), Amber (Triangle), Amethyst (Hollow Square), Cyan (Hollow Ring).

## 4. Reusable Jetpack Compose Component Inventory
- `GlassPrimaryButton` (`minHeight = 48.dp–56.dp`, `CircleShape`, `primary` fill)
- `GlassSecondaryButton` (`CircleShape`, `secondary-container` fill, `outline-variant` stroke)
- `GlassIconButton` (`48.dp × 48.dp`, `12.dp` radius, `surface-container-lowest`)
- `GlassCard` (`16.dp` radius, `1.dp` `outline-variant` border, `surface-container-lowest`)
- `GlassBoard8x8` (`aspectRatio(1f)`, `24.dp` outer radius, `4.dp` cell gap, recessed `surface-container-low` wells)
- `GlassPieceDock` (3-column equal slots, `minHeight = 104.dp`, Idle / Active-Placing / Used states)
- `GlassModalDialog` (`24.dp` radius, `scrim` 35% backdrop, confirmation guard for Restart/Exit)
- `GlassSettingsToggleRow` (`minHeight = 48.dp–64.dp`, optional subtitle, `Switch` with `semantics`)
- `GlassBadge` (`CircleShape`, `status` / `numeric` / `success` / `dot` variants)

## 5. Special Mechanics State Machine
- **Prism Blast:** Multi-hue conic refraction; clearing in any line triggers a secondary colour-match shatter across the board.
- **Glass Resonance:** Tracks `crackLevel (0..2)`; neighbouring shatters increment crack fractures before breaking at level 2.
- **Reinforced Glass:** Double-tempered inner bevel (`2.dp` dark inner frame); first line clear strips reinforcement to standard glass.
- **Frosted Glass:** Matte etched overlay (`#DBE4E9` 88% alpha); adjacent piece placement thaws frost into clear glass.
- **Explosive Glass:** Glowing core icon; clearing in any line triggers a `3×3` radial shatter wave.

## 6. Animation & Interaction Specification
| Interaction | Duration | Easing | Reduced-Motion Fallback |
| :--- | :--- | :--- | :--- |
| Button Press | `100ms` | `EaseOut` (`scale(0.98f)`) | Instant opacity shift |
| Screen Transition | `240ms` enter / `160ms` exit | `CubicBezierEasing(0.2f, 0f, 0f, 1f)` | Crossfade `150ms` |
| Piece Pickup | `80ms` | `EaseOut` (`scale(1.08f)`, `-48.dp` Y thumb offset) | Instant highlight ring |
| Valid Snap Settle | `140ms` | `Spring(dampingRatio = 0.65f, stiffness = Medium)` | Instant placement |
| Invalid Return | `180ms` | `EaseOut` back to dock slot | Instant return |
| Line Clear (Single/Multi/Cross) | `280ms` | `CubicBezierEasing(0.22f, 1f, 0.36f, 1f)` (Crack → Fracture → Fragment) | `180ms` opacity fade |
| Combo / Chain Reaction | `340ms` | Staggered `40ms` per chain step | Instant badge update |
| Score Counter Tick | `220ms` | `LinearEasing` (`tabular-nums`) | Instant value update |

## 7. Responsive & Accessibility Rules
- **WindowInsets:** Respect `WindowInsets.safeDrawing` (status bar, display cutouts/notches, and gesture navigation bar) on all root `Scaffold` containers.
- **Board Sizing:** `Modifier.fillMaxWidth().aspectRatio(1f)` constrained so the 8×8 board occupies ~50–54% of viewport height on `390×884` and taller `20:9` phones, keeping the 3-piece dock and bottom controls visible without scrolling.
- **Left-Handed Mode:** Mirrors the drag thumb-offset vector from upper-left (`-24.dp, -56.dp`) to upper-right (`+24.dp, -56.dp`).
- **TalkBack:** Announce board coordinates (`"Row 4, Column 4, valid placement"`) and objective progress (`"Ruby Glass 7 of 12"`).
