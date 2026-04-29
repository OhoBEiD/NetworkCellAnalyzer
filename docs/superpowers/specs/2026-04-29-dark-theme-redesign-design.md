# Dark Theme Redesign — Design Spec

**Date:** 2026-04-29
**Scope:** Convert all app screens (Login, Register, Live, Stats, History) to a dark navy theme matching a provided reference image. Faithful translation: keep existing screen structures and tab navigation; restyle visuals.

## Goals

- Dark navy theme across every screen with white primary text and a single bright-blue accent.
- Match the reference image on the Live tab as closely as possible while preserving existing fragment structure, IDs, and code paths.
- Other screens (Login, Register, Stats, History, Header) inherit the same palette and component styling so the look is consistent.
- Minimal Java changes; the bulk of the work is in `res/values/colors.xml`, drawables, and targeted layout edits.

## Non-Goals

- No changes to API, sampling logic, history persistence, or stats calculations.
- No layout rewrites where not needed — keep current `fragment_*.xml` structures intact.
- No new screens.
- No backwards-compatible "light mode" toggle. The app becomes dark-only.

## Approach

**Token swap + drawable polish + targeted layout tweaks.**

1. Re-point existing color tokens in `res/values/colors.xml` to dark-theme values. Every layout that references these tokens picks up the new theme automatically.
2. Update existing drawables (`glass_card_bg`, `glass_input_bg`, `button_primary_bg`, `button_outline_bg`, `tab_underline_bg`, `status_dot_*`) for the dark look.
3. Add new drawables for the SeekBar play/pause thumb.
4. Targeted Live-screen edits: hide network-type pill and Last Updated pill; fold network type into Frequency Band label; wire SeekBar thumb to monitoring toggle.
5. Theme + status-bar update for dark system bar with light icons.

## Color Palette

Replace values in `res/values/colors.xml`. Token names stay the same so existing layout references keep working.

| Token | Old | New |
|---|---|---|
| `bg_primary` | `#FFF8FAFF` | `#FF0A1730` |
| `surface_card` | `#FFFFFFFF` | `#FF152A4A` |
| `status_bar` | `#FFF8FAFF` | `#FF0A1730` |
| `text_primary` | `#FF1A202C` | `#FFFFFFFF` |
| `text_secondary` | `#FF4A5568` | `#FFB8C7DF` |
| `text_muted` | `#FF718096` | `#FF7A93B8` |
| `divider` | `#FFE5E8EF` | `#FF1F3257` |
| `primary_blue` | `#FF0055FF` | `#FF3B7BFF` |
| `primary_blue_dark` | `#FF003DBF` | `#FF1E5BD9` |
| `primary_blue_soft` | `#FFF0F4FF` | `#FF1A2D52` |
| `success` | `#FF16A34A` | `#FF22C55E` |
| `bg_card` (legacy alias) | `#FFFFFFFF` | `#FF152A4A` |
| `accent` (legacy alias) | `#FF2A6BFF` | `#FF3B7BFF` |
| `dock_bg` (legacy alias) | `#FFFFFFFF` | `#FF152A4A` |

Network-type pills (`pill_5g`, `pill_4g`, `pill_3g`, `pill_2g`, `pill_unknown`), `warning`, and `danger` stay as-is — they retain enough contrast on the new dark surfaces.

Optional subtle gradient on `bg_primary` (top `#0A1730` → bottom `#08122A`) — implemented as a vertical-gradient drawable assigned to the root container of `MainActivity` and the auth activities. Subtle, not distracting.

## Live Screen (`fragment_live.xml`)

Top-to-bottom (structure unchanged; visibility / labels modified):

1. **Hero card** — `glass_card_bg`, padding 20dp.
   - "CURRENT OPERATOR" label (`text_muted`, 10sp, letter-spacing 0.1).
   - Operator value (white, 22sp Poppins Bold).
   - **`valueNetworkType` pill: `setVisibility(GONE)`** (kept in XML for safety).
   - "SIGNAL POWER" label (`text_muted`, 11sp).
   - Signal value: `primary_blue`, 44sp Poppins Bold; "dBm" suffix `text_muted`.
   - Signal quality sublabel: `text_muted`, 13sp.
   - `SignalBarsView`: filled bars `#FFFFFF`, last/unfilled bar `#7A93B8` at 40% alpha.

