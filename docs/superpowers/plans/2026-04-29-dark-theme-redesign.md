# Dark Theme Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Convert all app screens (Login, Register, Live, Stats, History, shared header) to a dark navy theme that matches a provided reference image, with a play/pause-toggle SeekBar thumb on the Live tab.

**Architecture:** Color-token swap as the backbone (every layout already uses tokens like `bg_primary`, `surface_card`, `text_primary`, etc.), plus targeted drawable updates and small `LiveFragment`/`MainActivity` code edits. No layout structural rewrites.

**Tech Stack:** Android (Java), AppCompat / MaterialComponents Light theme, Poppins font, ViewBinding. Existing build via Gradle (`./gradlew assembleDebug`).

**Note on commits:** This project is not a git repo (no `.git`), so commit steps are omitted. After each task, the engineer must run `./gradlew assembleDebug` from the project root and confirm a successful build before proceeding.

**Reference spec:** `docs/superpowers/specs/2026-04-29-dark-theme-redesign-design.md`

---

## File Map

**Modify:**
- `app/src/main/res/values/colors.xml` — palette swap.
- `app/src/main/res/values-night/colors.xml` — mirror new palette so dark system mode doesn't override.
- `app/src/main/res/values/themes.xml` — flip status/navigation bars to dark.
- `app/src/main/res/values-night/themes.xml` — same as values/themes.xml.
- `app/src/main/res/drawable/glass_card_bg.xml` — fix hardcoded border color.
- `app/src/main/res/drawable/glass_input_bg.xml` — already token-based; only corner check.
- `app/src/main/res/drawable/button_outline_bg.xml` — repurpose as dark "UPDATE" button (remove blue stroke; use divider stroke + white text).
- `app/src/main/res/drawable/status_dot_off.xml`, `status_dot_on.xml` — already token-based; verify.
- `app/src/main/res/drawable/header_bottom_divider.xml` — fix hardcoded surface bg.
- `app/src/main/res/layout/fragment_live.xml` — hide network pill + last-updated pill, add `id` to last-updated container, change UPDATE button text color, add SeekBar `splitTrack`/thumbOffset.
- `app/src/main/java/com/example/networkcellanalyzer/LiveFragment.java` — fold network type into Frequency Band label; hide pills; wire SeekBar thumb tap-to-toggle; sync thumb drawable to monitoring state.
- `app/src/main/java/com/example/networkcellanalyzer/ui/SignalBarsView.java` — recolor filled (white) and inactive (muted blue at low alpha) bars.
- `app/src/main/res/layout/activity_main.xml` — hide floating `monitoringPill` (Live's slider thumb replaces it; keep the view to avoid Java NPEs).
- `app/src/main/java/com/example/networkcellanalyzer/MainActivity.java` — set status bar appearance to light icons (dark mode).

**Create:**
- `app/src/main/res/drawable/seek_thumb_pause.xml` — circular thumb with pause icon.
- `app/src/main/res/drawable/seek_thumb_play.xml` — circular thumb with play icon.

**Untouched (verified compatible via token swap):**
- `fragment_stats.xml`, `fragment_history.xml`, `stats_section.xml`, `stats_row.xml`, `sample_history_row.xml`, `history_day_header.xml`, `header_shared.xml`, `activity_login.xml`, `activity_register.xml`.
- All other drawables (`glass_button_bg`, `tab_underline_bg`, `bar_fill_bg`, `bar_track_bg`, `chip_toggle_*`, `network_pill_bg`, `monitoring_pill_*`, `header_icon_ripple_bg`, `last_updated_pill_bg`, `pill_bg`, `avatar_circle_bg`).

---

## Task 1: Update day-mode color palette

**Files:**
- Modify: `app/src/main/res/values/colors.xml`

- [ ] **Step 1: Replace the entire file**

Replace `app/src/main/res/values/colors.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Surface -->
    <color name="bg_primary">#FF0A1730</color>
    <color name="surface_card">#FF152A4A</color>
    <color name="status_bar">#FF0A1730</color>

    <!-- Brand -->
    <color name="primary_blue">#FF3B7BFF</color>
    <color name="primary_blue_dark">#FF1E5BD9</color>
    <color name="primary_blue_soft">#FF1A2D52</color>

    <!-- Text -->
    <color name="text_primary">#FFFFFFFF</color>
    <color name="text_secondary">#FFB8C7DF</color>
    <color name="text_muted">#FF7A93B8</color>

    <!-- Lines -->
    <color name="divider">#FF1F3257</color>

    <!-- Semantic -->
    <color name="success">#FF22C55E</color>
    <color name="warning">#FFF59E0B</color>
    <color name="danger">#FFEF4444</color>

    <!-- Network-type pills (kept; high-contrast on dark) -->
    <color name="pill_5g">#FF8B5CF6</color>
    <color name="pill_4g">#FF2A6BFF</color>
    <color name="pill_3g">#FFF59E0B</color>
    <color name="pill_2g">#FFEF4444</color>
    <color name="pill_unknown">#FF9AA3B5</color>

    <!-- Legacy aliases retained so unconverted views don't crash. -->
    <color name="bg_card">#FF152A4A</color>
    <color name="accent">#FF3B7BFF</color>
    <color name="dock_bg">#FF152A4A</color>

    <color name="black">#FF000000</color>
    <color name="white">#FFFFFFFF</color>
</resources>
```

- [ ] **Step 2: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 2: Mirror palette in values-night

The existing `values-night/colors.xml` overrides day-mode tokens to (slightly different) light values. We want night mode to render the same dark theme — overwrite it with the new palette.

**Files:**
- Modify: `app/src/main/res/values-night/colors.xml`

- [ ] **Step 1: Replace the entire file**

Replace `app/src/main/res/values-night/colors.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Dark theme — mirror values/colors.xml so night mode is identical. -->
<resources>
    <color name="bg_primary">#FF0A1730</color>
    <color name="surface_card">#FF152A4A</color>
    <color name="status_bar">#FF0A1730</color>

    <color name="primary_blue">#FF3B7BFF</color>
    <color name="primary_blue_dark">#FF1E5BD9</color>
    <color name="primary_blue_soft">#FF1A2D52</color>

    <color name="text_primary">#FFFFFFFF</color>
    <color name="text_secondary">#FFB8C7DF</color>
    <color name="text_muted">#FF7A93B8</color>

    <color name="divider">#FF1F3257</color>

    <color name="success">#FF22C55E</color>
    <color name="warning">#FFF59E0B</color>
    <color name="danger">#FFEF4444</color>

    <color name="pill_5g">#FF8B5CF6</color>
    <color name="pill_4g">#FF2A6BFF</color>
    <color name="pill_3g">#FFF59E0B</color>
    <color name="pill_2g">#FFEF4444</color>
    <color name="pill_unknown">#FF9AA3B5</color>

    <color name="bg_card">#FF152A4A</color>
    <color name="accent">#FF3B7BFF</color>
    <color name="dock_bg">#FF152A4A</color>
</resources>
```

- [ ] **Step 2: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 3: Flip system bars to dark in themes

Theme currently sets `windowLightStatusBar=true` and `windowLightNavigationBar=true` (dark icons on light bar). We need light icons on a dark bar.

**Files:**
- Modify: `app/src/main/res/values/themes.xml`
- Modify: `app/src/main/res/values-night/themes.xml`

- [ ] **Step 1: Update day-mode theme**

Replace `app/src/main/res/values/themes.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.NetworkCellAnalyzer" parent="Theme.MaterialComponents.NoActionBar">
        <item name="colorPrimary">@color/primary_blue</item>
        <item name="colorPrimaryVariant">@color/primary_blue_dark</item>
        <item name="colorOnPrimary">@color/white</item>
        <item name="colorSecondary">@color/primary_blue</item>
        <item name="colorSecondaryVariant">@color/primary_blue_dark</item>
        <item name="colorOnSecondary">@color/white</item>
        <item name="android:colorBackground">@color/bg_primary</item>
        <item name="android:windowBackground">@color/bg_primary</item>
        <item name="android:statusBarColor">@color/status_bar</item>
        <item name="android:windowLightStatusBar">false</item>
        <item name="android:navigationBarColor">@color/bg_primary</item>
        <item name="android:windowLightNavigationBar" tools:targetApi="o_mr1" xmlns:tools="http://schemas.android.com/tools">false</item>
        <item name="android:fontFamily">@font/poppins</item>
    </style>
</resources>
```

Notable changes: parent is now `Theme.MaterialComponents.NoActionBar` (dark base) instead of the `.Light.` variant, and the two `windowLight*` flags are `false`.

- [ ] **Step 2: Update night-mode theme**

Replace `app/src/main/res/values-night/themes.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Dark theme — mirror values/themes.xml. -->
<resources>
    <style name="Theme.NetworkCellAnalyzer" parent="Theme.MaterialComponents.NoActionBar">
        <item name="colorPrimary">@color/primary_blue</item>
        <item name="colorPrimaryVariant">@color/primary_blue_dark</item>
        <item name="colorOnPrimary">@color/white</item>
        <item name="colorSecondary">@color/primary_blue</item>
        <item name="colorSecondaryVariant">@color/primary_blue_dark</item>
        <item name="colorOnSecondary">@color/white</item>
        <item name="android:colorBackground">@color/bg_primary</item>
        <item name="android:windowBackground">@color/bg_primary</item>
        <item name="android:statusBarColor">@color/status_bar</item>
        <item name="android:windowLightStatusBar">false</item>
        <item name="android:navigationBarColor">@color/bg_primary</item>
        <item name="android:windowLightNavigationBar" tools:targetApi="o_mr1" xmlns:tools="http://schemas.android.com/tools">false</item>
        <item name="android:fontFamily">@font/poppins</item>
    </style>
</resources>
```

- [ ] **Step 3: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 4: Fix hardcoded colors in card and divider drawables

`glass_card_bg.xml` uses a hardcoded `#1A000000` (translucent black) stroke, which is invisible on the new dark background. `header_bottom_divider.xml` uses `surface_card` for its base layer — fine on light, but on dark we want the divider to ride directly on `bg_primary`.

**Files:**
- Modify: `app/src/main/res/drawable/glass_card_bg.xml`
- Modify: `app/src/main/res/drawable/header_bottom_divider.xml`

- [ ] **Step 1: Update glass_card_bg.xml**

Replace `app/src/main/res/drawable/glass_card_bg.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="@color/surface_card" />
    <stroke
        android:width="1dp"
        android:color="@color/divider" />
    <corners android:radius="20dp" />
</shape>
```

- [ ] **Step 2: Update header_bottom_divider.xml**

Replace `app/src/main/res/drawable/header_bottom_divider.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <solid android:color="@android:color/transparent" />
        </shape>
    </item>
    <item android:gravity="bottom">
        <shape android:shape="rectangle">
            <size android:height="1dp" />
            <solid android:color="@color/divider" />
        </shape>
    </item>
</layer-list>
```

- [ ] **Step 3: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 5: Repurpose button_outline_bg as the dark "UPDATE DATA NOW" button

Currently it has a blue stroke meant for a light-theme outlined button. On dark we want a flat plate with a subtle border, matching the reference.

**Files:**
- Modify: `app/src/main/res/drawable/button_outline_bg.xml`

- [ ] **Step 1: Replace the file**

Replace `app/src/main/res/drawable/button_outline_bg.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Dark "UPDATE DATA NOW" button — flat plate with subtle border. -->
<ripple xmlns:android="http://schemas.android.com/apk/res/android"
    android:color="#22FFFFFF">
    <item>
        <shape android:shape="rectangle">
            <solid android:color="@color/surface_card" />
            <stroke
                android:width="1dp"
                android:color="@color/divider" />
            <corners android:radius="14dp" />
        </shape>
    </item>
</ripple>
```

- [ ] **Step 2: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 6: Create play/pause SeekBar thumb drawables

The Live screen's interval slider needs a 28dp circular thumb with a pause icon (when monitoring) or a play icon (when paused). Use a `layer-list` to overlay the icon on a circle.

**Files:**
- Create: `app/src/main/res/drawable/seek_thumb_pause.xml`
- Create: `app/src/main/res/drawable/seek_thumb_play.xml`

- [ ] **Step 1: Create seek_thumb_pause.xml**

Create `app/src/main/res/drawable/seek_thumb_pause.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="oval">
            <size
                android:width="28dp"
                android:height="28dp" />
            <solid android:color="@color/text_primary" />
            <stroke
                android:width="1.5dp"
                android:color="@color/divider" />
        </shape>
    </item>
    <item
        android:gravity="center"
        android:width="14dp"
        android:height="14dp">
        <vector
            android:width="14dp"
            android:height="14dp"
            android:viewportWidth="24"
            android:viewportHeight="24">
            <path
                android:fillColor="#FF0A1730"
                android:pathData="M6,19h4V5H6v14zm8,-14v14h4V5h-4z" />
        </vector>
    </item>
</layer-list>
```

(Icon path mirrors `ic_pause.xml`; color hardcoded to `bg_primary` value to render on the white circle. Keeping it inline avoids tint issues across API levels.)

- [ ] **Step 2: Create seek_thumb_play.xml**

Create `app/src/main/res/drawable/seek_thumb_play.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="oval">
            <size
                android:width="28dp"
                android:height="28dp" />
            <solid android:color="@color/text_primary" />
            <stroke
                android:width="1.5dp"
                android:color="@color/divider" />
        </shape>
    </item>
    <item
        android:gravity="center"
        android:width="14dp"
        android:height="14dp">
        <vector
            android:width="14dp"
            android:height="14dp"
            android:viewportWidth="24"
            android:viewportHeight="24">
            <path
                android:fillColor="#FF0A1730"
                android:pathData="M8,5v14l11,-7z" />
        </vector>
    </item>
</layer-list>
```

- [ ] **Step 3: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL. The two new drawables are referenced in later tasks.

---

## Task 7: Recolor SignalBarsView for dark theme

The custom view currently fills bars in `primary_blue` (now still blue) over a `divider`-colored track. The reference shows white filled bars with one dim "tail" bar. Match by switching the active color to white and the inactive color to a low-alpha muted blue. Also: when a quality color is set externally (`setActiveColor`), keep it — only change the defaults.

**Files:**
- Modify: `app/src/main/java/com/example/networkcellanalyzer/ui/SignalBarsView.java`

- [ ] **Step 1: Update init() defaults**

Replace the `init` method (currently lines 44-47) in `app/src/main/java/com/example/networkcellanalyzer/ui/SignalBarsView.java` with:

```java
    private void init(Context ctx) {
        activeColor = ContextCompat.getColor(ctx, R.color.text_primary);
        // Inactive bars: muted blue-grey at ~40% alpha so the unfilled tail reads as "dim".
        int muted = ContextCompat.getColor(ctx, R.color.text_muted);
        inactiveColor = (0x66 << 24) | (muted & 0x00FFFFFF);
    }
```

- [ ] **Step 2: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

(Note: callers of `setActiveColor(...)` from `LiveFragment` continue to override the default for quality-tinting if any exist; per current code there are none, so the new white default applies.)

---

## Task 8: Hide the floating monitoring pill

`activity_main.xml` includes a 56dp circular floating pill at bottom-center that toggles monitoring. The reference design uses the slider thumb for that role and has nothing floating at the bottom. Hide it (don't delete) so `MainActivity.renderMonitoringState()` can keep referencing `binding.monitoringPill` without NPEs.

**Files:**
- Modify: `app/src/main/res/layout/activity_main.xml`

- [ ] **Step 1: Add `android:visibility="gone"` to the floating pill**

Edit `app/src/main/res/layout/activity_main.xml`. On the `LinearLayout` whose `android:id="@+id/monitoringPill"` (currently lines 27-52), add `android:visibility="gone"` and set its layout height to 1dp so it stops claiming bottom space even briefly during inflation.

Replace lines 27-38 of `app/src/main/res/layout/activity_main.xml` (the opening `LinearLayout` for `monitoringPill`) with:

```xml
    <LinearLayout
        android:id="@+id/monitoringPill"
        android:layout_width="56dp"
        android:layout_height="56dp"
        android:layout_gravity="bottom|center_horizontal"
        android:layout_marginBottom="32dp"
        android:background="@drawable/monitoring_pill_red_bg"
        android:clickable="true"
        android:elevation="8dp"
        android:focusable="true"
        android:gravity="center"
        android:orientation="horizontal"
        android:visibility="gone">
```

(Only the `android:visibility="gone"` line is added. All other attributes remain the same.)

- [ ] **Step 2: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 9: Live screen layout — hide pills, add ID, dark UPDATE button

Three small XML edits on `fragment_live.xml`:
1. The network-type pill (`@id/valueNetworkType`) — hide.
2. The "LAST UPDATED" pill block — give it an `id` so we can `setVisibility(GONE)` from Java, and set `android:visibility="gone"` directly in XML to take effect immediately (Java change is for safety in case the visibility ever needs to be toggled).
3. The "UPDATE DATA NOW" button — change text color from `primary_blue` to white so it reads correctly on the new dark `button_outline_bg` plate.

**Files:**
- Modify: `app/src/main/res/layout/fragment_live.xml`

- [ ] **Step 1: Hide the network-type pill**

Edit `app/src/main/res/layout/fragment_live.xml`. On the `TextView` with `android:id="@+id/valueNetworkType"` (lines 60-75), add `android:visibility="gone"`.

The exact change: replace line 60 `<TextView` with `<TextView` (unchanged), and within that block (between lines 60 and 75 inclusive — currently ending with `tools:text="4G" />`), add `android:visibility="gone"` as a new attribute. Use this Edit:

Find:
```
                    android:id="@+id/valueNetworkType"
```
Replace with:
```
                    android:id="@+id/valueNetworkType"
                    android:visibility="gone"
```

- [ ] **Step 2: Hide the LAST UPDATED pill block and add an id**

The "Last updated pill" `LinearLayout` block currently starts on line 305. Find:

```
        <!-- Last updated pill -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:background="@drawable/last_updated_pill_bg"
```

Replace with:

```
        <!-- Last updated pill (hidden in dark redesign; kept for safety). -->
        <LinearLayout
            android:id="@+id/lastUpdatedPill"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:background="@drawable/last_updated_pill_bg"
            android:visibility="gone"
```

- [ ] **Step 3: Recolor the UPDATE DATA NOW button text**

In the same file, find the `AppCompatButton` with `android:id="@+id/buttonRefreshNow"`. Change its `android:textColor` from `@color/primary_blue` to `@color/text_primary`.

Find:
```
            android:textColor="@color/primary_blue"
            android:textSize="12sp" />
```

Replace with:
```
            android:textColor="@color/text_primary"
            android:textSize="12sp" />
```

(There is exactly one occurrence of `android:textColor="@color/primary_blue"` followed by `android:textSize="12sp"` in this file — on the UPDATE button.)

- [ ] **Step 4: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 10: Live fragment — fold network type into Frequency Band label, wire SeekBar thumb toggle

Java changes in `LiveFragment.java`:
1. Build a Frequency Band display string that includes a technology prefix (`NR-ARFCN`, `LTE-EARFCN`, `UARFCN`, `ARFCN`, fallback `Band`) using `dto.networkType`.
2. Set the SeekBar thumb to `seek_thumb_pause` or `seek_thumb_play` based on the activity's monitoring state, on view creation and whenever monitoring toggles.
3. Detect a tap (vs. drag) on the SeekBar; on tap, call `((MainActivity) requireActivity()).toggleMonitoring()` and refresh the thumb drawable.

`MainActivity` already exposes `toggleMonitoring()` and `isMonitoring()` as `public`. We use them directly.

**Files:**
- Modify: `app/src/main/java/com/example/networkcellanalyzer/LiveFragment.java`

- [ ] **Step 1: Add helper imports**

In `app/src/main/java/com/example/networkcellanalyzer/LiveFragment.java`, after the existing imports (after line 27, just before the class declaration), the import block already contains everything we need (`SeekBar`, `View`, etc.). Add these new imports:

Find:
```java
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
```

Replace with:
```java
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.SeekBar;
```

- [ ] **Step 2: Replace `applyBand` to add the technology prefix**

Find the existing `applyBand` method (lines 166-183) and replace it with:

```java
    private void applyBand(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            binding.valueBand.setText("—");
            binding.valueBandFreq.setText("");
            return;
        }
        Matcher m = BAND_PATTERN.matcher(raw);
        String bandLabel;
        String freq;
        if (m.matches()) {
            bandLabel = m.group(1).trim();
            freq = m.group(2).trim();
            // "1800MHz" → "1800 MHz"
            freq = freq.replace("MHz", " MHz").replace("GHz", " GHz").replaceAll("\\s+", " ").trim();
        } else {
            bandLabel = raw;
            freq = "";
        }
        // Prefix with the radio technology so users see e.g. "NR-ARFCN Band 78".
        String networkType = binding.valueNetworkType.getText() != null
                ? binding.valueNetworkType.getText().toString()
                : "";
        String prefix;
        switch (networkType) {
            case "5G": prefix = "NR-ARFCN ";   break;
            case "4G": prefix = "LTE-EARFCN "; break;
            case "3G": prefix = "UARFCN ";     break;
            case "2G": prefix = "ARFCN ";      break;
            default:   prefix = "";            break;
        }
        binding.valueBand.setText(prefix + bandLabel);
        binding.valueBandFreq.setText(freq);
    }
```

(The method now reads the network type from the still-populated-but-hidden `valueNetworkType` view, so existing population logic in `updateLiveView()` keeps feeding it.)

- [ ] **Step 3: Sync the SeekBar thumb to monitoring state in `onViewCreated`**

Find the `onViewCreated` method (lines 61-68) and replace it with:

```java
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        collector = new CellCollector(requireContext());
        binding.buttonRefreshNow.setOnClickListener(v -> updateLiveView());

        wireIntervalSlider();
        wireMonitoringThumbToggle();
        syncMonitoringThumb();
    }
```

- [ ] **Step 4: Re-sync thumb on resume (catches state changes from the activity while the fragment was paused)**

Find the `onResume` method (lines 70-76) and replace it with:

```java
    @Override
    public void onResume() {
        super.onResume();
        updateLiveView();
        syncMonitoringThumb();
        handler.removeCallbacks(uiTick);
        handler.postDelayed(uiTick, UI_REFRESH_MS);
    }
```

- [ ] **Step 5: Add the two new helper methods at the end of the class**

Insert these two methods immediately before the closing `}` of the class (after the existing `clampSeconds` method on line 235):

```java
    // ---------- monitoring play/pause thumb ----------

    private void syncMonitoringThumb() {
        if (binding == null) return;
        boolean active = (requireActivity() instanceof MainActivity)
                && ((MainActivity) requireActivity()).isMonitoring();
        int res = active ? R.drawable.seek_thumb_pause : R.drawable.seek_thumb_play;
        binding.seekInterval.setThumb(
                androidx.core.content.ContextCompat.getDrawable(requireContext(), res));
        binding.seekInterval.setSplitTrack(false);
    }

    private void wireMonitoringThumbToggle() {
        final int touchSlop = ViewConfiguration.get(requireContext()).getScaledTouchSlop();
        final float[] downXY = {0f, 0f};
        final long[] downAt = {0L};
        final boolean[] dragged = {false};

        binding.seekInterval.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downXY[0] = ev.getX();
                    downXY[1] = ev.getY();
                    downAt[0] = System.currentTimeMillis();
                    dragged[0] = false;
                    return false; // let SeekBar handle press too
                case MotionEvent.ACTION_MOVE:
                    if (!dragged[0]
                            && (Math.abs(ev.getX() - downXY[0]) > touchSlop
                                || Math.abs(ev.getY() - downXY[1]) > touchSlop)) {
                        dragged[0] = true;
                    }
                    return false;
                case MotionEvent.ACTION_UP:
                    if (!dragged[0] && (System.currentTimeMillis() - downAt[0]) < 250L) {
                        // Tap on the thumb area — treat as monitoring toggle.
                        if (isTouchOnThumb(ev.getX())) {
                            if (requireActivity() instanceof MainActivity) {
                                ((MainActivity) requireActivity()).toggleMonitoring();
                                syncMonitoringThumb();
                            }
                            v.performClick();
                            return true; // consume so SeekBar doesn't seek to the tap
                        }
                    }
                    return false;
            }
            return false;
        });
    }

    private boolean isTouchOnThumb(float x) {
        SeekBar sb = binding.seekInterval;
        int trackWidth = sb.getWidth() - sb.getPaddingLeft() - sb.getPaddingRight();
        if (trackWidth <= 0 || sb.getMax() == 0) return true;
        float thumbX = sb.getPaddingLeft()
                + (trackWidth * ((float) sb.getProgress() / (float) sb.getMax()));
        // Allow generous tap target around the 28dp thumb (~24dp radius).
        float radiusPx = 24f * getResources().getDisplayMetrics().density;
        return Math.abs(x - thumbX) <= radiusPx;
    }
```

- [ ] **Step 6: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 11: MainActivity — keep monitoring-thumb in sync from the activity side

`MainActivity.renderMonitoringState()` runs whenever monitoring starts/stops. We want it to also nudge the active fragment's thumb if it's `LiveFragment`.

**Files:**
- Modify: `app/src/main/java/com/example/networkcellanalyzer/MainActivity.java`

- [ ] **Step 1: Expose a no-arg refresh method on LiveFragment**

In `app/src/main/java/com/example/networkcellanalyzer/LiveFragment.java`, find the existing `onSampleRefresh()` method (lines 91-93):

```java
    /** Called by {@link MainActivity} when a sample-posted broadcast arrives. */
    public void onSampleRefresh() {
        if (binding != null) updateLiveView();
    }
```

Replace it with:

```java
    /** Called by {@link MainActivity} when a sample-posted broadcast arrives. */
    public void onSampleRefresh() {
        if (binding != null) updateLiveView();
    }

    /** Called by {@link MainActivity} when monitoring starts or stops. */
    public void onMonitoringChanged() {
        syncMonitoringThumb();
    }
```

- [ ] **Step 2: Call `onMonitoringChanged()` from MainActivity at the end of `renderMonitoringState`**

In `app/src/main/java/com/example/networkcellanalyzer/MainActivity.java`, find the `renderMonitoringState` method (lines 217-234) and replace it with:

```java
    private void renderMonitoringState() {
        if (monitoring) {
            binding.header.headerStatusDot.setBackgroundResource(R.drawable.status_dot_on);
            binding.header.headerStatusLabel.setText(R.string.monitoring_active);
            binding.header.headerStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.success));
            binding.header.headerTimerPill.setVisibility(View.VISIBLE);
            binding.monitoringPill.setBackgroundResource(R.drawable.monitoring_pill_red_bg);
            binding.monitoringPillIcon.setImageResource(R.drawable.ic_pause);
            updateTimerPill();
        } else {
            binding.header.headerStatusDot.setBackgroundResource(R.drawable.status_dot_off);
            binding.header.headerStatusLabel.setText(R.string.monitoring_off);
            binding.header.headerStatusLabel.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            binding.header.headerTimerPill.setVisibility(View.GONE);
            binding.monitoringPill.setBackgroundResource(R.drawable.monitoring_pill_green_bg);
            binding.monitoringPillIcon.setImageResource(R.drawable.ic_play);
        }
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.tabContent);
        if (current instanceof LiveFragment) {
            ((LiveFragment) current).onMonitoringChanged();
        }
    }
```

- [ ] **Step 3: Set status-bar appearance to light icons explicitly (defensive)**

The theme already declares `windowLightStatusBar=false`, but some OEM ROMs rely on the runtime API. Add a runtime call in `MainActivity.onCreate`. Find:

```java
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
```

Replace with:

```java
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        androidx.core.view.WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightStatusBars(false);
```

- [ ] **Step 4: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 12: LoginActivity / RegisterActivity — set status bar appearance defensively

Same defensive runtime call so the auth screens render light status-bar icons regardless of OEM.

**Files:**
- Modify: `app/src/main/java/com/example/networkcellanalyzer/LoginActivity.java`
- Modify: `app/src/main/java/com/example/networkcellanalyzer/RegisterActivity.java`

- [ ] **Step 1: Inspect the two files to find the line right after `setContentView(...)`**

Run:
```
grep -n "setContentView" app/src/main/java/com/example/networkcellanalyzer/LoginActivity.java app/src/main/java/com/example/networkcellanalyzer/RegisterActivity.java
```
Expected: each file has exactly one `setContentView(...)` call inside `onCreate`.

- [ ] **Step 2: Insert the appearance call after `setContentView` in LoginActivity**

In `app/src/main/java/com/example/networkcellanalyzer/LoginActivity.java`, immediately after the line containing `setContentView(...)`, add:

```java
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
```

- [ ] **Step 3: Insert the same call in RegisterActivity**

In `app/src/main/java/com/example/networkcellanalyzer/RegisterActivity.java`, immediately after the line containing `setContentView(...)`, add the same snippet:

```java
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
```

- [ ] **Step 4: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 13: Tint header icons white

`ic_user` and `ic_logo` are vector drawables that may render in their authored color (could be dark blue or black) on the new dark background. Force them white from the layout.

**Files:**
- Modify: `app/src/main/res/layout/header_shared.xml`

- [ ] **Step 1: Inspect the icons' default tint**

Run:
```
grep -n "tint\|fillColor" app/src/main/res/drawable/ic_logo.xml app/src/main/res/drawable/ic_user.xml app/src/main/res/drawable/ic_chevron_up.xml app/src/main/res/drawable/ic_clock.xml
```
Expected: prints the color attributes used in the vector paths. If any are dark/black they need to be tinted.

- [ ] **Step 2: Add `android:tint="@color/text_primary"` to the header logo and profile icon**

In `app/src/main/res/layout/header_shared.xml`, find the logo `ImageView` (the one with `android:id="@+id/headerLogo"`) and add an `android:tint` attribute.

Find:
```
        <ImageView
            android:id="@+id/headerLogo"
            android:layout_width="32dp"
            android:layout_height="32dp"
            android:contentDescription="@string/app_name"
            android:src="@drawable/ic_logo" />
```

Replace with:
```
        <ImageView
            android:id="@+id/headerLogo"
            android:layout_width="32dp"
            android:layout_height="32dp"
            android:contentDescription="@string/app_name"
            android:src="@drawable/ic_logo"
            android:tint="@color/text_primary" />
```

Then find the profile button icon (the inner `ImageView` inside `@+id/headerProfileButton`):

Find:
```
            <ImageView
                android:layout_width="24dp"
                android:layout_height="24dp"
                android:layout_gravity="center"
                android:contentDescription="@null"
                android:src="@drawable/ic_user" />
```

Replace with:
```
            <ImageView
                android:layout_width="24dp"
                android:layout_height="24dp"
                android:layout_gravity="center"
                android:contentDescription="@null"
                android:src="@drawable/ic_user"
                android:tint="@color/text_primary" />
```

- [ ] **Step 3: Tint the chevron in the Cell Identifier card**

In `app/src/main/res/layout/fragment_live.xml`, find:

```
            <ImageView
                android:layout_width="22dp"
                android:layout_height="22dp"
                android:contentDescription="@null"
                android:src="@drawable/ic_chevron_up" />
```

Replace with:
```
            <ImageView
                android:layout_width="22dp"
                android:layout_height="22dp"
                android:contentDescription="@null"
                android:src="@drawable/ic_chevron_up"
                android:tint="@color/text_muted" />
```

- [ ] **Step 4: Build to verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

---

## Task 14: Smoke-build everything one final time

**Files:** none (verification only).

- [ ] **Step 1: Clean build**

Run: `./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL with no resource-link errors.

- [ ] **Step 2: Spot-check the install**

If a device or emulator is available:
Run: `./gradlew installDebug`
Then launch the app. Confirm visually:
- Login screen renders dark navy with white title, dark `EditText` plates with white input text, blue LOG IN button.
- After login, MainActivity header shows the white logo, the "Cell Analyzer" title in white, and the profile icon in white.
- Live tab shows: white operator name (no 4G/5G pill beside it), large blue dBm number, white signal bars with a dim tail, two side-by-side cards (SINR + Frequency Band with `NR-ARFCN`/`LTE-EARFCN`-style prefix), Cell Identifier card, no "Last Updated" pill, slider with circular pause/play thumb, dark "UPDATE DATA NOW" button.
- Tapping the slider thumb pauses/resumes monitoring; the thumb icon swaps; the green dot under the header reflects state.
- Stats and History tabs render in dark theme with no light artifacts.
- System status bar is dark with light icons.

(If no device is available, mark this step as visual-confirmation pending and stop here. The code is feature-complete pending visual review.)

---

## Self-Review Checklist (run after writing the plan, fix inline)

- [x] **Spec coverage:** Every section in `2026-04-29-dark-theme-redesign-design.md` maps to at least one task above:
  - Color palette → Tasks 1, 2.
  - Theme + status bar → Tasks 3, 11, 12.
  - Hero card / labels / values → covered by token swap (Task 1) — no per-layout edit needed since `fragment_live.xml` already references tokens (verified by reading the file).
  - Network-type pill hidden + frequency band prefix → Tasks 9, 10.
  - Last Updated pill hidden → Task 9.
  - Cell Identifier card chevron tint → Task 13.
  - Reporting Interval thumb → Tasks 6, 10, 11.
  - UPDATE DATA NOW button restyle → Tasks 5, 9.
  - Login / Register dark cascade → Token swap (Task 1) + Task 12.
  - Stats / History dark cascade → Token swap (Task 1) only; layouts use tokens.
  - Header logo / title / profile / status dot → Tasks 4 (divider), 13 (icon tints); status-dot drawables already token-based and need no change.
  - SignalBarsView recolor → Task 7.
  - Floating monitoring pill removed from view → Task 8.
- [x] **Placeholder scan:** No "TBD", "implement later", or "similar to Task N" — all code shown verbatim.
- [x] **Type consistency:** `syncMonitoringThumb()` and `onMonitoringChanged()` (Tasks 10/11) reference each other correctly. `MainActivity.toggleMonitoring()` and `isMonitoring()` exist already (verified). `binding.seekInterval`, `binding.valueNetworkType`, `binding.lastUpdatedPill` (added in Task 9), `binding.buttonRefreshNow`, `binding.valueBand`, `binding.valueBandFreq` are all present in the layout post-task-9.
- [x] **Drawable references:** `seek_thumb_pause` and `seek_thumb_play` are created in Task 6 before they are referenced from Java in Task 10.
- [x] **Order:** Tasks compile cleanly in sequence (build verification after each).
