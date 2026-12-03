---
name: "Glass Blast — Crystalline Puzzle Design System"
description: "A tactile, light-forward mobile game design system built around realistic optical coloured glass, calm architectural surfaces, and Jetpack Compose-ready tokens."
---

## Overview

Glass Blast is a modern, vibrant mobile block-puzzle game built on an **iOS 27 Liquid Glass** visual identity, inspired by the polish and excitement of Tetris Classic and Block Blast while remaining unmistakably original. Rather than a plain white utility aesthetic, every screen floats over a rich, luminous deep-sapphire-to-aurora-indigo backdrop (`#0A1628` → `#162C4F`) where translucent frosted glass panels, illuminated specular edges, and glowing jewel-toned glass blocks refract light with physical depth.

## Colors

The primary theme polarity is **Rich Luminous Dark-Aurora** so that translucent Liquid Glass surfaces (`rgba(255, 255, 255, 0.14)` with `backdrop-filter: blur(28px) saturate(190%)`) and backlit coloured glass blocks shine like real crystal.

```yaml
colors:
  accent: "#38BDF8"
  success: "#34D399"
  warning: "#FBBF24"
  glass-ruby: "#F43F5E"
  glass-ruby-edge: "#FDA4AF"
  glass-ruby-deep: "#9F1239"
  glass-sapphire: "#3B82F6"
  glass-sapphire-edge: "#93C5FD"
  glass-sapphire-deep: "#1D4ED8"
  glass-emerald: "#10B981"
  glass-emerald-edge: "#6EE7B7"
  glass-emerald-deep: "#047857"
  glass-amber: "#F59E0B"
  glass-amber-edge: "#FDE68A"
  glass-amber-deep: "#B45309"
  glass-amethyst: "#8B5CF6"
  glass-amethyst-edge: "#DDD6FE"
  glass-amethyst-deep: "#5B21B6"
  glass-cyan: "#06B6D4"
  glass-cyan-edge: "#A5F3FC"
  glass-cyan-deep: "#0E7490"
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
    primary: "#38BDF8"
    on-primary: "#04243B"
    primary-container: "#0E4D64"
    on-primary-container: "#E0F2FE"
    secondary: "#7DD3FC"
    on-secondary: "#082F49"
    secondary-container: "#1E3A5F"
    on-secondary-container: "#E0F2FE"
    tertiary: "#FBBF24"
    on-tertiary: "#451A03"
    tertiary-container: "#78350F"
    on-tertiary-container: "#FEF3C7"
    error: "#FDA4AF"
    on-error: "#4C0519"
    error-container: "#881337"
    on-error-container: "#FFE4E6"
    background: "#0A1628"
    on-background: "#F8FAFC"
    surface: "#0A1628"
    surface-dim: "#060E1B"
    surface-bright: "#26487D"
    surface-container-lowest: "#081120"
    surface-container-low: "#10213D"
    surface-container: "#162C4F"
    surface-container-high: "#1E3A66"
    surface-container-highest: "#26487D"
    on-surface: "#F8FAFC"
    surface-variant: "#1E3A66"
    on-surface-variant: "#BAE6FD"
    outline: "#7DD3FC"
    outline-variant: "#38BDF8"
    inverse-surface: "#F8FAFC"
    inverse-on-surface: "#0A1628"
    inverse-primary: "#0284C7"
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

Hierarchy is expressed through **iOS 27 Liquid Glass Layering** over a luminous, pastel-tinted atmospheric canvas:

- **Atmospheric Canvas:** A soft, airy multi-point radial colour wash (ice cyan, sky sapphire, soft amethyst, and warm pearl) sits behind all UI so translucent frosted surfaces refract real colour instead of flat gray.
- **Liquid Glass Containers & HUDs:** Elevated cards, HUD bars, and modals use translucent white (`rgba(255, 255, 255, 0.68)`) with `backdrop-filter: blur(22px) saturate(175%)`, a crisp `1px` specular white rim (`rgba(255, 255, 255, 0.88)`), and diffused sea-glass ambient shadows (`0 10px 30px -8px rgba(0, 70, 89, 0.14)`).
- **Gameplay Glossy Glass Blocks:** Never flat or matte. Each occupied cell renders five optical layers: (1) translucent jewel body gradient, (2) a crisp curved **top-dome specular gloss** (`::before` covering the upper 42% in soft white sheen), (3) `1.5px` top-left specular rim highlight (`rgba(255,255,255,0.92)`), (4) internal diagonal caustic refraction, and (5) a coloured ambient glow shadow beneath the block.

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

Motion uses **Liquid Glass Spring Physics**—responsive, fluid, and tactile. Dragged pieces lift immediately (`80ms`) with a subtle scale-up and specular glint, snap into valid wells with an elastic spring settle (`160ms`), and line clears sweep a bright refraction shimmer before cracking and dispersing within `300ms`. All non-essential particles collapse to a clean opacity fade when `prefers-reduced-motion` is enabled.

```yaml
motion:
  state-change:
    duration: 110ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.8, 0.2, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.22, 1, 0.36, 1)
  surface-exit:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.4, 0, 1, 1)
  piece-pickup:
    duration: 80ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.9, 0.3, 1)
  piece-snap:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  line-clear:
    duration: 300ms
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
