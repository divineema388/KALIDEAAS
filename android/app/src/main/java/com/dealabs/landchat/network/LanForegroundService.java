package com.dealabs.landchat.network;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.dealabs.landchat.R;
import com.dealabs.landchat.activities.HomeActivity;
import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.utils.NotificationUtils;

public class LanForegroundService extends Service {
    public static final int SERVICE_NOTIF_ID = 5000;
    private static LanHostServer activeHostServer;
    private static LanClientSocket activeClientSocket;

    public class LocalBinder extends Binder {
        public LanForegroundService getService() {
            return LanForegroundService.this;
        }
    }

    private final IBinder binder = new LocalBinder();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String mode = intent != null ? intent.getStringExtra("mode") : "LAN Active";
        String room = intent != null ? intent.getStringExtra("room_name") : "DEA Labs Land Chat";

        Intent homeIntent = new Intent(this, HomeActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, homeIntent, PendingIntent.FLAG_IMMUTABLE);

        Notification notif = new NotificationCompat.Builder(this, NotificationUtils.CHANNEL_SERVICE)
                .setSmallIcon(R.drawable.ic_dea_logo)
                .setContentTitle(room)
                .setContentText(mode + " · Port 5000 · Offline LAN")
                .setOngoing(true)
                .setColor(getColor(R.color.crimson_primary))
                .setContentIntent(pi)
                .build();

        startForeground(SERVICE_NOTIF_ID, notif);
        return START_STICKY;
    }

    public static void setActiveHost(LanHostServer server) { activeHostServer = server; }
    public static LanHostServer getActiveHost() { return activeHostServer; }

    public static void setActiveClient(LanClientSocket client) { activeClientSocket = client; }
    public static LanClientSocket getActiveClient() { return activeClientSocket; }

    public static void sendPacketFromNotification(Context context, String roomId, LanPacket packet) {
        if (activeHostServer != null) {
            activeHostServer.broadcastPacket(packet);
        } else if (activeClientSocket != null) {
            activeClientSocket.sendPacket(packet);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
