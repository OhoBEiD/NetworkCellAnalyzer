package com.example.networkcellanalyzer;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.networkcellanalyzer.api.ApiClient;
import com.example.networkcellanalyzer.api.ApiService;
import com.example.networkcellanalyzer.api.TokenStore;
import com.example.networkcellanalyzer.api.model.AvgByDeviceResponse;
import com.example.networkcellanalyzer.api.model.AvgSignalResponse;
import com.example.networkcellanalyzer.api.model.AvgSinrResponse;
import com.example.networkcellanalyzer.api.model.PercentResponse;
import com.example.networkcellanalyzer.databinding.FragmentStatsBinding;
import com.example.networkcellanalyzer.util.Iso8601;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StatsFragment extends Fragment {

    private FragmentStatsBinding binding;
    private ApiService api;

    private final Calendar startCal = Calendar.getInstance();
    private final Calendar endCal = Calendar.getInstance();
    private String scope = "mine";

    // Used to merge signal-by-network and sinr-by-network responses into one section.
    private List<AvgSignalResponse.AvgRow> pendingSignalRows;
    private List<AvgSinrResponse.AvgRow> pendingSinrRows;
    private boolean awaitingSignal;
    private boolean awaitingSinr;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = ApiClient.get(new TokenStore(requireContext()));
        startCal.add(Calendar.DAY_OF_YEAR, -7);

        setSectionTitle(binding.sectionConnOperator.getRoot(), "Connectivity by Operator");
        setSectionTitle(binding.sectionConnNetwork.getRoot(), "Network Type Breakdown");
        setSectionTitle(binding.sectionAvgSignalSinr.getRoot(), "Avg Signal & SINR per Network Type");

        // Per-user privacy: regular users see only their own samples. Fleet-wide
        // analytics (scope=all, per-device comparison) live on /admin instead.
        binding.chipScopeMine.setVisibility(View.GONE);
        binding.chipScopeAll.setVisibility(View.GONE);
        binding.sectionAvgSignalDevice.getRoot().setVisibility(View.GONE);
        scope = "mine";

        binding.buttonStartDate.setOnClickListener(v -> pickDate(startCal, this::refreshDateLabels));
        binding.buttonEndDate.setOnClickListener(v -> pickDate(endCal, this::refreshDateLabels));
        binding.buttonFetch.setOnClickListener(v -> reload());

        refreshDateLabels();
        reload();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // ---------- date / scope ----------

    private void pickDate(Calendar target, Runnable after) {
        DatePickerDialog dlg = new DatePickerDialog(
                requireContext(),
                (view, year, month, day) -> {
                    target.set(Calendar.YEAR, year);
                    target.set(Calendar.MONTH, month);
                    target.set(Calendar.DAY_OF_MONTH, day);
                    after.run();
                },
                target.get(Calendar.YEAR),
                target.get(Calendar.MONTH),
                target.get(Calendar.DAY_OF_MONTH));
        dlg.show();
    }

    private void refreshDateLabels() {
        SimpleDateFormat ui = new SimpleDateFormat("d MMM yyyy", Locale.US);
        binding.buttonStartDate.setText(ui.format(startCal.getTime()).toUpperCase(Locale.US));
        binding.buttonEndDate.setText(ui.format(endCal.getTime()).toUpperCase(Locale.US));
    }

    private void setScope(String s) {
        scope = s;
        boolean mine = "mine".equals(s);
        binding.chipScopeMine.setBackgroundResource(
                mine ? R.drawable.chip_toggle_selected_bg : R.drawable.chip_toggle_unselected_bg);
        binding.chipScopeMine.setTextColor(color(mine ? R.color.white : R.color.text_secondary));
        binding.chipScopeAll.setBackgroundResource(
                !mine ? R.drawable.chip_toggle_selected_bg : R.drawable.chip_toggle_unselected_bg);
        binding.chipScopeAll.setTextColor(color(!mine ? R.color.white : R.color.text_secondary));
    }

    // ---------- fetch ----------

    private void reload() {
        if (binding == null) return;
        String start = Iso8601.startOfDayUtc(startCal.getTime());
        String end = Iso8601.endOfDayUtc(endCal.getTime());
        binding.textStatus.setText("Loading...");

        api.connectivityByOperator(start, end, scope)
                .enqueue(percentCallback(binding.sectionConnOperator.getRoot(), /*colorByNetwork*/ false));
        api.connectivityByNetworkType(start, end, scope)
                .enqueue(percentCallback(binding.sectionConnNetwork.getRoot(), /*colorByNetwork*/ true));
        api.avgSignalByDevice(start, end)
                .enqueue(avgByDeviceCallback(binding.sectionAvgSignalDevice.getRoot()));

        // Combined signal + SINR section: fetch both, merge on completion.
        pendingSignalRows = null;
        pendingSinrRows = null;
        awaitingSignal = true;
        awaitingSinr = true;
        api.avgSignalByNetworkType(start, end, scope).enqueue(new Callback<AvgSignalResponse>() {
            @Override public void onResponse(@NonNull Call<AvgSignalResponse> call,
                                             @NonNull Response<AvgSignalResponse> resp) {
                pendingSignalRows = (resp.isSuccessful() && resp.body() != null) ? resp.body().data : null;
                awaitingSignal = false;
                renderCombinedIfReady();
            }
            @Override public void onFailure(@NonNull Call<AvgSignalResponse> call, @NonNull Throwable t) {
                awaitingSignal = false;
                renderCombinedIfReady();
            }
        });
        api.avgSinrByNetworkType(start, end, scope).enqueue(new Callback<AvgSinrResponse>() {
            @Override public void onResponse(@NonNull Call<AvgSinrResponse> call,
                                             @NonNull Response<AvgSinrResponse> resp) {
                pendingSinrRows = (resp.isSuccessful() && resp.body() != null) ? resp.body().data : null;
                awaitingSinr = false;
                renderCombinedIfReady();
            }
            @Override public void onFailure(@NonNull Call<AvgSinrResponse> call, @NonNull Throwable t) {
                awaitingSinr = false;
                renderCombinedIfReady();
            }
        });

        binding.textStatus.setText("Updated " + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()));
    }

    // ---------- callbacks ----------

    private Callback<PercentResponse> percentCallback(View section, boolean colorByNetwork) {
        return new Callback<PercentResponse>() {
            @Override public void onResponse(@NonNull Call<PercentResponse> call,
                                             @NonNull Response<PercentResponse> resp) {
                if (binding == null) return;
                if (resp.isSuccessful() && resp.body() != null) {
                    renderPercent(section, resp.body().data, colorByNetwork);
                } else {
                    renderEmpty(section, "Server error " + resp.code());
                }
            }
            @Override public void onFailure(@NonNull Call<PercentResponse> call, @NonNull Throwable t) {
                if (binding == null) return;
                renderEmpty(section, "Network error: " + t.getMessage());
            }
        };
    }

    private Callback<AvgByDeviceResponse> avgByDeviceCallback(View section) {
        return new Callback<AvgByDeviceResponse>() {
            @Override public void onResponse(@NonNull Call<AvgByDeviceResponse> call,
                                             @NonNull Response<AvgByDeviceResponse> resp) {
                if (binding == null) return;
                if (resp.isSuccessful() && resp.body() != null) {
                    renderAvgByDevice(section, resp.body().data);
                } else {
                    renderEmpty(section, "Server error " + resp.code());
                }
            }
            @Override public void onFailure(@NonNull Call<AvgByDeviceResponse> call, @NonNull Throwable t) {
                if (binding == null) return;
                renderEmpty(section, "Network error: " + t.getMessage());
            }
        };
    }

    // ---------- renderers ----------

    private void setSectionTitle(View section, String title) {
        ((TextView) section.findViewById(R.id.sectionTitle)).setText(title);
    }

    private void setSectionCount(View section, int total) {
        TextView count = section.findViewById(R.id.sectionCount);
        if (total <= 0) count.setText("no samples in range");
        else count.setText(total + " samples");
    }

    private void setSectionCount(View section, int n, String unit) {
        ((TextView) section.findViewById(R.id.sectionCount)).setText(n + " " + unit);
    }

    private void renderPercent(View section, List<PercentResponse.PercentRow> rows, boolean colorByNetwork) {
        LinearLayout container = section.findViewById(R.id.sectionRows);
        TextView empty = section.findViewById(R.id.sectionEmpty);
        container.removeAllViews();
        if (rows == null || rows.isEmpty()) {
            setSectionCount(section, 0);
            empty.setText("no samples in range");
            empty.setVisibility(View.VISIBLE);
            return;
        }
        int total = 0;
        for (PercentResponse.PercentRow row : rows) total += row.samples;
        setSectionCount(section, total);
        empty.setVisibility(View.GONE);
        for (PercentResponse.PercentRow row : rows) {
            String label = row.key != null ? row.key : "Unknown";
            int color = colorByNetwork
                    ? networkColor(label)
                    : color(R.color.primary_blue);
            addBarRow(container, label, String.format(Locale.US, "%.1f%%", row.percent),
                    (float) (row.percent / 100.0), color, colorByNetwork);
        }
    }

    private void renderAvgByDevice(View section, List<AvgByDeviceResponse.DeviceRow> rows) {
        LinearLayout container = section.findViewById(R.id.sectionRows);
        TextView empty = section.findViewById(R.id.sectionEmpty);
        container.removeAllViews();
        if (rows == null || rows.isEmpty()) {
            setSectionCount(section, 0);
            empty.setText("no samples in range");
            empty.setVisibility(View.VISIBLE);
            return;
        }
        setSectionCount(section, rows.size(), "devices");
        empty.setVisibility(View.GONE);
        for (AvgByDeviceResponse.DeviceRow row : rows) {
            float fill = signalToFraction(row.avgDbm);
            String label = row.username + " · #" + row.deviceId;
            addBarRow(container, label, String.format(Locale.US, "%.1f dBm", row.avgDbm), fill,
                    color(R.color.success), false);
        }
    }

    private void renderCombinedIfReady() {
        if (binding == null || awaitingSignal || awaitingSinr) return;

        View section = binding.sectionAvgSignalSinr.getRoot();
        LinearLayout container = section.findViewById(R.id.sectionRows);
        TextView empty = section.findViewById(R.id.sectionEmpty);
        container.removeAllViews();

        if ((pendingSignalRows == null || pendingSignalRows.isEmpty())
                && (pendingSinrRows == null || pendingSinrRows.isEmpty())) {
            setSectionCount(section, 0);
            empty.setText("no samples in range");
            empty.setVisibility(View.VISIBLE);
            return;
        }

        Map<String, Double> sinrByKey = new HashMap<>();
        if (pendingSinrRows != null) {
            for (AvgSinrResponse.AvgRow r : pendingSinrRows) {
                if (r.key != null) sinrByKey.put(r.key, r.avgSinrDb);
            }
        }

        int rendered = 0;
        if (pendingSignalRows != null) {
            for (AvgSignalResponse.AvgRow r : pendingSignalRows) {
                String label = r.key != null ? r.key : "Unknown";
                Double sinr = sinrByKey.remove(label);
                String value = (sinr != null)
                        ? String.format(Locale.US, "%.1f dBm | SINR: %.1f dB", r.avgDbm, sinr)
                        : String.format(Locale.US, "%.1f dBm", r.avgDbm);
                float fill = signalToFraction(r.avgDbm);
                addBarRow(container, label, value, fill, networkColor(label), true);
                rendered++;
            }
        }
        // SINR-only entries (rare, but handle)
        for (Map.Entry<String, Double> e : sinrByKey.entrySet()) {
            String label = e.getKey();
            String value = String.format(Locale.US, "SINR: %.1f dB", e.getValue());
            float fill = sinrToFraction(e.getValue());
            addBarRow(container, label, value, fill, networkColor(label), true);
            rendered++;
        }

        setSectionCount(section, rendered, "groups");
        empty.setVisibility(View.GONE);
    }

    private void renderEmpty(View section, String reason) {
        LinearLayout container = section.findViewById(R.id.sectionRows);
        TextView empty = section.findViewById(R.id.sectionEmpty);
        container.removeAllViews();
        setSectionCount(section, 0);
        empty.setText(reason);
        empty.setVisibility(View.VISIBLE);
    }

    private void addBarRow(LinearLayout container, String label, String value,
                           float fraction, int colorInt, boolean colorLabelToo) {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        View row = inflater.inflate(R.layout.stats_row, container, false);

        View swatch = row.findViewById(R.id.rowSwatch);
        swatch.getBackground().setTint(colorInt);

        TextView lbl = row.findViewById(R.id.rowLabel);
        lbl.setText(label);
        if (colorLabelToo) lbl.setTextColor(colorInt);

        ((TextView) row.findViewById(R.id.rowValue)).setText(value);

        View bar = row.findViewById(R.id.rowBar);
        bar.getBackground().setTint(colorInt);
        bar.post(() -> {
            int parentWidth = ((View) bar.getParent()).getWidth();
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            float clamped = Math.max(0f, Math.min(1f, fraction));
            lp.width = Math.max(2, (int) (parentWidth * clamped));
            bar.setLayoutParams(lp);
        });

        container.addView(row);
    }

    // ---------- helpers ----------

    private int networkColor(String key) {
        if (key == null) return color(R.color.pill_unknown);
        switch (key) {
            case "5G": return color(R.color.pill_5g);
            case "4G": return color(R.color.pill_4g);
            case "3G": return color(R.color.pill_3g);
            case "2G": return color(R.color.pill_2g);
            default:   return color(R.color.pill_unknown);
        }
    }

    private int color(int res) {
        return ContextCompat.getColor(requireContext(), res);
    }

    private static float signalToFraction(double dbm) {
        return (float) Math.max(0.0, Math.min(1.0, (dbm + 130.0) / 80.0));
    }

    private static float sinrToFraction(double sinr) {
        return (float) Math.max(0.0, Math.min(1.0, (sinr + 10.0) / 40.0));
    }
}
