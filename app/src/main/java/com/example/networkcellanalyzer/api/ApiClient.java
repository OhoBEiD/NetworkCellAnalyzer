package com.example.networkcellanalyzer.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    /**
     * Backend base URL. Pick one:
     *   - Emulator + local Flask:  "http://10.0.2.2:5050/"
     *   - Real device on same LAN: "http://<laptop-LAN-IP>:5050/"
     *   - Railway / cloud deploy:  "https://<your-app>.up.railway.app/"   ← preferred for sharing the APK
     *
     * The HTTPS Railway URL works without any cleartext-traffic exception.
     * The two HTTP options are already whitelisted in res/xml/network_security_config.xml.
     */
    public static final String BASE_URL = "https://9b99-185-187-94-46.ngrok-free.app/";

    private static volatile ApiService service;

    private ApiClient() {}

    public static ApiService get(TokenStore tokens) {
        if (service == null) {
            synchronized (ApiClient.class) {
                if (service == null) {
                    service = build(tokens);
                }
            }
        }
        return service;
    }

    private static ApiService build(TokenStore tokens) {
        HttpLoggingInterceptor logger = new HttpLoggingInterceptor();
        logger.setLevel(HttpLoggingInterceptor.Level.BASIC);

        Interceptor authInterceptor = chain -> {
            Request original = chain.request();
            Request.Builder builder = original.newBuilder()
                    .header("ngrok-skip-browser-warning", "true");
            String token = tokens.getToken();
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            return chain.proceed(builder.build());
        };

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(authInterceptor)
                .addInterceptor(logger)
                .build();

        Gson gson = new GsonBuilder().serializeNulls().create();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        return retrofit.create(ApiService.class);
    }
}
