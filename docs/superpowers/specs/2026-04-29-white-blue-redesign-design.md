# White/Blue Redesign — NetworkCellAnalyzer

**Date:** 2026-04-29
**Status:** Approved (brainstorm); ready for implementation plan

Restyle and partially restructure the Android app from its current dark "glass" theme to a white + light-blue theme inspired by user-supplied references. Replace the bottom dock with a top header + tab strip, fold `StatsActivity` into a single tab host, and add a new History tab backed by a new server endpoint.

Out of scope: `server/templates/admin.html`.

## Design tokens

### Colors (single light theme; both `values/` and `values-night/` resolve to these)

| Token            | Hex       | Use |
|------------------|-----------|-----|
| `bg_primary`     | `#F4F6FB` | Activity / fragment background (very light blue-gray) |
| `surface_card`   | `#FFFFFF` | All card surfaces |
| `primary_blue`   | `#2A6BFF` | CTA buttons, active tab underline, big metric values, 4G pill |
| `primary_blue_dark` | `#1F4FCC` | Pressed state, button border |
| `primary_blue_soft` | `#E8EDFF` | "Last updated" pill background, subtle highlights |
| `text_primary`   | `#0F1A33` | Headings and big values |
| `text_secondary` | `#5A6478` | Body copy |
| `text_muted`     | `#9AA3B5` | Labels (uppercase), placeholders, axis ticks |
| `divider`        | `#E5E8EF` | Hairlines, card stroke |
| `success`        | `#16A34A` | "Monitoring Active" dot, "Available" |
| `warning`        | `#F59E0B` | "Fair", 3G bar |
| `danger`         | `#EF4444` | 2G bar, "Stop Monitoring" pill |
| `pill_5g`        | `#8B5CF6` | 5G pill |
| `pill_4g`        | same as `primary_blue` | 4G pill |
| `pill_3g`        | `#F59E0B` | 3G pill |
| `pill_2g`        | `#EF4444` | 2G pill |
| `pill_unknown`   | `#9AA3B5` | Unknown network pill |

`status_bar` resolves to `bg_primary`. `windowLightStatusBar` is `true` so system icons go dark on the light bar.

### Typography — Poppins

Bundled as TTFs in `res/font/`:

- `poppins_regular.ttf` (400)
- `poppins_medium.ttf` (500)
- `poppins_semibold.ttf` (600)
- `poppins_bold.ttf` (700)

`res/font/poppins.xml` is the family. `Theme.NetworkCellAnalyzer` sets `android:fontFamily=@font/poppins`. Existing Inter files are left in place (no harm) but no view should reference them after this work.

Type scale:

| Role           | Family         | Size  | Use |
|----------------|----------------|-------|-----|
| Display value  | Poppins Bold   | 36sp  | Live signal `-98 dBm` |
| H1             | Poppins SemiBold | 22sp | Card titles ("Connectivity by Operator") |
| Title          | Poppins SemiBold | 18sp | Header app title |
| Body Strong    | Poppins SemiBold | 14sp | Big secondary values ("Band 3", "0.7 dB") |
| Body           | Poppins Regular | 14sp | Card body |
| Label          | Poppins Medium  | 11sp, letter-spacing 0.08 | "OPERATOR", "FROM" — uppercase |
| Caption        | Poppins Regular | 12sp | "1800 MHz", subtitles |

## Architecture

### Single Activity, three Fragments

`MainActivity` becomes the only post-login activity. It hosts:

- `header_shared.xml` (always visible)
- A `FrameLayout` content host that swaps between three Fragments:
  - `LiveFragment` — current live cell readings
  - `StatsFragment` — date-range aggregates
  - `HistoryFragment` — sample timeline
- A floating "Stop / Start Monitoring" pill (always visible while logged in)

`StatsActivity` and `activity_stats.xml` are deleted; their logic moves into `StatsFragment`.

The Fragment swap uses `FragmentTransaction.replace`, not a `ViewPager`, to keep state simple and the tab strip non-swipey (the references show a fixed underline tab bar, not swipable pages).

### Header (`header_shared.xml`)

Layout, top to bottom:

