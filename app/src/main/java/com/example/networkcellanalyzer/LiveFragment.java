package com.example.networkcellanalyzer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.networkcellanalyzer.api.model.CellSampleDto;
import com.example.networkcellanalyzer.cell.CellCollector;
import com.example.networkcellanalyzer.databinding.FragmentLiveBinding;
import com.example.networkcellanalyzer.ui.SignalBarsView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LiveFragment extends Fragment {

    /** Preferences shared with {@link CellSamplerService}. */
    public static final String PREFS_NAME = "cell_sampler_prefs";
    public static final String PREF_INTERVAL_MS = "sample_interval_ms";
    public static final long DEFAULT_INTERVAL_MS = 10_000L;

    private static final long UI_REFRESH_MS = 1_000L; // smooth UI tick; sampling cadence is separate

    private static final Pattern BAND_PATTERN =
            Pattern.compile("^(Band[^(]*)\\s*\\(([^)]+)\\)\\s*$");

    private FragmentLiveBinding binding;
    private CellCollector collector;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable uiTick = new Runnable() {
        @Override public void run() {
            updateLiveView();
            handler.postDelayed(this, UI_REFRESH_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLiveBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        collector = new CellCollector(requireContext());
        binding.buttonRefreshNow.setOnClickListener(v -> updateLiveView());
        binding.networkCircle.setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).toggleMonitoring();
            }
        });

        wireIntervalSlider();
        wireMonitoringThumbToggle();
        syncMonitoringThumb();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateLiveView();
        syncMonitoringThumb();
        handler.removeCallbacks(uiTick);
        handler.postDelayed(uiTick, UI_REFRESH_MS);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(uiTick);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** Called by {@link MainActivity} when a sample-posted broadcast arrives. */
    public void onSampleRefresh() {
        if (binding != null) updateLiveView();
    }

    /** Called by {@link MainActivity} when monitoring starts or stops. */
    public void onMonitoringChanged() {
        syncMonitoringThumb();
    }

    // ---------- core update ----------

    private void updateLiveView() {
        if (binding == null) return;
        CellSampleDto dto = collector.collect();

        binding.valueOperator.setText(safe(dto.operator));

        String networkType = dto.networkType != null ? dto.networkType : "—";
        binding.valueNetworkType.setText(networkType);
        binding.valueNetworkType.getBackground().setTint(networkPillColor(networkType));
        binding.networkCircleText.setText(networkType);
        binding.networkCircle.getBackground().setTint(networkPillColor(networkType));

        binding.valueSignalDbm.setText(dto.signalDbm != null ? String.valueOf(dto.signalDbm) : "—");
        binding.signalBars.setLevel(SignalBarsView.levelForDbm(dto.signalDbm));

        applySignalQuality(dto.signalDbm);

        if (dto.sinrDb != null) {
            binding.valueSinr.setText(String.format(Locale.US, "%.1f", dto.sinrDb));
            applySinrStatus(dto.sinrDb);
        } else {
            binding.valueSinr.setText("—");
            binding.valueSinrStatus.setText("—");
            binding.valueSinrStatus.setTextColor(color(R.color.text_muted));
        }

        applyBand(dto.frequencyBand);

        binding.valueCellId.setText(safe(dto.cellId));

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy  HH:mm:ss", Locale.getDefault());
        binding.valueLastUpdated.setText(sdf.format(new Date()));
    }

    private void applySignalQuality(@Nullable Integer dbm) {
        if (dbm == null) {
            binding.valueSignalQuality.setText("—");
            binding.valueSignalQuality.setTextColor(color(R.color.text_muted));
            return;
        }
        int colorRes;
        String label;
        if (dbm >= -85) {
            label = "Excellent"; colorRes = R.color.success;
        } else if (dbm >= -95) {
            label = "Good";      colorRes = R.color.success;
        } else if (dbm >= -105) {
            label = "Fair";      colorRes = R.color.warning;
        } else {
            label = "Poor";      colorRes = R.color.danger;
        }
        binding.valueSignalQuality.setText(label);
        binding.valueSignalQuality.setTextColor(color(colorRes));
    }

    private void applySinrStatus(double sinr) {
        int colorRes;
        String label;
        if (sinr >= 13) {
            label = "Excellent"; colorRes = R.color.success;
        } else if (sinr >= 0) {
            label = "Available"; colorRes = R.color.success;
        } else if (sinr >= -5) {
            label = "Marginal";  colorRes = R.color.warning;
        } else {
            label = "Poor";      colorRes = R.color.danger;
        }
        binding.valueSinrStatus.setText(label);
        binding.valueSinrStatus.setTextColor(color(colorRes));
    }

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

    private int networkPillColor(String networkType) {
        int res;
        switch (networkType) {
            case "5G": res = R.color.pill_5g; break;
            case "4G": res = R.color.pill_4g; break;
            case "3G": res = R.color.pill_3g; break;
            case "2G": res = R.color.pill_2g; break;
            default:   res = R.color.pill_unknown; break;
        }
        return color(res);
    }

    private int color(int res) {
        return ContextCompat.getColor(requireContext(), res);
    }

    private static String safe(@Nullable String value) {
        return (value == null || value.isEmpty()) ? "—" : value;
    }

    // ---------- reporting interval slider ----------

    private void wireIntervalSlider() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long savedMs = prefs.getLong(PREF_INTERVAL_MS, DEFAULT_INTERVAL_MS);
        int seconds = clampSeconds((int) (savedMs / 1000L));
        binding.seekInterval.setProgress((seconds - 10) / 5);
        binding.valueInterval.setText(seconds + "s");

        binding.seekInterval.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int secs = clampSeconds(10 + progress * 5);
                binding.valueInterval.setText(secs + "s");
                if (fromUser) {
                    prefs.edit().putLong(PREF_INTERVAL_MS, secs * 1000L).apply();
                    requireContext().sendBroadcast(
                            new android.content.Intent(CellSamplerService.ACTION_INTERVAL_CHANGED)
                                    .setPackage(requireContext().getPackageName()));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
    }

    private static int clampSeconds(int s) {
        if (s < 10) return 10;
        if (s > 60) return 60;
        return s;
    }

    // ---------- monitoring play/pause thumb ----------

    private void syncMonitoringThumb() {
        if (binding == null) return;
        boolean active = (requireActivity() instanceof MainActivity)
                && ((MainActivity) requireActivity()).isMonitoring();
        int res = active ? R.drawable.seek_thumb_pause : R.drawable.seek_thumb_play;
        binding.seekInterval.setThumb(
                androidx.core.content.ContextCompat.getDrawable(requireContext(), res));
        binding.seekInterval.setSplitTrack(false);

        // Status dot on the network circle: green when monitoring, muted otherwise.
        int dotColor = color(active ? R.color.success : R.color.text_muted);
        binding.networkCircleStatusDot.getBackground().setTint(dotColor);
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
}
