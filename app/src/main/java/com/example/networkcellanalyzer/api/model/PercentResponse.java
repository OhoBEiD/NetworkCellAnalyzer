package com.example.networkcellanalyzer.api.model;

import java.util.List;

public class PercentResponse {
    public String start;
    public String end;
    public List<PercentRow> data;

    public static class PercentRow {
        public String key;
        public int samples;
        public double percent;
    }
}