1. **Title row** (`64dp` tall):
   - Logo (`ic_logo`, 28dp blue triangle) at start.
   - "Network Cell Analyzer" (Title style) immediately after the logo.
   - When monitoring is active, a green pill `📞 mm:ss` overlaps the leading edge of the title (matches the reference); when monitoring is off, the pill is hidden and the title is fully visible.
   - Right side: `ic_refresh` icon button (40dp tap target) → triggers an immediate `/me/latest` pull and a stats reload on the active tab; `ic_user` avatar circle (32dp visual, 40dp tap target) → opens a `PopupMenu` anchored to the avatar with "Logged in as `<user>`" (disabled item) and "Log out".
   - **Session timer:** starts when `startMonitoring()` is called; stops and resets to `00:00` (hidden) when `stopMonitoring()` is called. Does not persist across process death (re-zero on app cold start; if monitoring was actually running via a sticky service, the timer re-zeros — the spec accepts this minor inaccuracy because course-project sessions are short and the service is normally started by the user post-login).
2. **Subtitle row** (`24dp`):
   - Green dot + "Monitoring Active" / red dot + "Monitoring Off" (color, label, and dot react to service state).
3. **Tab strip** (`48dp`):
   - Three equal-weight `TextView` tabs: Live · Statistics · History.
   - Active tab: `text_primary` text, 3dp `primary_blue` underline, animated slide between tabs.

### Floating monitoring pill

Rounded 40dp pill anchored bottom-end with 24dp margin. Two visual states:

- **Stop Monitoring** — `danger` background, white text, pause icon.
- **Start Monitoring** — `success` background, white text, play icon.

Tapping it toggles `CellSamplerService` and updates the header's "Monitoring Active/Off" subtitle and timer pill.

## Tab specs

### Live tab (`fragment_live.xml`)

Vertical stack (parent is a `ScrollView`):

1. **Hero card** — full width, ~160dp tall, white surface, 16dp radius, soft shadow:
   - Top-left column: `OPERATOR` label / `touch` value (Body Strong); `SIGNAL POWER` label / display-value `-98` + small ` dBm` suffix; quality word ("Excellent" / "Good" / "Fair" / "Poor") in the matching semantic color.
   - Top-right: round network-type pill (`4G` colored) and below it a `SignalBarsView` (custom view, 4 bars driven by dBm).
2. **Two-column row** — equal-weight cards, 8dp gap:
   - **SINR/SNR** card — label, value `0.7 dB`, status word ("Available" / "Marginal" / "Poor") in semantic color.
   - **FREQUENCY BAND** card — label, value `Band 3`, sub-caption `1800 MHz`.
3. **CELL ID card** — full width, label + value `1968136-147`. Right side: subtle up-arrow icon (decorative, hints at a tower).
4. **Last-updated pill** — 36dp tall, `primary_blue_soft` background, clock icon + uppercase label "LAST UPDATED" + value `26 Apr 2026 21:16:46`.
5. **Reporting Interval card** — title "Reporting Interval", right-aligned value `10s` (in `primary_blue`); horizontal `SeekBar` 10–60 step 5; min label "10s" / max label "60s". Persists to `SharedPreferences`.
6. **Refresh button** — outlined, primary-blue, full width, "REFRESH NOW". Calls `/me/latest` immediately and updates the hero card.

### Statistics tab (`fragment_stats.xml`)

Vertical stack:

1. **Date range + scope card** — full width:
   - Two columns: "FROM" label + outlined-blue date button; "TO" label + outlined-blue date button.
   - Scope chip toggle: `Mine` / `All`.
   - Big primary-blue **FETCH STATISTICS** button.
2. **Connectivity by Operator** — H1 title; rows of `■ <operator>` left, `<percent>%` right (Body Strong).
3. **Network Type Breakdown** — H1 title; one horizontal bar per network type (separate rows for 4G, 3G, 2G) with semantic color, percent label on the right and the network label colored on the left (matches the reference image).
4. **Avg Signal & SINR per Network Type** — H1 title; rows: `■ <network>`, then dBm and `| SINR: x dB` if present.
5. **Avg Signal Power per Device** — H1 title; rows: small green square + truncated device id (left), dBm (right).

All powered by the existing endpoints — no server change for Stats.

### History tab (`fragment_history.xml`)

Vertical stack:

