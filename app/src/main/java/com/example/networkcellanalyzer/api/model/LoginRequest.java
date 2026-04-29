package com.example.networkcellanalyzer.api.model;

import com.google.gson.annotations.SerializedName;

public class LoginRequest {
    public String username;
    public String password;

    @SerializedName("android_id")
    public String androidId;

    @SerializedName("mac_address")
    public String macAddress;

    public LoginRequest(String username, String password, String androidId, String macAddress) {
        this.username = username;
        this.password = password;
        this.androidId = androidId;
        this.macAddress = macAddress;
    }
}
