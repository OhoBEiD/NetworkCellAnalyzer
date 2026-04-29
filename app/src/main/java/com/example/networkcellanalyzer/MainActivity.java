package com.example.networkcellanalyzer;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.networkcellanalyzer.api.TokenStore;
import com.example.networkcellanalyzer.databinding.ActivityMainBinding;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;

    public enum Tab { LIVE, STATS, HISTORY }

    private static final String[] REQUIRED_PERMISSIONS = buildRequiredPermissions();

    private static String[] buildRequiredPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[] {
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS,
            };
        }
        return new String[] {
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
        };
    }

    private ActivityMainBinding binding;
    private TokenStore tokens;
    private Tab activeTab = Tab.LIVE;
    private boolean monitoring = false;
    private long monitoringStartedAt = 0L;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerTick = new Runnable() {
        @Override public void run() {
            updateTimerPill();
            timerHandler.postDelayed(this, 1000L);
        }
    };

    private final BroadcastReceiver uploadReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            // Sample posted -> nudge the live fragment if it's the active tab.
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.tabContent);
            if (current instanceof LiveFragment) {
                ((LiveFragment) current).onSampleRefresh();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tokens = new TokenStore(this);
        if (!tokens.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        androidx.core.view.WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .setAppearanceLightStatusBars(false);

        binding.header.tabLive.setOnClickListener(v -> selectTab(Tab.LIVE));
        binding.header.tabStats.setOnClickListener(v -> selectTab(Tab.STATS));
        binding.header.tabHistory.setOnClickListener(v -> selectTab(Tab.HISTORY));
        binding.header.headerProfileButton.setOnClickListener(this::openProfileMenu);
        binding.monitoringPill.setOnClickListener(v -> toggleMonitoring());

        if (savedInstanceState == null) {
            selectTab(Tab.LIVE);
        }

        if (!hasAllPermissions()) {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
        } else {
            startMonitoring();
        }

        renderMonitoringState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(CellSamplerService.ACTION_SAMPLE_POSTED);
        ContextCompat.registerReceiver(this, uploadReceiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
        if (monitoring) {
            timerHandler.removeCallbacks(timerTick);
            timerHandler.post(timerTick);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { unregisterReceiver(uploadReceiver); } catch (IllegalArgumentException ignored) {}
        timerHandler.removeCallbacks(timerTick);
    }

    // ---------- tab switching ----------

    public void selectTab(Tab tab) {
        activeTab = tab;
        Fragment frag;
        switch (tab) {
            case STATS:   frag = new StatsFragment();   break;
            case HISTORY: frag = new HistoryFragment(); break;
            case LIVE:
            default:      frag = new LiveFragment();    break;
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.tabContent, frag)
                .commit();
        renderTabState();
    }

    private void renderTabState() {
        styleTab(binding.header.tabLiveText, binding.header.tabLiveUnderline, activeTab == Tab.LIVE);
        styleTab(binding.header.tabStatsText, binding.header.tabStatsUnderline, activeTab == Tab.STATS);
        styleTab(binding.header.tabHistoryText, binding.header.tabHistoryUnderline, activeTab == Tab.HISTORY);
    }

    private void styleTab(TextView label, View underline, boolean active) {
        if (active) {
            label.setTextColor(ContextCompat.getColor(this, R.color.primary_blue));
            label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
            underline.setVisibility(View.VISIBLE);
        } else {
            label.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            label.setTypeface(label.getTypeface(), android.graphics.Typeface.NORMAL);
            underline.setVisibility(View.INVISIBLE);
        }
    }

    // ---------- profile dropdown ----------

    private void openProfileMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        String username = tokens.getUsername();
        MenuItem header = menu.getMenu().add("Logged in as " + (username != null ? username : "—"));
        header.setEnabled(false);
        menu.getMenu().add(0, R.id.menu_logout, 0, R.string.logout);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.menu_logout) {
                logout();
                return true;
            }
            return false;
        });
        menu.show();
    }

    // ---------- monitoring lifecycle ----------

    public boolean isMonitoring() {
        return monitoring;
    }

    public void toggleMonitoring() {
        if (monitoring) stopMonitoring();
        else            startMonitoring();
    }

    private void startMonitoring() {
        Intent svc = new Intent(this, CellSamplerService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }
        monitoring = true;
        monitoringStartedAt = System.currentTimeMillis();
        timerHandler.removeCallbacks(timerTick);
        timerHandler.post(timerTick);
        renderMonitoringState();
    }

    private void stopMonitoring() {
        stopService(new Intent(this, CellSamplerService.class));
        monitoring = false;
        monitoringStartedAt = 0L;
        timerHandler.removeCallbacks(timerTick);
        renderMonitoringState();
    }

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

    private void updateTimerPill() {
        if (!monitoring || monitoringStartedAt == 0L) return;
        long secs = (System.currentTimeMillis() - monitoringStartedAt) / 1000L;
        long mm = secs / 60L;
        long ss = secs % 60L;
        binding.header.headerTimerText.setText(String.format(Locale.US, "%02d:%02d", mm, ss));
    }

    // ---------- permissions ----------

    private boolean hasAllPermissions() {
        for (String p : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != PERMISSION_REQUEST_CODE) return;

        boolean essentialOk =
                isGranted(Manifest.permission.READ_PHONE_STATE)
                        && isGranted(Manifest.permission.ACCESS_FINE_LOCATION);
        if (!essentialOk) {
            Toast.makeText(this,
                    "Phone-state and location permissions are required to read cell info.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        startMonitoring();
    }

    private boolean isGranted(String permission) {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED;
    }

    // ---------- logout ----------

    private void logout() {
        if (monitoring) stopMonitoring();
        tokens.clear();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
