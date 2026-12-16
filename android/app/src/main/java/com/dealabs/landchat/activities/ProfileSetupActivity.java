package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.R;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.SoundManager;
import com.dealabs.landchat.utils.ThemeUtils;

public class ProfileSetupActivity extends AppCompatActivity {
    private static final String[] EMOJIS = {"🦊", "🐺", "🦁", "🐉", "⚡", "🔥", "🛡️", "🐼", "🦅", "🎧"};
    private String selectedEmoji = "🦊";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_setup);

        PrefsManager prefs = new PrefsManager(this);
        selectedEmoji = prefs.getAvatarEmoji();

        TextView tvSelected = findViewById(R.id.tvSelectedAvatar);
        tvSelected.setText(selectedEmoji);

        EditText etName = findViewById(R.id.etDisplayName);
        EditText etAbout = findViewById(R.id.etAboutStatus);
        etName.setText(prefs.getDisplayName());
        etAbout.setText(prefs.getAboutStatus());

        LinearLayout row = findViewById(R.id.avatarPickerRow);
        for (String emoji : EMOJIS) {
            TextView tv = new TextView(this);
            tv.setText(emoji);
            tv.setTextSize(26);
            tv.setPadding(24, 16, 24, 16);
            tv.setOnClickListener(v -> {
                selectedEmoji = emoji;
                tvSelected.setText(emoji);
                SoundManager.getInstance(this).performHaptic(v, 18);
            });
            row.addView(tv);
        }

        Button btnSave = findViewById(R.id.btnSaveProfile);
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) name = "Crimson User";
            prefs.setDisplayName(name);
            prefs.setAboutStatus(etAbout.getText().toString().trim());
            prefs.setAvatarEmoji(selectedEmoji);
            prefs.setProfileSetupCompleted(true);
            SoundManager.getInstance(this).play(SoundManager.SoundType.SENT);
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        });
    }
}
