package com.example.networkcellanalyzer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.networkcellanalyzer.api.ApiClient;
import com.example.networkcellanalyzer.api.ApiService;
import com.example.networkcellanalyzer.api.TokenStore;
import com.example.networkcellanalyzer.api.model.CellSampleDto;
import com.example.networkcellanalyzer.api.model.SamplesRequest;
import com.example.networkcellanalyzer.api.model.SamplesResponse;
import com.example.networkcellanalyzer.cell.CellCollector;

import java.util.Collections;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Foreground service that samples the serving cell at the user-configurable interval
 * (10–60s, stored in {@link LiveFragment#PREFS_NAME}) and POSTs to /api/samples.
 */
public class CellSamplerService extends Service {

    private static final String TAG = "CellSamplerService";
    private static final String CHANNEL_ID = "cell_sampler";
    private static final int NOTIFICATION_ID = 1001;

    public static final String ACTION_SAMPLE_POSTED = "com.example.networkcellanalyzer.SAMPLE_POSTED";
    public static final String ACTION_INTERVAL_CHANGED = "com.example.networkcellanalyzer.INTERVAL_CHANGED";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private CellCollector collector;
    private ApiService api;
    private TokenStore tokens;
    private SharedPreferences prefs;

    private final Runnable sampleTick = new Runnable() {
        @Override
        public void run() {
            try {
                postSample();
            } catch (Exception e) {
                Log.e(TAG, "sample failed", e);
            } finally {
                handler.postDelayed(this, currentIntervalMs());
            }
        }
    };

    private final BroadcastReceiver intervalReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            // Re-arm immediately with the new interval and refresh the notification text.
            handler.removeCallbacks(sampleTick);
            handler.post(sampleTick);
            updateNotificationText();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        collector = new CellCollector(this);
        tokens = new TokenStore(this);
        api = ApiClient.get(tokens);
        prefs = getSharedPreferences(LiveFragment.PREFS_NAME, MODE_PRIVATE);
        createChannel();

        IntentFilter filter = new IntentFilter(ACTION_INTERVAL_CHANGED);
        ContextCompat.registerReceiver(this, intervalReceiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification notification = buildNotification(notificationText());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        handler.removeCallbacks(sampleTick);
        handler.post(sampleTick);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(sampleTick);
        try { unregisterReceiver(intervalReceiver); } catch (IllegalArgumentException ignored) {}
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private long currentIntervalMs() {
        long ms = prefs.getLong(LiveFragment.PREF_INTERVAL_MS, LiveFragment.DEFAULT_INTERVAL_MS);
        if (ms < 10_000L) ms = 10_000L;
        if (ms > 60_000L) ms = 60_000L;
        return ms;
    }

    private String notificationText() {
        long s = currentIntervalMs() / 1000L;
        return "Sampling cell every " + s + " s...";
    }

    private void updateNotificationText() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, buildNotification(notificationText()));
        }
    }

    private void postSample() {
        if (!tokens.isLoggedIn()) {
            Log.w(TAG, "no auth token — stopping");
            stopSelf();
            return;
        }
        CellSampleDto dto = collector.collect();
        SamplesRequest req = new SamplesRequest(Collections.singletonList(dto));
        api.postSamples(req).enqueue(new Callback<SamplesResponse>() {
            @Override public void onResponse(Call<SamplesResponse> call, Response<SamplesResponse> resp) {
                if (resp.isSuccessful()) {
                    sendBroadcast(new Intent(ACTION_SAMPLE_POSTED).setPackage(getPackageName()));
                } else {
                    Log.w(TAG, "sample upload http " + resp.code());
                }
            }
            @Override public void onFailure(Call<SamplesResponse> call, Throwable t) {
                Log.w(TAG, "sample upload failed: " + t.getMessage());
            }
        });
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Cell sampling", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Periodically reports serving cell info to the server");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification(String text) {
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_refresh)
                .setContentTitle("Network Cell Analyzer")
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }
}
