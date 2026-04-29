package com.example.networkcellanalyzer.api;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStore {

    private static final String PREFS = "auth_prefs";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_DEVICE_ID = "device_id";

    private final SharedPreferences prefs;

    public TokenStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public int getDeviceId() {
        return prefs.getInt(KEY_DEVICE_ID, -1);
    }

    public void save(String token, String username, int deviceId) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_USERNAME, username)
                .putInt(KEY_DEVICE_ID, deviceId)
                .apply();
    }

    public void clear() {
        prefs.edit().clear().apply();
    }

    public boolean isLoggedIn() {
        return getToken() != null;
    }
}
