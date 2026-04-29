package com.example.networkcellanalyzer.api.model;

import java.util.List;

public class SamplesRequest {
    public List<CellSampleDto> samples;

    public SamplesRequest(List<CellSampleDto> samples) {
        this.samples = samples;
    }
}
