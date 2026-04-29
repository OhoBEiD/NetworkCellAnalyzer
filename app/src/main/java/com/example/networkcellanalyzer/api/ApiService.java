package com.example.networkcellanalyzer.api;

import com.example.networkcellanalyzer.api.model.AvgByDeviceResponse;
import com.example.networkcellanalyzer.api.model.AvgSignalResponse;
import com.example.networkcellanalyzer.api.model.AvgSinrResponse;
import com.example.networkcellanalyzer.api.model.LatestSampleResponse;
import com.example.networkcellanalyzer.api.model.LoginRequest;
import com.example.networkcellanalyzer.api.model.LoginResponse;
import com.example.networkcellanalyzer.api.model.PercentResponse;
import com.example.networkcellanalyzer.api.model.RegisterRequest;
import com.example.networkcellanalyzer.api.model.SamplesListResponse;
import com.example.networkcellanalyzer.api.model.SamplesRequest;
import com.example.networkcellanalyzer.api.model.SamplesResponse;
import com.example.networkcellanalyzer.api.model.SimpleUserResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface ApiService {

    @POST("api/register")
    Call<SimpleUserResponse> register(@Body RegisterRequest body);

    @POST("api/login")
    Call<LoginResponse> login(@Body LoginRequest body);

    @POST("api/samples")
    Call<SamplesResponse> postSamples(@Body SamplesRequest body);

    @GET("api/me/latest")
    Call<LatestSampleResponse> latest();

    @GET("api/samples")
    Call<SamplesListResponse> samples(@Query("start") String start,
                                      @Query("end") String end,
                                      @Query("scope") String scope,
                                      @Query("limit") Integer limit);

    @GET("api/stats/connectivity-by-operator")
    Call<PercentResponse> connectivityByOperator(@Query("start") String start,
                                                  @Query("end") String end,
                                                  @Query("scope") String scope);

    @GET("api/stats/connectivity-by-network-type")
    Call<PercentResponse> connectivityByNetworkType(@Query("start") String start,
                                                     @Query("end") String end,
                                                     @Query("scope") String scope);

    @GET("api/stats/avg-signal-by-network-type")
    Call<AvgSignalResponse> avgSignalByNetworkType(@Query("start") String start,
                                                    @Query("end") String end,
                                                    @Query("scope") String scope);

    @GET("api/stats/avg-signal-by-device")
    Call<AvgByDeviceResponse> avgSignalByDevice(@Query("start") String start,
                                                 @Query("end") String end);

    @GET("api/stats/avg-sinr-by-network-type")
    Call<AvgSinrResponse> avgSinrByNetworkType(@Query("start") String start,
                                                @Query("end") String end,
                                                @Query("scope") String scope);
}
