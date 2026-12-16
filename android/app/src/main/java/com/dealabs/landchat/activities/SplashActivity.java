package com.dealabs.landchat.activities;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.R;
import com.dealabs.landchat.utils.PrefsManager;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View glow = findViewById(R.id.splashGlow);
        ObjectAnimator pulse = ObjectAnimator.ofFloat(glow, "alpha", 0.22f, 0.58f);
        pulse.setDuration(1000);
        pulse.setRepeatMode(ObjectAnimator.REVERSE);
        pulse.setRepeatCount(ObjectAnimator.INFINITE);
        pulse.start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            PrefsManager prefs = new PrefsManager(this);
            Intent next;
            if (!prefs.isOnboardingCompleted()) {
                next = new Intent(this, OnboardingActivity.class);
            } else if (!prefs.isProfileSetupCompleted()) {
                next = new Intent(this, ProfileSetupActivity.class);
            } else if (prefs.isAppLockEnabled()) {
                next = new Intent(this, AppLockActivity.class);
            } else {
                next = new Intent(this, HomeActivity.class);
            }
            startActivity(next);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 2000);
    }
}
