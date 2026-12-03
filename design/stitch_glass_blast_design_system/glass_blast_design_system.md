---
name: "Glass Blast — Crystalline Puzzle Design System"
description: "A tactile, light-forward mobile game design system built around realistic optical coloured glass, calm architectural surfaces, and Jetpack Compose-ready tokens."
---

## Overview

Glass Blast is an original Android block puzzle game whose identity rests on realistic optical coloured glass, satisfying crystalline destruction, and calm strategic clarity. Designed for players from children to mature adults, the interface rejects noisy mobile-game clutter, aggressive dark neon, and flat plastic tiles in favour of a bright, museum-like studio surface where translucent glass blocks command full visual attention.

The visual direction blends **Tactile Optical Glass** (visible transparency, bevelled thickness, specular rim highlights, internal light refraction, and coloured ambient shadows) with **Calm Architectural Minimalism** (generous breathing room, crisp 8px grid rhythm, and restrained motion). Every gameplay state pairs colour with distinct geometric internal facets and accessibility symbols so the board remains effortless to read across all lighting conditions and vision profiles.

## Colors

The palette pairs a cool, alabaster-frosted studio canvas (`#F8F9FB`) with deep sea-glass cerulean (`#004659`) for primary actions, slate-glass secondary controls (`#4B626C`), and warm amber-bronze (`#5F3503`) for milestone and trophy highlights.

The six **Glass Block Families** (`glass-ruby`, `glass-sapphire`, `glass-emerald`, `glass-amber`, `glass-amethyst`, `glass-cyan`) are tuned for rich jewel-like saturation without harsh neon glare. Each family defines a core body tint, a specular edge highlight, and a deep refracted base tone so engineers can render multi-layered optical glass in Jetpack Compose `Canvas` and `Brush`.

```yaml
colors:
  accent: "#0891B2"
  success: "#0D9488"
  warning: "#D97706"
  glass-ruby: "#E11D48"
  glass-ruby-edge: "#FDA4AF"
  glass-ruby-deep: "#9F1239"
  glass-sapphire: "#2563EB"
  glass-sapphire-edge: "#93C5FD"
  glass-sapphire-deep: "#1E40AF"
  glass-emerald: "#059669"
  glass-emerald-edge: "#6EE7B7"
  glass-emerald-deep: "#065F46"
  glass-amber: "#D97706"
  glass-amber-edge: "#FDE68A"
  glass-amber-deep: "#92400E"
  glass-amethyst: "#7C3AED"
  glass-amethyst-edge: "#C4B5FD"
  glass-amethyst-deep: "#5B21B6"
  glass-cyan: "#0891B2"
  glass-cyan-edge: "#67E8F9"
  glass-cyan-deep: "#155E75"
  light:
    primary: "#004659"
    on-primary: "#FFFFFF"
    primary-container: "#155E75"
    on-primary-container: "#DFF4FF"
    secondary: "#4B626C"
    on-secondary: "#FFFFFF"
    secondary-container: "#CEE6F2"
    on-secondary-container: "#1D333C"
    tertiary: "#5F3503"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FFDCBF"
    on-tertiary-container: "#4B2800"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F8F9FB"
    on-background: "#191C1E"
    surface: "#F8F9FB"
    surface-dim: "#D8DADC"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F2F4F6"
    surface-container: "#ECEEF0"
    surface-container-high: "#E7E8EA"
    surface-container-highest: "#E1E3E4"
    on-surface: "#191C1E"
    surface-variant: "#DBE4E9"
    on-surface-variant: "#40484C"
    outline: "#70787D"
    outline-variant: "#BFC8CC"
    inverse-surface: "#2E3132"
    inverse-on-surface: "#EFF1F3"
    inverse-primary: "#91CFEA"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#91CFEA"
    on-primary: "#003545"
    primary-container: "#155E75"
    on-primary-container: "#DFF4FF"
    secondary: "#B3CAD6"
    on-secondary: "#1D333C"
    secondary-container: "#364C56"
    on-secondary-container: "#CEE6F2"
    tertiary: "#FAB97D"
    on-tertiary: "#4B2800"
    tertiary-container: "#7B4C1A"
    on-tertiary-container: "#FFDCBF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#111415"
    on-background: "#E1E3E4"
    surface: "#111415"
    surface-dim: "#111415"
    surface-bright: "#373A3B"
    surface-container-lowest: "#0C0F10"
    surface-container-low: "#191C1E"
    surface-container: "#1D2022"
    surface-container-high: "#272A2C"
    surface-container-highest: "#323537"
    on-surface: "#E1E3E4"
    surface-variant: "#40484C"
    on-surface-variant: "#BFC8CC"
    outline: "#8A9296"
    outline-variant: "#40484C"
    inverse-surface: "#E1E3E4"
    inverse-on-surface: "#2E3132"
    inverse-primary: "#21667D"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

Glass Blast uses **Wix Madefor Display** for geometric, architectural headlines and titles, **Instrument Sans** for crisp, legible mobile body copy and controls, and **Spline Sans Mono** with `tabular-nums` for live score counters, move limits, and statistics so numbers never jitter as they increment.

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 30px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.15px
  title-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  score-lg:
    fontFamily: "Spline Sans Mono"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.5px
    fontFeature: "tnum"
  score-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: -0.25px
    fontFeature: "tnum"
```

