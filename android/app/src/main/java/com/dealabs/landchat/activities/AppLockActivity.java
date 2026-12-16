package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.dealabs.landchat.R;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.ThemeUtils;

public class AppLockActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_lock);

        PrefsManager prefs = new PrefsManager(this);
        EditText etPin = findViewById(R.id.etUnlockPin);
        Button btnUnlock = findViewById(R.id.btnUnlockPin);
        TextView btnBio = findViewById(R.id.btnUnlockBiometric);

        btnUnlock.setOnClickListener(v -> {
            String entered = etPin.getText().toString().trim();
            String saved = prefs.getAppLockPin();
            if (saved.isEmpty() || saved.equals(entered)) {
                unlockSuccess();
            } else {
                Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
            }
        });

        btnBio.setOnClickListener(v -> showBiometric());
        if (prefs.isBiometricEnabled()) {
            showBiometric();
        }
    }

    private void showBiometric() {
        BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        unlockSuccess();
                    }
                });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("DEA Labs Land Chat")
                .setSubtitle("Authenticate to unlock your LAN chats")
                .setNegativeButtonText("Use PIN")
                .build();
        prompt.authenticate(info);
    }

    private void unlockSuccess() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
