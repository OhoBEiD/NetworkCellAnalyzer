package com.example.networkcellanalyzer.api.model;

import java.util.List;

public class SamplesListResponse {
    public String start;
    public String end;
    public int limit;
    public List<SampleRow> data;
}
