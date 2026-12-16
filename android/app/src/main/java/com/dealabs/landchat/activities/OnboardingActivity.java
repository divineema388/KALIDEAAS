package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.OnboardingAdapter;
import com.dealabs.landchat.utils.PrefsManager;

public class OnboardingActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        ViewPager2 pager = findViewById(R.id.viewPagerOnboarding);
        pager.setAdapter(new OnboardingAdapter());

        Button btnNext = findViewById(R.id.btnNextOnboarding);
        TextView btnSkip = findViewById(R.id.btnSkip);

        btnNext.setOnClickListener(v -> {
            if (pager.getCurrentItem() < 2) {
                pager.setCurrentItem(pager.getCurrentItem() + 1, true);
            } else {
                completeOnboarding();
            }
        });

        btnSkip.setOnClickListener(v -> completeOnboarding());
    }

    private void completeOnboarding() {
        new PrefsManager(this).setOnboardingCompleted(true);
        startActivity(new Intent(this, ProfileSetupActivity.class));
        finish();
    }
}
