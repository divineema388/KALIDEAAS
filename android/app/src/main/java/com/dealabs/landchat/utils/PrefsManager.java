package com.dealabs.landchat.utils;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

public class PrefsManager {
    private static final String PREF_NAME = "dea_labs_land_chat_prefs";
    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isOnboardingCompleted() { return prefs.getBoolean("onboarding_done", false); }
    public void setOnboardingCompleted(boolean done) { prefs.edit().putBoolean("onboarding_done", done).apply(); }

    public boolean isProfileSetupCompleted() { return prefs.getBoolean("profile_done", false); }
    public void setProfileSetupCompleted(boolean done) { prefs.edit().putBoolean("profile_done", done).apply(); }

    public String getUserId() {
        String id = prefs.getString("user_id", null);
        if (id == null) {
            id = "peer-" + UUID.randomUUID().toString().substring(0, 8);
            prefs.edit().putString("user_id", id).apply();
        }
        return id;
    }

    public String getDisplayName() { return prefs.getString("display_name", "Crimson User"); }
    public void setDisplayName(String name) { prefs.edit().putString("display_name", name).apply(); }

    public String getAboutStatus() { return prefs.getString("about_status", "On LAN · Offline & Encrypted"); }
    public void setAboutStatus(String about) { prefs.edit().putString("about_status", about).apply(); }

    public String getAvatarEmoji() { return prefs.getString("avatar_emoji", "🦊"); }
    public void setAvatarEmoji(String emoji) { prefs.edit().putString("avatar_emoji", emoji).apply(); }

    public String getAccentColor() { return prefs.getString("accent_color", "#E11D48"); }
    public void setAccentColor(String hex) { prefs.edit().putString("accent_color", hex).apply(); }

    public String getThemeMode() { return prefs.getString("theme_mode", "dark"); } // dark, light, amoled
    public void setThemeMode(String mode) { prefs.edit().putString("theme_mode", mode).apply(); }

    public int getWallpaperIndex() { return prefs.getInt("wallpaper_index", 0); } // 0..4
    public void setWallpaperIndex(int idx) { prefs.edit().putInt("wallpaper_index", idx).apply(); }

    public boolean isSoundMasterEnabled() { return prefs.getBoolean("sound_master", true); }
    public void setSoundMasterEnabled(boolean enabled) { prefs.edit().putBoolean("sound_master", enabled).apply(); }

    public float getSoundVolume() { return prefs.getFloat("sound_volume", 0.85f); }
    public void setSoundVolume(float vol) { prefs.edit().putFloat("sound_volume", vol).apply(); }

    public String getSoundPack() { return prefs.getString("sound_pack", "crimson"); } // crimson, minimal, retro
    public void setSoundPack(String pack) { prefs.edit().putString("sound_pack", pack).apply(); }

    public boolean isVibrationEnabled() { return prefs.getBoolean("vibration_enabled", true); }
    public void setVibrationEnabled(boolean enabled) { prefs.edit().putBoolean("vibration_enabled", enabled).apply(); }

    public boolean isReadReceiptsEnabled() { return prefs.getBoolean("read_receipts", true); }
    public void setReadReceiptsEnabled(boolean enabled) { prefs.edit().putBoolean("read_receipts", enabled).apply(); }

    public boolean isAppLockEnabled() { return prefs.getBoolean("app_lock_enabled", false); }
    public void setAppLockEnabled(boolean enabled) { prefs.edit().putBoolean("app_lock_enabled", enabled).apply(); }

    public String getAppLockPin() { return prefs.getString("app_lock_pin", ""); }
    public void setAppLockPin(String pin) { prefs.edit().putString("app_lock_pin", pin).apply(); }

    public boolean isBiometricEnabled() { return prefs.getBoolean("biometric_enabled", false); }
    public void setBiometricEnabled(boolean enabled) { prefs.edit().putBoolean("biometric_enabled", enabled).apply(); }

    public int getFontSizeSp() { return prefs.getInt("font_size_sp", 15); }
    public void setFontSizeSp(int sp) { prefs.edit().putInt("font_size_sp", sp).apply(); }
}
