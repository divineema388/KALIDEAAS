package com.dealabs.landchat.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.R;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.SoundManager;
import com.dealabs.landchat.utils.ThemeUtils;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.btnBackSettings).setOnClickListener(v -> finish());
        PrefsManager prefs = new PrefsManager(this);
        SoundManager sm = SoundManager.getInstance(this);

        MaterialButtonToggleGroup themeGroup = findViewById(R.id.toggleThemeMode);
        String currentTheme = prefs.getThemeMode();
        if ("amoled".equals(currentTheme)) themeGroup.check(R.id.btnThemeAmoled);
        else if ("light".equals(currentTheme)) themeGroup.check(R.id.btnThemeLight);
        else themeGroup.check(R.id.btnThemeDark);

        themeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnThemeAmoled) prefs.setThemeMode("amoled");
            else if (checkedId == R.id.btnThemeLight) prefs.setThemeMode("light");
            else prefs.setThemeMode("dark");
            recreate();
        });

        TextView tvWallpaper = findViewById(R.id.btnWallpaperPicker);
        String[] wallpapers = ThemeUtils.getWallpaperNames();
        tvWallpaper.setText("Chat Wallpaper · " + wallpapers[prefs.getWallpaperIndex()]);
        tvWallpaper.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Choose Chat Wallpaper")
                .setItems(wallpapers, (d, which) -> {
                    prefs.setWallpaperIndex(which);
                    tvWallpaper.setText("Chat Wallpaper · " + wallpapers[which]);
                }).show());

        MaterialSwitch swSound = findViewById(R.id.switchMasterSound);
        swSound.setChecked(prefs.isSoundMasterEnabled());
        swSound.setOnCheckedChangeListener((b, checked) -> prefs.setSoundMasterEnabled(checked));

        Slider sliderVol = findViewById(R.id.sliderSoundVolume);
        sliderVol.setValue(prefs.getSoundVolume());
        sliderVol.addOnChangeListener((s, val, fromUser) -> prefs.setSoundVolume(val));

        MaterialSwitch swVib = findViewById(R.id.switchVibration);
        swVib.setChecked(prefs.isVibrationEnabled());
        swVib.setOnCheckedChangeListener((b, checked) -> prefs.setVibrationEnabled(checked));

        TextView tvPack = findViewById(R.id.btnSoundPackPicker);
        tvPack.setText("Sound Pack · " + prefs.getSoundPack().toUpperCase());
        String[] packs = {"crimson", "minimal", "retro"};
        tvPack.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Select Sound Pack")
                .setItems(packs, (d, which) -> {
                    prefs.setSoundPack(packs[which]);
                    tvPack.setText("Sound Pack · " + packs[which].toUpperCase());
                    sm.play(SoundManager.SoundType.RECEIVED_CHAT);
                }).show());

        Button btnPreview = findViewById(R.id.btnPreviewSounds);
        btnPreview.setOnClickListener(v -> sm.play(SoundManager.SoundType.RECEIVED_NOTIF));

        MaterialSwitch swReceipts = findViewById(R.id.switchReadReceipts);
        swReceipts.setChecked(prefs.isReadReceiptsEnabled());
        swReceipts.setOnCheckedChangeListener((b, checked) -> prefs.setReadReceiptsEnabled(checked));

        MaterialSwitch swLock = findViewById(R.id.switchAppLock);
        swLock.setChecked(prefs.isAppLockEnabled());
        swLock.setOnCheckedChangeListener((b, checked) -> {
            if (checked) {
                EditText pinInput = new EditText(this);
                pinInput.setHint("Set 4-digit PIN");
                new AlertDialog.Builder(this)
                        .setTitle("Enable App Lock")
                        .setView(pinInput)
                        .setPositiveButton("Save", (d, w) -> {
                            prefs.setAppLockPin(pinInput.getText().toString().trim());
                            prefs.setAppLockEnabled(true);
                            prefs.setBiometricEnabled(true);
                            Toast.makeText(this, "App Lock enabled", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", (d, w) -> swLock.setChecked(false))
                        .show();
            } else {
                prefs.setAppLockEnabled(false);
            }
        });
    }
}
