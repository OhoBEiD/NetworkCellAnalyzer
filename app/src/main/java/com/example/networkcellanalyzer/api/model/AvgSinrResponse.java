package com.example.networkcellanalyzer.api.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AvgSinrResponse {
    public String start;
    public String end;
    public List<AvgRow> data;

    public static class AvgRow {
        public String key;

        @SerializedName("avg_sinr_db")
        public double avgSinrDb;
    }
}
