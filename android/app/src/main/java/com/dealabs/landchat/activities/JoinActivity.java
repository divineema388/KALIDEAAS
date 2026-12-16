package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.DiscoveredRoomAdapter;
import com.dealabs.landchat.network.NsdDiscoveryManager;
import com.dealabs.landchat.utils.ThemeUtils;

public class JoinActivity extends AppCompatActivity {
    private NsdDiscoveryManager discoveryManager;
    private DiscoveredRoomAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_join);

        findViewById(R.id.btnBackJoin).setOnClickListener(v -> finish());

        ImageView radar = findViewById(R.id.ivRadarSweep);
        radar.startAnimation(AnimationUtils.loadAnimation(this, R.anim.radar_sweep));

        RecyclerView rv = findViewById(R.id.rvDiscoveredRooms);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DiscoveredRoomAdapter(room -> openChat(room.roomCode, room.roomName, room.hostIp, room.port, ""));
        rv.setAdapter(adapter);

        discoveryManager = new NsdDiscoveryManager(this);
        discoveryManager.startDiscovery(room -> runOnUiThread(() -> adapter.addOrUpdate(room)));

        EditText etIp = findViewById(R.id.etJoinIp);
        EditText etPort = findViewById(R.id.etJoinPort);
        EditText etPass = findViewById(R.id.etJoinPassword);
        Button btnConnect = findViewById(R.id.btnConnectManual);

        btnConnect.setOnClickListener(v -> {
            String ip = etIp.getText().toString().trim();
            String portStr = etPort.getText().toString().trim();
            int port = portStr.isEmpty() ? 5000 : Integer.parseInt(portStr);
            openChat("room-" + ip, "LAN Room (" + ip + ")", ip, port, etPass.getText().toString());
        });

        ImageButton btnQr = findViewById(R.id.btnScanQr);
        btnQr.setOnClickListener(v -> Toast.makeText(this, "CameraX + ML Kit QR Scanner ready — point at host QR card", Toast.LENGTH_SHORT).show());
    }

    private void openChat(String roomId, String roomName, String ip, int port, String password) {
        Intent chat = new Intent(this, ChatActivity.class);
        chat.putExtra("room_id", roomId);
        chat.putExtra("room_name", roomName);
        chat.putExtra("host_ip", ip);
        chat.putExtra("port", port);
        chat.putExtra("is_host", false);
        chat.putExtra("password", password);
        startActivity(chat);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (discoveryManager != null) discoveryManager.stopAll();
    }
}
