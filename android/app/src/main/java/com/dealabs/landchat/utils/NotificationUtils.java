package com.dealabs.landchat.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.RemoteInput;

import com.dealabs.landchat.R;
import com.dealabs.landchat.activities.ChatActivity;

public class NotificationUtils {
    public static final String CHANNEL_MESSAGES = "land_chat_messages";
    public static final String CHANNEL_SERVICE = "land_chat_service";
    public static final String KEY_TEXT_REPLY = "key_text_reply";
    private static final String GROUP_KEY_CHAT = "com.dealabs.landchat.CHAT_GROUP";

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm == null) return;

            NotificationChannel msgChannel = new NotificationChannel(
                    CHANNEL_MESSAGES,
                    context.getString(R.string.notif_channel_messages),
                    NotificationManager.IMPORTANCE_HIGH
            );
            msgChannel.setShowBadge(true);
            msgChannel.enableVibration(true);
            nm.createNotificationChannel(msgChannel);

            NotificationChannel srvChannel = new NotificationChannel(
                    CHANNEL_SERVICE,
                    context.getString(R.string.notif_channel_service),
                    NotificationManager.IMPORTANCE_LOW
            );
            srvChannel.setShowBadge(false);
            nm.createNotificationChannel(srvChannel);
        }
    }

    public static void showMessageNotification(Context context, String roomId, String roomName, String senderName, String messageBody, int unreadCount) {
        Intent openIntent = new Intent(context, ChatActivity.class);
        openIntent.putExtra("room_id", roomId);
        openIntent.putExtra("room_name", roomName);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                roomId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        RemoteInput remoteInput = new RemoteInput.Builder(KEY_TEXT_REPLY)
                .setLabel("Reply to " + senderName)
                .build();

        Intent replyIntent = new Intent(context, NotificationReplyReceiver.class);
        replyIntent.putExtra("room_id", roomId);
        PendingIntent replyPendingIntent = PendingIntent.getBroadcast(
                context,
                roomId.hashCode() + 1,
                replyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE
        );

        NotificationCompat.Action replyAction = new NotificationCompat.Action.Builder(
                R.drawable.ic_send_crimson,
                "Reply",
                replyPendingIntent
        ).addRemoteInput(remoteInput).build();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_MESSAGES)
                .setSmallIcon(R.drawable.ic_dea_logo)
                .setContentTitle(senderName + " · " + roomName)
                .setContentText(messageBody)
                .setColor(context.getColor(R.color.crimson_primary))
                .setAutoCancel(true)
                .setNumber(unreadCount)
                .setGroup(GROUP_KEY_CHAT)
                .setContentIntent(contentIntent)
                .addAction(replyAction)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        try {
            NotificationManagerCompat.from(context).notify(roomId.hashCode(), builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