2. **SINR/SNR + Frequency Band row** — two side-by-side `glass_card_bg` cards.
   - SINR card: label `text_muted`, value white 26sp, "dB" suffix `text_muted`, status sublabel `text_muted`.
   - Frequency Band card: label `text_muted`. Value text now includes the radio technology prefix (e.g. `"NR-ARFCN 9000"` for 5G, `"LTE-EARFCN <n>"` for 4G, `"UARFCN <n>"` for 3G, `"ARFCN <n>"` for 2G, fallback `"Band <n>"`). Generated in `LiveFragment.java` based on the existing network-type signal.
   - Sub-frequency hint (`valueBandFreq`) stays as `text_muted`, 12sp.

3. **Cell Identifier card** — `glass_card_bg`, label `text_muted`, value white 22sp, chevron tinted `text_muted`.

4. **Last Updated pill** — `setVisibility(GONE)`. Block remains in XML.

5. **Reporting Interval card** — `glass_card_bg`.
   - Title white 15sp.
   - Interval value `primary_blue` 18sp Poppins Bold.
   - SeekBar: progressTint `primary_blue`, custom thumb (see drawables).
   - Min/max labels `text_muted` 11sp.

6. **UPDATE DATA NOW button** — full-width 52dp.
   - Background: `surface_card` fill, 1px `divider` border, 16dp radius (new `button_outline_bg` variant for dark).
   - Text: white, 12sp Poppins Bold, all-caps, letter-spacing 0.1.

## Other Screens

### Login (`activity_login.xml`) and Register (`activity_register.xml`)

- Background: `bg_primary` (dark navy via token swap).
- Logo + title: white. Subtitle: `text_secondary`.
- Field labels (USERNAME, PASSWORD, etc.): `text_muted`, letter-spacing 0.1.
- `EditText` fields use the updated `glass_input_bg` (dark fill + `divider` border). Input text white, hint `text_muted`, caret/highlight `primary_blue`.
- Primary button (`button_primary_bg`): solid `primary_blue` fill, white text, 16dp radius. Pressed → `primary_blue_dark`.
- Footer link ("Need an account? Register" / "Have an account? Log in"): `primary_blue`.
- Error text: `danger` red on dark holds AAA contrast.

### Stats (`fragment_stats.xml`, `stats_section.xml`, `stats_row.xml`)

- Section card backgrounds via token swap → `surface_card` (dark navy).
- Section titles white; row sub-labels `text_secondary`.
- Filter chips (`chip_toggle_selected_bg`, `chip_toggle_unselected_bg`): selected uses `primary_blue` fill + white text; unselected uses transparent + `divider` border + `text_secondary` text. (Drawables updated.)
- Network-type pills inside rows keep their existing colors.

### History (`fragment_history.xml`, `history_day_header.xml`, `sample_history_row.xml`)

- Background and rows pick up the new tokens automatically.
- Day header text white. Row cards: `surface_card` background.
- Timestamp + chevron tinted `text_muted`.

### Shared Header (`header_shared.xml`)

- Container background: transparent (sits on `bg_primary`). Bottom divider redrawn to `divider` color.
- Logo (`ic_logo`) and `headerTitle` "Cell Analyzer" / app title: white.
- `headerProfileButton` icon tinted white via `ImageView`'s `tint` or by editing `ic_user` to use `currentColor`.
- `headerStatusDot`: `success` green when active, `text_muted` when off (drawable updates).
- `headerStatusLabel`: `text_secondary`.
- Tab strip: active text `primary_blue`, inactive `text_secondary`. `tab_underline_bg` is `primary_blue`.
- `headerTimerPill` (monitoring timer): keep `monitoring_pill_green_bg` unchanged.

## Drawables

| File | Change |
|---|---|
| `glass_card_bg.xml` | Solid `surface_card`, 1px `divider` stroke, 16dp corners, drop heavy shadow (rely on subtle border on dark). |
| `glass_input_bg.xml` | Same as above with 12dp corners. |
| `glass_button_bg.xml` | Flat `surface_card` plate, `divider` border, 16dp corners. |
| `button_primary_bg.xml` | Solid `primary_blue`, 16dp corners. Pressed selector → `primary_blue_dark`. |
| `button_outline_bg.xml` | Repurposed for the dark UPDATE DATA NOW button: `surface_card` fill + `divider` border + 16dp radius. (Pressed state: slight lighten.) |
| `tab_underline_bg.xml` | Solid `primary_blue`, 3dp height. |
| `status_dot_on.xml` / `status_dot_off.xml` | `success` and `text_muted`, circular. |
| `chip_toggle_selected_bg.xml` | `primary_blue` fill, no border, white text (text color in layout). |
| `chip_toggle_unselected_bg.xml` | Transparent fill, `divider` border. |
| `network_pill_bg.xml` | Unchanged. |
| `monitoring_pill_green_bg.xml` | Unchanged. |
| `last_updated_pill_bg.xml` | Unchanged (the pill is hidden, drawable left in place). |
| `header_bottom_divider.xml` | Use `divider` color. |
| `header_icon_ripple_bg.xml` | Subtle white ripple on dark (reduce alpha). |
| `bar_fill_bg.xml`, `bar_track_bg.xml` | Repoint to `primary_blue` and `divider`. |
| **NEW** `seek_thumb_pause.xml` | Layer-list: 28dp circle (`#FFFFFFFF` fill, 1.5dp `divider` stroke) with `ic_pause` centered, tinted dark navy. |
| **NEW** `seek_thumb_play.xml` | Same, with `ic_play` centered. |

