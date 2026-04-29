package com.example.networkcellanalyzer.api.model;

import com.google.gson.annotations.SerializedName;

public class CellSampleDto {
    public String operator;

    @SerializedName("network_type")
    public String networkType;

    @SerializedName("signal_dbm")
    public Integer signalDbm;

    @SerializedName("sinr_db")
    public Double sinrDb;

    @SerializedName("frequency_band")
    public String frequencyBand;

    @SerializedName("cell_id")
    public String cellId;

    @SerializedName("sample_time")
    public String sampleTime;
}
