package com.example.networkcellanalyzer.util;

import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.provider.Settings;

public final class DeviceIds {
    private DeviceIds() {}

    public static String androidId(Context context) {
        String id = Settings.Secure.getString(
                context.getContentResolver(), Settings.Secure.ANDROID_ID);
        return id != null ? id : "unknown";
    }

    /**
     * On Android 6+ apps see the placeholder MAC 02:00:00:00:00:00.
     * We try anyway — the spec asks for MAC and the value is what it is on the emulator.
     */
    @SuppressWarnings("deprecation")
    public static String wifiMac(Context context) {
        try {
            WifiManager wm = (WifiManager) context.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (wm == null) return null;
            WifiInfo info = wm.getConnectionInfo();
            return info != null ? info.getMacAddress() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