## Code Changes

### `LiveFragment.java`

- On view created: `valueNetworkType.setVisibility(View.GONE)` and hide the Last Updated pill block (give the block an `android:id="@+id/lastUpdatedPill"` if it doesn't have one, then `setVisibility(GONE)`).
- When updating Frequency Band, prefix value with the radio-technology label from the existing sample (`NR-ARFCN`/`LTE-EARFCN`/`UARFCN`/`ARFCN`, fallback `Band`).
- Add a tap target around the SeekBar thumb (transparent overlay aligned with thumb position, or a `OnTouchListener` on the SeekBar that detects taps without drag) that toggles the existing monitoring start/stop. On state change, swap `seekInterval`'s `thumb` drawable between `seek_thumb_pause` (active) and `seek_thumb_play` (paused).
- Sync thumb drawable to monitoring state when the fragment resumes.

### `MainActivity.java` (and auth activities if they set the system bar)

- Set `getWindow().setStatusBarColor(...)` to `bg_primary`.
- Set `WindowInsetsControllerCompat.setAppearanceLightStatusBars(false)` so system icons render light on dark.

### `themes.xml`

- `android:windowLightStatusBar=false`.
- `android:statusBarColor=@color/status_bar`.
- `android:windowBackground=@color/bg_primary`.
- Keep parent theme; no other changes.

### `values-night/`

- Bring `colors.xml` in `values-night/` (if it overrides) into sync with the new dark values, or remove its color overrides so it falls through to the now-already-dark `values/colors.xml`. Will be checked during implementation.

### `SignalBarsView` (custom view in `ui/`)

- Update paint colors: filled = `#FFFFFFFF`, unfilled = `#7A93B8` at ~40% alpha (`Color.argb(0x66, 0x7A, 0x93, 0xB8)`).

### Vector drawable tints

- `ic_user`, `ic_chevron_up`, `ic_clock`, `ic_signal_bars` use `currentColor` (or `?attr/colorControlNormal`) so the layout's `tint` applies; otherwise set `android:tint` per usage.

## Risks and Mitigations

| Risk | Mitigation |
|---|---|
| Hardcoded color values in layouts (`#FFFFFF` etc.) bypass the token swap and look wrong on dark. | Sweep all layout XML for `#` literals; replace with token references. |
| `values-night` `colors.xml` already overrides tokens and conflicts. | Audit the file; align to new dark values or remove it. |
| Custom SeekBar thumb may need `setSplitTrack(false)` to render the pause icon cleanly over the track. | Set in code or XML attribute. |
| Tap-on-thumb toggle conflicts with drag gestures. | Distinguish via `MotionEvent` time / move distance threshold; treat as toggle only if no significant drag. |
| Hidden views (network pill, last updated pill) referenced by existing code paths break if those paths still try to update them. | `setVisibility(GONE)` only — keep IDs and update logic intact (cheap text writes to invisible views are fine). |
| `windowLightStatusBar=false` requires API level checks if `minSdk` < 23. | Already at sufficient API level (Android Studio default for new projects); confirm during implementation. |

## Out of Scope

- Light-mode toggle.
- Splash screen / app icon redesign.
- Animation / motion changes (slider thumb just swaps drawables; no transition animation).
- Reordering or restructuring the existing tab content.
- Changes to network sampling, persistence, server integration.

## Acceptance

- Live tab visually matches the reference: dark navy background, white operator name, blue `-49 dBm`-style value, white signal bars with one dim bar, two-card row (SINR + Frequency Band), Cell Identifier card, slider with circular play/pause thumb, flat dark "UPDATE DATA NOW" button, "Monitoring Active" status under header.
- No network-type pill on Live; no Last Updated pill on Live.
- Frequency Band card shows technology prefix (NR-ARFCN / LTE-EARFCN / etc.) plus the channel number.
- Slider thumb tap toggles monitoring; icon swaps between pause and play; green dot under header reflects state.
- Login, Register, Stats, History all render in dark theme with consistent palette and components.
- Status bar dark with light icons.
- No regressions in sampling, history, or stats logic.