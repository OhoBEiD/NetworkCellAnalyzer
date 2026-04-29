# Liquid Glass UI Redesign - Network Cell Analyzer

## Overview
Redesign the Network Cell Analyzer Android app with an iOS 26-inspired liquid glass aesthetic. The current flat Material Design cards will be replaced with translucent frosted-glass cards floating over a dark background with animated curved wave lines. Typography switches to Inter (SF Pro alternative).

## Background Layer
- Dark base color: `#0A0A0F`
- Custom View (`AnimatedWaveBackground`) drawing 3-4 thin bezier curves
- Wave colors: `#1A3A5A`, `#2A1A4A`, `#1A4A4A` at ~40% alpha
- Curves oscillate using sine-wave animation (slow, continuous, infinite loop)
- Each curve has different amplitude, frequency, and phase offset for organic feel
- Canvas-based drawing with `invalidate()` loop, targeting 60fps
- Anti-aliased paint with ~2dp stroke width

## Glass Cards
- Full-width, stacked vertically with 8dp gaps between cards
- No bottom dead space: ScrollView content fills available height
- Glass effect achieved via:
  - Background: `#FFFFFF` at 12% alpha (~`#1FFFFFFF`)
  - Border: `#FFFFFF` at 15% alpha (~`#26FFFFFF`), 1dp stroke
  - Corner radius: 20dp
  - Elevation: 0dp (no shadow, glass effect replaces depth cues)
- Implemented as CardView with custom background drawable (rounded rect shape with stroke)
- Padding: 16dp inside each card

## Typography
- **Font family**: Inter (bundled in `res/font/`)
  - `inter_regular.ttf`
  - `inter_medium.ttf`
  - `inter_bold.ttf`
- **Header** ("Network Cell Analyzer"): Inter Bold, 22sp, `#EEEEF0`
- **Subtitle** ("Realtime serving-cell inspection"): Inter Regular, 13sp, `#666670`
- **Card label**: Inter Medium, 11sp, uppercase, `#5A9A94` (desaturated teal), 1.5dp letter spacing
- **Card value**: Inter Medium, 17sp, `#EEEEF0`

## Refresh Button & Bottom Dock
- Bottom dock: glass panel matching card style (translucent gray, rounded top corners 20dp)
- Refresh button: pill-shaped (full rounded corners), glass fill matching cards
- Button text: Inter Medium, 14sp, white
- Refresh icon: tinted white
- Dock height: ~64dp, button centered inside

## Color Palette
| Token | Value | Usage |
|-------|-------|-------|
| bg_primary | `#0A0A0F` | Main background |
| glass_fill | `#1FFFFFFF` | Card/button fill (white 12%) |
| glass_border | `#26FFFFFF` | Card/button border (white 15%) |
| text_primary | `#EEEEF0` | Card values, header |
| text_secondary | `#666670` | Subtitle, muted text |
| accent_label | `#5A9A94` | Card labels (desaturated teal) |
| wave_blue | `#661A3A5A` | Wave line 1 |
| wave_purple | `#662A1A4A` | Wave line 2 |
| wave_teal | `#661A4A4A` | Wave line 3 |
| status_bar | `#0A0A0F` | Status bar color |
| nav_bar | `#0A0A0F` | Navigation bar color |

## Status Bar & Navigation
- Dark status bar matching background (`#0A0A0F`)
- Light status bar icons (windowLightStatusBar: false)
- Dark navigation bar matching background

## Layout Structure
```
FrameLayout (match_parent)
  +-- AnimatedWaveBackground (custom view, fills parent)
  +-- ScrollView (fills parent)
       +-- LinearLayout (vertical)
            +-- Header section (title + subtitle, 24dp top padding)
            +-- Card: System Status
            +-- Card: Operator
            +-- Card: Network Type
            +-- Card: Signal Strength
            +-- Card: Cell ID
            +-- Card: Timestamp
            +-- Bottom spacer (height of dock)
  +-- Bottom Dock (gravity: bottom)
       +-- Refresh Button (pill, centered)
```

## Files to Create/Modify
1. **Create** `res/font/inter_regular.ttf` - Inter Regular font
2. **Create** `res/font/inter_medium.ttf` - Inter Medium font
3. **Create** `res/font/inter_bold.ttf` - Inter Bold font
4. **Create** `res/font/inter.xml` - Font family XML
5. **Create** `java/.../AnimatedWaveBackground.java` - Custom wave animation view
6. **Create** `res/drawable/glass_card_bg.xml` - Glass card background shape
7. **Create** `res/drawable/glass_button_bg.xml` - Glass button background shape
8. **Create** `res/drawable/glass_dock_bg.xml` - Dock background shape
9. **Modify** `res/layout/activity_main.xml` - New layout structure
10. **Modify** `res/values/colors.xml` - New color palette
11. **Modify** `res/values/themes.xml` - Dark theme, Inter font
12. **Modify** `res/values-night/colors.xml` - Update dark colors
13. **Modify** `res/values-night/themes.xml` - Update dark theme
14. **No changes** to `MainActivity.java` (view binding IDs stay the same)

## Dark Mode Only
Since the liquid glass aesthetic requires a dark background, the app will use a forced dark theme. Both light and dark color files will use the same dark palette. `windowLightStatusBar` set to false in both themes.

## Performance Considerations
- Wave animation uses `Canvas.drawPath()` with hardware acceleration
- Only 3-4 paths redrawn per frame (lightweight)
- Animation paused in `onPause()`, resumed in `onResume()`
- No bitmap allocations in draw loop
