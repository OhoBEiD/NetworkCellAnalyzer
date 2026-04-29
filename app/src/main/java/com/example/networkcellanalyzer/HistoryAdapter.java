package com.example.networkcellanalyzer;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.networkcellanalyzer.api.model.SampleRow;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_ROW = 1;

    private static final SimpleDateFormat ISO_PARSER =
            new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
    private static final SimpleDateFormat HEADER_FORMAT =
            new SimpleDateFormat("d MMM yyyy", Locale.US);
    private static final SimpleDateFormat HOUR_MIN =
            new SimpleDateFormat("HH:mm", Locale.US);
    private static final SimpleDateFormat SECONDS =
            new SimpleDateFormat(":ss", Locale.US);

    private final List<Object> items = new ArrayList<>();

    public void setSamples(List<SampleRow> samples) {
        items.clear();
        if (samples != null) {
            String currentDay = null;
            for (SampleRow s : samples) {
                Date d = parseTime(s.sampleTime);
                String dayKey = d != null ? HEADER_FORMAT.format(d).toUpperCase(Locale.US) : "—";
                if (!dayKey.equals(currentDay)) {
                    items.add(dayKey);
                    currentDay = dayKey;
                }
                items.add(s);
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof String ? VIEW_TYPE_HEADER : VIEW_TYPE_ROW;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_HEADER) {
            View v = inflater.inflate(R.layout.history_day_header, parent, false);
            return new HeaderHolder(v);
        }
        View v = inflater.inflate(R.layout.sample_history_row, parent, false);
        return new RowHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object item = items.get(position);
        if (item instanceof String) {
            ((HeaderHolder) holder).label.setText((String) item);
        } else {
            ((RowHolder) holder).bind((SampleRow) item);
        }
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {
        final TextView label;
        HeaderHolder(View v) {
            super(v);
            label = (TextView) v;
        }
    }

    static class RowHolder extends RecyclerView.ViewHolder {
        final TextView time;
        final TextView seconds;
        final TextView pill;
        final TextView operator;
        final TextView cellId;
        final TextView signal;
        RowHolder(View v) {
            super(v);
            time = v.findViewById(R.id.rowTime);
            seconds = v.findViewById(R.id.rowSeconds);
            pill = v.findViewById(R.id.rowNetworkPill);
            operator = v.findViewById(R.id.rowOperator);
            cellId = v.findViewById(R.id.rowCellId);
            signal = v.findViewById(R.id.rowSignal);
        }

        void bind(SampleRow s) {
            Context ctx = itemView.getContext();
            Date d = parseTime(s.sampleTime);
            time.setText(d != null ? HOUR_MIN.format(d) : "—");
            seconds.setText(d != null ? SECONDS.format(d) : "");
            String network = s.networkType != null ? s.networkType : "—";
            pill.setText(network);
            pill.getBackground().setTint(networkColor(ctx, network));
            operator.setText(s.operator != null ? s.operator : "—");
            cellId.setText(s.cellId != null ? "cell " + s.cellId : "—");
            if (s.signalDbm != null) {
                signal.setText(String.format(Locale.US, "%d dBm", s.signalDbm));
            } else {
                signal.setText("—");
            }
        }
    }

    private static Date parseTime(String iso) {
        if (iso == null || iso.isEmpty()) return null;
        // Strip timezone if present (Z or +offset) — display uses device local time anyway.
        String trimmed = iso;
        int z = trimmed.indexOf('Z');
        if (z > 0) trimmed = trimmed.substring(0, z);
        int plus = trimmed.lastIndexOf('+');
        if (plus > 10) trimmed = trimmed.substring(0, plus);
        // Drop millis if present.
        int dot = trimmed.indexOf('.');
        if (dot > 0) trimmed = trimmed.substring(0, dot);
        try {
            // Server emits UTC; convert to local for display.
            ISO_PARSER.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            Date utc = ISO_PARSER.parse(trimmed);
            if (utc == null) return null;
            Calendar cal = Calendar.getInstance();
            cal.setTime(utc);
            return cal.getTime();
        } catch (Exception e) {
            return null;
        }
    }

    private static int networkColor(Context ctx, String key) {
        int res;
        switch (key) {
            case "5G": res = R.color.pill_5g; break;
            case "4G": res = R.color.pill_4g; break;
            case "3G": res = R.color.pill_3g; break;
            case "2G": res = R.color.pill_2g; break;
            default:   res = R.color.pill_unknown; break;
        }
        return ContextCompat.getColor(ctx, res);
    }
}
