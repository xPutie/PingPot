# Design System: SIMFlow SMS

- **Category:** RPA / Automation Dashboard
- **Pattern:** Real-Time / Operations Landing
  - **Sections:** Hero (product + live preview or status) > Key metrics/indicators > How it works > CTA (Start trial / Contact)
  - **CTA Placement:** Primary CTA in nav + After metrics
- **Style:** Data-Dense Dashboard (`data-dense-dashboard`)
  - **Keywords:** Multiple charts/widgets, data tables, KPI cards, minimal padding, grid layout, space-efficient, maximum data visibility
  - **Best For:** Business intelligence dashboards, financial analytics, enterprise reporting, operational dashboards, data warehousing
  - **Effects:** Hover tooltips, chart zoom on click, row highlighting on hover, smooth filter animations, data loading spinners

## Color Palette
| Token | Hex |
|-------|-----|
| Primary / On Primary | `#0F172A` / `#FFFFFF` |
| Secondary / On Secondary | `#1E293B` / `#FFFFFF` |
| Accent (CTA) / On Accent | `#16A34A` / `#0F172A` |
| Background / Foreground | `#020617` / `#F8FAFC` |
| Card / Card Foreground | `#0E1223` / `#F8FAFC` |
| Muted / Muted Foreground | `#1A1E2F` / `#94A3B8` |
| Border / Destructive / Ring | `#334155` / `#DC2626` / `#FFFFFF` |

## Typography
- **Pairing:** Bold Typography Mobile (Inter Poster)
- **Heading:** Inter
- **Body:** Playfair Display
- **Mood:** bold typography, editorial, poster, near-black, vermillion, luxury, type-as-hero, manifesto, high-contrast
- **Google Fonts:** https://fonts.googleapis.com/css2?family=Inter:ital,wght@0,400;0,500;0,600;0,700;0,800;1,400&family=JetBrains+Mono:wght@400&family=Playfair+Display:ital@1

## Spacing (Standard)
`--space-xs: 4px` · `--space-sm: 8px` · `--space-md: 16px` · `--space-lg: 24px` · `--space-xl: 32px` · `--space-2xl: 48px` · `--space-3xl: 64px`

## Avoid (Anti-Patterns)
- Slow dashboards + decorative charts + hidden error states

## Active Constraints
- `bot-status-grid`
- `queue-depth`
- `process-flow`
- `exception-alerts`
- `roi-metrics`
- `virtualize-lists`