1. **Filter bar card** — compact: From/To outlined date buttons, Mine/All chip toggle.
2. **Sample list** — `RecyclerView`, grouped by day with sticky-ish day headers (simple inline `TextView` between groups; no decorations needed).
3. **Sample row** (`sample_history_row.xml`):
   - Time (left, Caption).
   - Network-type pill (colored).
   - Signal dBm (Body Strong).
   - Cell ID (Caption, secondary color, ellipsized).
   - Operator (Caption, on second line).

## Behavioral changes

### Reporting Interval — functional

- New `SharedPreferences` key `sample_interval_ms` (default `10_000L`).
- `CellSamplerService.sampleTick`'s `postDelayed(this, …)` reads `prefs.getLong("sample_interval_ms", 10_000L)` instead of the constant.
- `LiveFragment` writes the pref and posts a local broadcast `INTERVAL_CHANGED`; the service registers a receiver that calls `handler.removeCallbacks(sampleTick); handler.post(sampleTick)` to re-arm immediately with the new value.
- The notification text is updated to read `Sampling cell every X s...` from the same pref.

### Stop / Start Monitoring

`MainActivity` exposes:

- `startMonitoring()` — `startForegroundService(CellSamplerService)`; updates pill + header.
- `stopMonitoring()` — `stopService(CellSamplerService)`; updates pill + header.
- A monitoring-state field cached in memory; broadcast `ACTION_SAMPLE_POSTED` is the heartbeat used to show "Monitoring Active" with a freshness check.

A "session timer" starts when the user manually starts monitoring. The timer pill `📞 mm:ss` is shown only while service is active.

### Profile dropdown

`PopupMenu` anchored to the header avatar. Items:

- `Logged in as <username>` (disabled label)
- divider
- `Log out` → existing `logout()` flow (stop service, clear token, jump to `LoginActivity`).

### History — new server endpoint

```
GET /api/samples?start=<iso>&end=<iso>&scope=mine|all&limit=<int>
```

- Auth required (same `@auth_required` decorator the other endpoints use).
- Server selects from the existing `samples` table (same source as the aggregates).
- Returns:
  ```json
  { "data": [
      { "id": 123, "ts": "2026-04-29T18:14:11Z", "username": "...",
        "device_id": "...", "operator": "touch", "network_type": "4G",
        "signal_dbm": -98.0, "sinr_db": 0.7, "frequency_band": "Band 3",
        "cell_id": "1968136-147" }
  ] }
  ```
- `scope=mine` filters by current user; `scope=all` returns rows from all users.
- Server orders by `ts DESC` and caps at `limit` (default 200, max 1000).
- `ApiService.java` adds `Call<SamplesListResponse> samples(start, end, scope, limit)`.

### Login & Register

Both screens get the new theme: white background, primary-blue button, Poppins. No structural changes — same fields, same flows.

## File-level impact

