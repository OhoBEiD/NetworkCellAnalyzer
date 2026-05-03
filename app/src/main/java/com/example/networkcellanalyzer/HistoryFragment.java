package com.example.networkcellanalyzer;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.networkcellanalyzer.api.ApiClient;
import com.example.networkcellanalyzer.api.ApiService;
import com.example.networkcellanalyzer.api.TokenStore;
import com.example.networkcellanalyzer.api.model.SamplesListResponse;
import com.example.networkcellanalyzer.databinding.FragmentHistoryBinding;
import com.example.networkcellanalyzer.util.Iso8601;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HistoryFragment extends Fragment {

    private FragmentHistoryBinding binding;
    private ApiService api;
    private HistoryAdapter adapter;

    private final Calendar startCal = Calendar.getInstance();
    private final Calendar endCal = Calendar.getInstance();
    private String scope = "mine";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = ApiClient.get(new TokenStore(requireContext()));
        startCal.add(Calendar.DAY_OF_YEAR, -7);

        adapter = new HistoryAdapter();
        binding.historyList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.historyList.setAdapter(adapter);

        binding.buttonStartDate.setOnClickListener(v -> pickDate(startCal, () -> { refreshDateLabels(); reload(); }));
        binding.buttonEndDate.setOnClickListener(v -> pickDate(endCal, () -> { refreshDateLabels(); reload(); }));
        binding.buttonRefresh.setOnClickListener(v -> reload());

        // Per-user privacy: regular users see only their own samples. Fleet history
        // is admin-only via the /admin dashboard.
        binding.chipScopeMine.setVisibility(View.GONE);
        binding.chipScopeAll.setVisibility(View.GONE);
        scope = "mine";

        refreshDateLabels();
        reload();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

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
        binding.chipScopeMine.setTextColor(ContextCompat.getColor(requireContext(),
                mine ? R.color.white : R.color.text_secondary));
        binding.chipScopeAll.setBackgroundResource(
                !mine ? R.drawable.chip_toggle_selected_bg : R.drawable.chip_toggle_unselected_bg);
        binding.chipScopeAll.setTextColor(ContextCompat.getColor(requireContext(),
                !mine ? R.color.white : R.color.text_secondary));
    }

    private void reload() {
        if (binding == null) return;
        String start = Iso8601.startOfDayUtc(startCal.getTime());
        String end = Iso8601.endOfDayUtc(endCal.getTime());
        binding.textStatus.setText("Loading...");

        api.samples(start, end, scope, 500).enqueue(new Callback<SamplesListResponse>() {
            @Override public void onResponse(@NonNull Call<SamplesListResponse> call,
                                             @NonNull Response<SamplesListResponse> resp) {
                if (binding == null) return;
                if (resp.isSuccessful() && resp.body() != null) {
                    int n = resp.body().data != null ? resp.body().data.size() : 0;
                    adapter.setSamples(resp.body().data);
                    binding.textStatus.setText(n + " samples · updated "
                            + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()));
                } else {
                    adapter.setSamples(null);
                    binding.textStatus.setText("Server error " + resp.code());
                }
            }
            @Override public void onFailure(@NonNull Call<SamplesListResponse> call, @NonNull Throwable t) {
                if (binding == null) return;
                adapter.setSamples(null);
                binding.textStatus.setText("Network error: " + t.getMessage());
            }
        });
    }
}
