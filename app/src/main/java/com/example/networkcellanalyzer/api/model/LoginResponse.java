package com.example.networkcellanalyzer.api.model;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    public String token;

    @SerializedName("user_id")
    public int userId;

    @SerializedName("device_id")
    public int deviceId;
}
