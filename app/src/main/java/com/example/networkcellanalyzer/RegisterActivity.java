package com.example.networkcellanalyzer;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.networkcellanalyzer.api.ApiClient;
import com.example.networkcellanalyzer.api.ApiService;
import com.example.networkcellanalyzer.api.TokenStore;
import com.example.networkcellanalyzer.api.model.RegisterRequest;
import com.example.networkcellanalyzer.api.model.SimpleUserResponse;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private ApiService api;

    private EditText editUsername;
    private EditText editPassword;
    private EditText editPasswordConfirm;
    private Button buttonRegister;
    private TextView textError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        api = ApiClient.get(new TokenStore(this));

        editUsername = findViewById(R.id.editUsername);
        editPassword = findViewById(R.id.editPassword);
        editPasswordConfirm = findViewById(R.id.editPasswordConfirm);
        buttonRegister = findViewById(R.id.buttonRegister);
        textError = findViewById(R.id.textError);

        buttonRegister.setOnClickListener(v -> attemptRegister());
        findViewById(R.id.textBackToLogin).setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String u = editUsername.getText().toString().trim();
        String p = editPassword.getText().toString();
        String pc = editPasswordConfirm.getText().toString();

        if (u.isEmpty() || p.length() < 4) {
            showError("Username required and password must be at least 4 characters.");
            return;
        }
        if (!p.equals(pc)) {
            showError("Passwords do not match.");
            return;
        }
        setBusy(true);
        api.register(new RegisterRequest(u, p)).enqueue(new Callback<SimpleUserResponse>() {
            @Override public void onResponse(Call<SimpleUserResponse> call, Response<SimpleUserResponse> resp) {
                setBusy(false);
                if (resp.isSuccessful()) {
                    Toast.makeText(RegisterActivity.this, "Account created — please log in.", Toast.LENGTH_LONG).show();
                    finish();
                } else if (resp.code() == 409) {
                    showError("Username already taken.");
                } else {
                    showError("Registration failed (" + resp.code() + "): " + bodyText(resp.errorBody()));
                }
            }

            @Override public void onFailure(Call<SimpleUserResponse> call, Throwable t) {
                setBusy(false);
                showError("Network error: " + t.getMessage());
            }
        });
    }

    private String bodyText(ResponseBody body) {
        if (body == null) return "";
        try {
            return body.string();
        } catch (Exception e) {
            return "";
        }
    }

    private void setBusy(boolean busy) {
        buttonRegister.setEnabled(!busy);
        buttonRegister.setText(busy ? "Creating..." : "Create account");
    }

    private void showError(String msg) {
        textError.setText(msg);
        textError.setVisibility(View.VISIBLE);
    }
}
