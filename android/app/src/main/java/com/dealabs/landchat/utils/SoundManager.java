package com.dealabs.landchat.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.HapticFeedbackConstants;
import android.view.View;

import com.dealabs.landchat.R;

import java.util.HashMap;
import java.util.Map;

public class SoundManager {
    public enum SoundType {
        SENT,
        RECEIVED_CHAT,
        RECEIVED_NOTIF,
        USER_JOINED,
        USER_LEFT,
        REACTION,
        RECORD_START,
        RECORD_STOP,
        ERROR
    }

    private static SoundManager instance;
    private final Context context;
    private final PrefsManager prefs;
    private SoundPool soundPool;
    private final Map<String, Integer> loadedIds = new HashMap<>();

    private SoundManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = new PrefsManager(this.context);
        initSoundPool();
    }

    public static synchronized SoundManager getInstance(Context context) {
        if (instance == null) {
            instance = new SoundManager(context);
        }
        return instance;
    }

    private void initSoundPool() {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build();
    }

    public void preloadSounds() {
        load("crimson_sent", R.raw.crimson_sent);
        load("crimson_received_chat", R.raw.crimson_received_chat);
        load("crimson_received_notif", R.raw.crimson_received_notif);
        load("crimson_join", R.raw.crimson_join);
        load("crimson_leave", R.raw.crimson_leave);
        load("crimson_reaction", R.raw.crimson_reaction);
        load("crimson_rec_start", R.raw.crimson_rec_start);
        load("crimson_rec_stop", R.raw.crimson_rec_stop);
        load("crimson_error", R.raw.crimson_error);

        load("minimal_sent", R.raw.minimal_sent);
        load("minimal_received_chat", R.raw.minimal_received_chat);
        load("minimal_received_notif", R.raw.minimal_received_notif);

        load("retro_sent", R.raw.retro_sent);
        load("retro_received_chat", R.raw.retro_received_chat);
        load("retro_received_notif", R.raw.retro_received_notif);
    }

    private void load(String key, int resId) {
        if (!loadedIds.containsKey(key)) {
            loadedIds.put(key, soundPool.load(context, resId, 1));
        }
    }

    public void play(SoundType type) {
        if (!prefs.isSoundMasterEnabled()) return;
        float vol = prefs.getSoundVolume();
        String pack = prefs.getSoundPack();
        String key = resolveKey(pack, type);
        Integer soundId = loadedIds.get(key);
        if (soundId == null) {
            soundId = loadedIds.get(resolveKey("crimson", type));
        }
        if (soundId != null) {
            soundPool.play(soundId, vol, vol, 1, 0, 1.0f);
        }
    }

    private String resolveKey(String pack, SoundType type) {
        switch (type) {
            case SENT: return pack + "_sent";
            case RECEIVED_CHAT: return pack + "_received_chat";
            case RECEIVED_NOTIF: return pack + "_received_notif";
            case USER_JOINED: return "crimson_join";
            case USER_LEFT: return "crimson_leave";
            case REACTION: return "crimson_reaction";
            case RECORD_START: return "crimson_rec_start";
            case RECORD_STOP: return "crimson_rec_stop";
            case ERROR: return "crimson_error";
            default: return "crimson_sent";
        }
    }

    public void performHaptic(View view, int ms) {
        if (!prefs.isVibrationEnabled()) return;
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            return;
        }
        Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        }
    }
}
