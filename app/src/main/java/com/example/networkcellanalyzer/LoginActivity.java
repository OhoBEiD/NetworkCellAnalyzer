package com.example.networkcellanalyzer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.networkcellanalyzer.api.ApiClient;
import com.example.networkcellanalyzer.api.ApiService;
import com.example.networkcellanalyzer.api.TokenStore;
import com.example.networkcellanalyzer.api.model.LoginRequest;
import com.example.networkcellanalyzer.api.model.LoginResponse;
import com.example.networkcellanalyzer.util.DeviceIds;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private TokenStore tokens;
    private ApiService api;

    private EditText editUsername;
    private EditText editPassword;
    private Button buttonLogin;
    private TextView textError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tokens = new TokenStore(this);
        if (tokens.isLoggedIn()) {
            goToMain();
            return;
        }

        setContentView(R.layout.activity_login);
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        api = ApiClient.get(tokens);

        editUsername = findViewById(R.id.editUsername);
        editPassword = findViewById(R.id.editPassword);
        buttonLogin = findViewById(R.id.buttonLogin);
        textError = findViewById(R.id.textError);

        buttonLogin.setOnClickListener(v -> attemptLogin());
        findViewById(R.id.textGoToRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String u = editUsername.getText().toString().trim();
        String p = editPassword.getText().toString();
        if (u.isEmpty() || p.isEmpty()) {
            showError("Username and password are required.");
            return;
        }
        setBusy(true);

        LoginRequest req = new LoginRequest(u, p, DeviceIds.androidId(this), DeviceIds.wifiMac(this));
        api.login(req).enqueue(new Callback<LoginResponse>() {
            @Override public void onResponse(Call<LoginResponse> call, Response<LoginResponse> resp) {
                setBusy(false);
                if (resp.isSuccessful() && resp.body() != null) {
                    LoginResponse body = resp.body();
                    tokens.save(body.token, u, body.deviceId);
                    goToMain();
                } else if (resp.code() == 401) {
                    showError("Invalid username or password.");
                } else {
                    showError("Login failed (" + resp.code() + "). Is the server reachable?");
                }
            }

            @Override public void onFailure(Call<LoginResponse> call, Throwable t) {
                setBusy(false);
                showError("Network error: " + t.getMessage());
            }
        });
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setBusy(boolean busy) {
        buttonLogin.setEnabled(!busy);
        buttonLogin.setText(busy ? "Logging in..." : "Log in");
    }

    private void showError(String msg) {
        textError.setText(msg);
        textError.setVisibility(View.VISIBLE);
    }
}