## Layout & Spacing

The layout uses a **Fluid Mobile Grid** tuned for 360px–430px Android viewports with `16px` horizontal page margins, `48dp` minimum touch targets, and explicit respect for top status-bar and bottom gesture-bar safe areas. On the gameplay screen, the 8×8 glass board anchors the vertical center (~52% of viewport height) so the player's thumb never obscures the target placement zone.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy is expressed through **Tonal Surface Layering** combined with **Optical Glass Refraction**:

- **Studio Tray & Empty Cells:** Recessed slightly (`surface-container-low` and `surface-container`) with subtle inner top shadows so empty board slots read as carved frosted glass wells.
- **UI Cards & HUD Panels:** Elevated on `surface-container-lowest` (`#FFFFFF`) with crisp `1px` `outline-variant` borders and soft diffused shadows (`0 4px 16px rgba(0, 70, 89, 0.06)`).
- **Gameplay Glass Blocks:** Never flat. Each occupied cell renders four optical layers: (1) translucent tinted body gradient, (2) crisp `1.5px` top-left specular rim highlight (`rgba(255,255,255,0.72)`), (3) internal diagonal light caustic/refraction sheen, and (4) a coloured caustics drop shadow beneath the block so it sits physically proud of the board tray.

## Shapes

Corners follow a disciplined, friendly architectural curve: tight `6px` radii on individual 8×8 glass cells so their bevelled edges catch light cleanly, `16px` on board frames and mode cards, and pill (`9999px`) on primary Play actions.

```yaml
rounded:
  xs: 4px
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, tactile, and subordinate to input responsiveness. Dragged pieces lift immediately (`80ms`), snap into valid wells with a subtle spring settle (`140ms`), and line clears crack and disperse within `280ms` so the player can queue their next move without waiting. All non-essential shatter particles collapse to a clean opacity fade when `prefers-reduced-motion` is enabled.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
  piece-pickup:
    duration: 80ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  piece-snap:
    duration: 140ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  line-clear:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.22, 1, 0.36, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Calm, encouraging, and clear. Never scolding on game over, never hype-driven. Example: *"Clean clear — +120"* or *"New personal best"*, never *"INSANE MEGA BLAST!!!"*.
- **Capitalisation:** Sentence case for all labels, settings, and descriptions; Title Case only for proper game mode names (*Classic Blast*, *Glass Journey*, *Daily Challenge*, *Zen Glass*).
- **Terminology:** Consistently use *board*, *piece*, *line*, *combo*, and *shatter*. Never mix *tile*/*cube*/*brick* or *stage*/*mission*.
- **Button labels:** Direct verb phrases (*Play Classic*, *Resume Game*, *Play Again*, *View Journey*).
- **Numbers:** Always `tabular-nums` with comma thousands separators (`14,820`), never abbreviated (`14.8k`) on gameplay HUDs.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
- **Toggle** → `@components/toggle.html` — `toggle-standard`, `toggle-label`, `toggle-description`
