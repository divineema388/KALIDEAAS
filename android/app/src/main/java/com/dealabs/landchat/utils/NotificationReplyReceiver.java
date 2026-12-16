package com.dealabs.landchat.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.core.app.RemoteInput;

import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.network.LanForegroundService;

import java.util.UUID;

public class NotificationReplyReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle remoteInput = RemoteInput.getResultsFromIntent(intent);
        if (remoteInput == null) return;
        CharSequence replyText = remoteInput.getCharSequence(NotificationUtils.KEY_TEXT_REPLY);
        String roomId = intent.getStringExtra("room_id");
        if (replyText == null || replyText.length() == 0) return;

        PrefsManager prefs = new PrefsManager(context);
        LanPacket packet = new LanPacket(
                LanPacket.TYPE_MESSAGE,
                prefs.getDisplayName(),
                prefs.getUserId(),
                replyText.toString().trim(),
                UUID.randomUUID().toString()
        );
        LanForegroundService.sendPacketFromNotification(context, roomId, packet);
    }
}
