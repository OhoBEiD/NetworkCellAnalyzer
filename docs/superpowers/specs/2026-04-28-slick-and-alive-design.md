# Slick & Alive — Design

Date: 2026-04-28

## Goal

Add four reactive visual features so the Network Cell Analyzer feels alive in real time during the demo, plus three polish items for grading readiness.

## Visual features

### 1. Reactive wave background

- Reuse the existing (currently unused) `AnimatedWaveBackground` view.
- Add `setIntensity(float)` method clamped to `[0..1]`.
  - Amplitudes scale `×0.5` (calm) → `×1.5` (choppy).
  - Animation speeds scale `×0.5` → `×2.0`.
- `MainActivity` maps live `signalDbm` to *inverse* intensity:
  - `-50 dBm` (excellent) → intensity `0.0` (calm).
  - `-130 dBm` (terrible / no signal) → intensity `1.0` (choppy).
  - Update every 10 s when the live view ticks.
- The wave view becomes the **root layer** of `activity_main.xml` (behind the ScrollView). Cards keep their existing glass background and remain readable.

### 2. Signal-quality halo on cards

- New `HaloCardDrawable` (custom `Drawable`) that wraps the existing `glass_card_bg` and draws a soft 2 dp colored stroke + subtle outer glow.
- `ValueAnimator` interpolates the halo color between thresholds when set.
  - **Signal Strength card**: green ≥ −80 dBm; amber −100 to −80; red < −100.
  - **SINR card**: green ≥ 20 dB; amber 10 to 20; red < 10.
- Apply to **only those two cards** to avoid noise.

### 3. Pulsing upload indicator

- Replace the SYSTEM STATUS card content with three elements:
  - A small `PulseDotView` — custom view that does a single 600 ms ripple on `pulse()` call.
  - "✓ uploaded **N s** ago" — counter that ticks every second via `Handler`.
  - A short status line: network type + "Live · 10 s cadence".
- `MainActivity` registers a `BroadcastReceiver` for `CellSamplerService.ACTION_SAMPLE_POSTED`. On each broadcast: call `pulse()` and reset the seconds counter.

### 4. Animated network-type pill

- Replace the plain `valueNetworkType` TextView with a TextView styled as a rounded pill (`pill_bg` drawable + drawable tint).
- When the network type string changes, `ObjectAnimator` with `ArgbEvaluator` smoothly transitions the background tint over 400 ms.
- Color map:
  - `5G` → `#8B5CF6` (violet)
  - `4G` → `#3B82F6` (blue)
  - `3G` → `#A855F7` (purple)
  - `2G` → `#F59E0B` (amber)
  - `Unknown` → `#6B7280` (gray)

## Polish items

### 5. Pre-seeded demo user

- New `server/seed.py` script that uses `werkzeug.security.generate_password_hash` to insert a `demo`/`demo` user, idempotently (skip if exists).
- README documents that the grader can log in with `demo` / `demo`.

### 6. Sample-count header on stats sections

- Add a `sectionCount` TextView under the section title in `stats_section.xml`.
- Each renderer sets it: "**N samples in range**" or "no samples in range".
- Empty-state message stops looking like a server error.

### 7. Top-level README.md

- Single-file run guide at the project root:
  - MySQL install + schema load
  - Server venv + run command
  - Android emulator setup
  - Demo credentials
  - Architecture overview (ASCII diagram)
  - Screenshot placeholders for the report

## Out of scope (deferred)

- Splash screen choreography (#6 from the menu)
- Donut charts on stats (#7 from the menu)
- Live signal sparkline (#1 from the menu) — covered functionally by the wave + halo
- Tests (this is a demo project, not production code)
- i18n / accessibility passes

## Build order

1. `AnimatedWaveBackground.setIntensity` + wire into `activity_main.xml` and `MainActivity`
2. `HaloCardDrawable` + wire to Signal Strength and SINR cards
3. `PulseDotView` + SYSTEM STATUS rewrite + `ACTION_SAMPLE_POSTED` receiver
4. Network-type pill drawable + `ArgbEvaluator` animation
5. Sample-count row in `stats_section.xml` and renderers
6. `server/seed.py`
7. Top-level `README.md`
