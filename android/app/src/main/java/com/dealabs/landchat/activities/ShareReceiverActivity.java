package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.network.LanForegroundService;
import com.dealabs.landchat.utils.PrefsManager;

import java.util.UUID;

public class ShareReceiverActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        String action = intent.getAction();
        String type = intent.getType();

        if (Intent.ACTION_SEND.equals(action) && type != null && "text/plain".equals(type)) {
            String sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (sharedText != null) {
                PrefsManager prefs = new PrefsManager(this);
                LanPacket packet = new LanPacket(LanPacket.TYPE_MESSAGE, prefs.getDisplayName(), prefs.getUserId(), sharedText, UUID.randomUUID().toString());
                LanForegroundService.sendPacketFromNotification(this, "room-default", packet);
                Toast.makeText(this, "Shared to active DEA Labs LAN chat", Toast.LENGTH_SHORT).show();
            }
        }
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
