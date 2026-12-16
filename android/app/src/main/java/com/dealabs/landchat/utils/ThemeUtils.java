package com.dealabs.landchat.utils;

import android.app.Activity;
import android.content.Context;

import com.dealabs.landchat.R;

public class ThemeUtils {
    public static void applySavedTheme(Context context) {
        PrefsManager prefs = new PrefsManager(context);
        String mode = prefs.getThemeMode();
        if (context instanceof Activity) {
            Activity activity = (Activity) context;
            switch (mode) {
                case "light":
                    activity.setTheme(R.style.Theme_CrimsonNoir_Light);
                    break;
                case "amoled":
                    activity.setTheme(R.style.Theme_CrimsonNoir_Amoled);
                    break;
                default:
                    activity.setTheme(R.style.Theme_CrimsonNoir);
                    break;
            }
        }
    }

    public static String[] getWallpaperNames() {
        return new String[]{
                "Crimson Doodle (6%)",
                "AMOLED Pitch Black",
                "Crimson Deep Gradient",
                "Obsidian Geometric Grid",
                "Velvet Noir Mesh"
        };
    }
}
