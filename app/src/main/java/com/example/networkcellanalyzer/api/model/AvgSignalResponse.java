package com.example.networkcellanalyzer.api.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AvgSignalResponse {
    public String start;
    public String end;
    public List<AvgRow> data;

    public static class AvgRow {
        public String key;

        @SerializedName("avg_dbm")
        public double avgDbm;
    }
}
