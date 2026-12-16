package com.dealabs.landchat.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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

    private EditText etIp;
    private EditText etPort;
    private EditText etPass;

    private final ActivityResultLauncher<Intent> qrLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String payload = result.getData().getStringExtra("qr_payload");
                    handleQrPayload(payload);
                }
            });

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
        adapter = new DiscoveredRoomAdapter(room -> openChat("room-" + room.roomCode, room.roomName, room.hostIp, room.port, ""));
        rv.setAdapter(adapter);

        discoveryManager = new NsdDiscoveryManager(this);
        discoveryManager.startDiscovery(room -> runOnUiThread(() -> adapter.addOrUpdate(room)));

        etIp = findViewById(R.id.etJoinIp);
        etPort = findViewById(R.id.etJoinPort);
        etPass = findViewById(R.id.etJoinPassword);
        Button btnConnect = findViewById(R.id.btnConnectManual);

        btnConnect.setOnClickListener(v -> {
            String ip = etIp.getText().toString().trim();
            String portStr = etPort.getText().toString().trim();
            int port = portStr.isEmpty() ? 5000 : Integer.parseInt(portStr);
            openChat("room-" + ip, "LAN Room (" + ip + ")", ip, port, etPass.getText().toString());
        });

        ImageButton btnQr = findViewById(R.id.btnScanQr);
        btnQr.setOnClickListener(v -> qrLauncher.launch(new Intent(this, QrScannerActivity.class)));
    }

    private void handleQrPayload(String raw) {
        if (raw == null || raw.isEmpty()) return;
        if (raw.startsWith("DEALABS_LANDCHAT|")) {
            String[] parts = raw.split("\\|");
            if (parts.length >= 6) {
                String roomName = parts[1];
                String ip = parts[2];
                int port = Integer.parseInt(parts[3]);
                String code = parts[4];
                boolean hasPassword = "1".equals(parts[5]);

                etIp.setText(ip);
                etPort.setText(String.valueOf(port));

                if (hasPassword) {
                    EditText passInput = new EditText(this);
                    passInput.setHint("Enter Room Password");
                    new AlertDialog.Builder(this)
                            .setTitle("Password Required: " + roomName)
                            .setView(passInput)
                            .setPositiveButton("Join", (d, w) -> openChat("room-" + code, roomName, ip, port, passInput.getText().toString()))
                            .setNegativeButton("Cancel", null)
                            .show();
                } else {
                    openChat("room-" + code, roomName, ip, port, "");
                }
                return;
            }
        }
        Toast.makeText(this, "Scanned QR: " + raw, Toast.LENGTH_SHORT).show();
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
