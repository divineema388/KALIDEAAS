package com.dealabs.landchat;

import android.app.Application;

import com.dealabs.landchat.utils.NotificationUtils;
import com.dealabs.landchat.utils.SoundManager;
import com.dealabs.landchat.utils.ThemeUtils;

public class LandChatApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeUtils.applySavedTheme(this);
        NotificationUtils.createNotificationChannels(this);
        SoundManager.getInstance(this).preloadSounds();
    }
}
