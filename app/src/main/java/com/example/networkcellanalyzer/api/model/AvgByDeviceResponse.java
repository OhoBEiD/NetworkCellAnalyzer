package com.example.networkcellanalyzer.api.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AvgByDeviceResponse {
    public String start;
    public String end;
    public List<DeviceRow> data;

    public static class DeviceRow {
        @SerializedName("device_id")
        public int deviceId;

        public String username;

        @SerializedName("avg_dbm")
        public double avgDbm;
    }
}