### Resources — modify
- `res/values/colors.xml` — replace tokens.
- `res/values/themes.xml` — light status bar, `windowLightStatusBar=true`, Poppins family.
- `res/values-night/colors.xml`, `res/values-night/themes.xml` — set to identical light values (force-light).
- `res/drawable/glass_card_bg.xml` → rewrite as flat white card with subtle stroke (real shadow uses `android:elevation` on the parent view, since stroke-and-shadow on a `<shape>` isn't a thing). File name retained to avoid touching every `@drawable/glass_card_bg` reference; semantically it's now a "white card" — that's an acceptable historical-name compromise.
- `res/drawable/glass_button_bg.xml` → outlined-blue button.
- `res/drawable/glass_input_bg.xml` → light input with border.
- `res/drawable/glass_dock_bg.xml` → unused, remove.
- `res/drawable/pill_bg.xml` → keep, swap fill to dynamic via `backgroundTint` (no longer hardcoded white).
- `res/drawable/bar_track_bg.xml` / `bar_fill_bg.xml` → light track + primary-blue fill.
- `res/drawable/ic_refresh.xml` → tint dark.

### Resources — add
- `res/font/poppins.xml` + 4 TTFs.
- `res/drawable/`: `card_bg.xml`, `button_primary_bg.xml`, `button_outline_bg.xml`, `chip_toggle_bg.xml` (state list), `pill_blue_outline_bg.xml`, `last_updated_pill_bg.xml`, `monitoring_pill_red_bg.xml`, `monitoring_pill_green_bg.xml`, `tab_underline.xml`, `signal_bars_4.xml` (vector fallback), `ic_logo.xml`, `ic_phone.xml`, `ic_clock.xml`, `ic_user.xml`, `ic_chevron_up.xml`, `ic_play.xml`, `ic_pause.xml`.

### Layouts — modify or replace
- `res/layout/activity_main.xml` — full rewrite as header + content host + floating pill.
- `res/layout/activity_login.xml`, `res/layout/activity_register.xml` — restyled.
- `res/layout/stats_section.xml`, `res/layout/stats_row.xml` — restyled, kept as building blocks for `StatsFragment`.

### Layouts — add
- `res/layout/header_shared.xml`
- `res/layout/fragment_live.xml`
- `res/layout/fragment_stats.xml`
- `res/layout/fragment_history.xml`
- `res/layout/sample_history_row.xml`
- `res/layout/history_day_header.xml`

### Layouts — delete
- `res/layout/activity_stats.xml`

### Java — modify
- `MainActivity.java` — full rewrite: header logic, tab swap, floating pill, profile menu, monitoring lifecycle.
- `CellSamplerService.java` — read interval from prefs, listen for `INTERVAL_CHANGED`, update notification text.
- `HaloCardDrawable.java` — recolor for white surfaces (lighter glow alpha).
- `PulseDotView.java` — keep green; ensure it draws crisply on white.
- `AnimatedWaveBackground.java` — delete (no longer referenced; the new bg is solid).

### Java — add
- `LiveFragment.java`
- `StatsFragment.java` (port StatsActivity logic)
- `HistoryFragment.java`
- `SignalBarsView.java` (custom 4-bar `View`)
- `HistoryAdapter.java` (`RecyclerView.Adapter` for history)
- `api/model/SampleRow.java`
- `api/model/SamplesListResponse.java`

### Java — delete
- `StatsActivity.java`

### Server — modify
- `server/app.py` — add `GET /api/samples` route (next to `/api/me/latest`); reuse existing auth + DB helpers.

### Manifest
- `AndroidManifest.xml` — remove `<activity android:name=".StatsActivity" />` if present; ensure `MainActivity` remains the launcher target post-login.

## Edge cases / risks

- **Force-light theme:** existing testers running in OS dark mode get the same light palette. Acceptable (the design is light-only).
- **Service-state knowledge:** the app currently has no clean "is service running" probe. The new monitoring pill uses a heartbeat: if no `ACTION_SAMPLE_POSTED` broadcast arrives within `2 × interval` ms, the UI shows "Monitoring Off" and the pill flips to green "Start". On manual stop, an immediate UI flip happens without waiting for the heartbeat.
- **History row count:** capped at 1000 to avoid huge responses; mention "Showing latest N" in the UI when the cap is hit.
- **Date pickers across DST** are already handled by `Iso8601.startOfDayUtc/endOfDayUtc` — reused as-is.
- **PopupMenu on `ic_user`:** keep accessibility label "Account menu" and ensure 48dp minimum tap target.

## Out of scope (this iteration)

- `server/templates/admin.html` recolor.
- Swipe-between-tabs (we use tap-only fragment swap).
- Server pagination of samples (single fetch is enough at the data volumes a course project produces).
- Localization or RTL.
- Dark-mode variant of the new theme.

## Build sequence (informational; the implementation plan will turn this into ordered tasks)

1. Tokens + Poppins → app builds with the new colors but layouts still use old structure.
2. Drawables → cards/buttons render correctly.
3. `header_shared.xml` + new `activity_main.xml` skeleton with empty content host.
4. `LiveFragment` (port from current `MainActivity`'s live view).
5. `StatsFragment` (port from `StatsActivity`).
6. Server `/api/samples` endpoint + `ApiService` method + DTOs.
7. `HistoryFragment` + adapter.
8. Reporting Interval wiring (service refactor).
9. Login/Register restyle.
10. Cleanup: delete `StatsActivity`, `activity_stats.xml`, `AnimatedWaveBackground`; remove old refs.
