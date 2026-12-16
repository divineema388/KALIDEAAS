package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.ConnectedPeerAdapter;
import com.dealabs.landchat.database.AppDatabase;
import com.dealabs.landchat.database.ChatRoomEntity;
import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.models.UserProfile;
import com.dealabs.landchat.network.LanForegroundService;
import com.dealabs.landchat.network.LanHostServer;
import com.dealabs.landchat.network.NsdDiscoveryManager;
import com.dealabs.landchat.utils.NetworkUtils;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.QrUtils;
import com.dealabs.landchat.utils.SoundManager;
import com.dealabs.landchat.utils.ThemeUtils;

import java.util.List;
import java.util.concurrent.Executors;

public class HostActivity extends AppCompatActivity {
    private LanHostServer hostServer;
    private NsdDiscoveryManager discoveryManager;
    private ConnectedPeerAdapter peerAdapter;
    private String roomCode;
    private String hostIp;
    private boolean hosting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_host);

        findViewById(R.id.btnBackHost).setOnClickListener(v -> finish());
        PrefsManager prefs = new PrefsManager(this);

        hostIp = NetworkUtils.getLocalIpv4Address(this);
        roomCode = NetworkUtils.generateSixDigitRoomCode();

        EditText etRoomName = findViewById(R.id.etRoomName);
        EditText etPassword = findViewById(R.id.etRoomPassword);
        TextView tvAddr = findViewById(R.id.tvHostAddress);
        TextView tvCode = findViewById(R.id.tvRoomCode);
        ImageView ivQr = findViewById(R.id.ivHostQr);
        View liveDot = findViewById(R.id.vLiveDot);
        TextView tvLive = findViewById(R.id.tvLiveBadge);
        Button btnStart = findViewById(R.id.btnStartHosting);
        Button btnShare = findViewById(R.id.btnShareRoom);

        tvAddr.setText(hostIp + " : " + NetworkUtils.DEFAULT_PORT);
        tvCode.setText("CODE: " + roomCode);

        String payload = NetworkUtils.buildSharePayload(etRoomName.getText().toString(), hostIp, NetworkUtils.DEFAULT_PORT, roomCode, false);
        ivQr.setImageBitmap(QrUtils.generateCrimsonQr(payload, 420));

        RecyclerView rvPeers = findViewById(R.id.rvConnectedPeers);
        rvPeers.setLayoutManager(new LinearLayoutManager(this));
        peerAdapter = new ConnectedPeerAdapter(new ConnectedPeerAdapter.PeerHostAction() {
            @Override
            public void onMute(UserProfile peer) {
                if (hostServer != null) hostServer.toggleMutePeer(peer.userId);
            }

            @Override
            public void onKick(UserProfile peer) {
                if (hostServer != null) hostServer.kickPeer(peer.userId);
            }
        });
        rvPeers.setAdapter(peerAdapter);

        btnStart.setOnClickListener(v -> {
            String roomName = etRoomName.getText().toString().trim();
            if (roomName.isEmpty()) roomName = "Crimson War Room";
            String pass = etPassword.getText().toString();

            if (!hosting) {
                try {
                    hostServer = new LanHostServer(NetworkUtils.DEFAULT_PORT, roomName, prefs.getUserId(), prefs.getDisplayName(), pass,
                            new LanHostServer.HostListener() {
                                @Override public void onPacketReceived(LanPacket packet) {}
                                @Override public void onPeersChanged(List<UserProfile> peers) {
                                    runOnUiThread(() -> peerAdapter.setPeers(peers));
                                }
                                @Override public void onServerError(String message) {
                                    runOnUiThread(() -> SoundManager.getInstance(HostActivity.this).play(SoundManager.SoundType.ERROR));
                                }
                            });
                    hostServer.start();
                    LanForegroundService.setActiveHost(hostServer);

                    discoveryManager = new NsdDiscoveryManager(this);
                    discoveryManager.advertiseRoom(roomName, roomCode, hostIp, NetworkUtils.DEFAULT_PORT, !pass.isEmpty(), prefs.getDisplayName());

                    Intent svc = new Intent(this, LanForegroundService.class);
                    svc.putExtra("mode", "Hosting LAN Room");
                    svc.putExtra("room_name", roomName);
                    ContextCompat.startForegroundService(this, svc);

                    String finalName = roomName;
                    Executors.newSingleThreadExecutor().execute(() -> {
                        ChatRoomEntity entity = new ChatRoomEntity("room-" + roomCode, finalName, hostIp, NetworkUtils.DEFAULT_PORT, false);
                        entity.roomCode = roomCode;
                        entity.isPasswordProtected = !pass.isEmpty();
                        entity.isHostedByMe = true;
                        AppDatabase.getInstance(this).roomDao().upsert(entity);
                    });

                    hosting = true;
                    liveDot.setVisibility(View.VISIBLE);
                    tvLive.setVisibility(View.VISIBLE);
                    liveDot.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulse_live_dot));
                    btnStart.setText("Open Room Chat");
                    Button btnDeleteRoom = findViewById(R.id.btnDeleteHostRoom);
                    btnDeleteRoom.setVisibility(View.VISIBLE);
                    btnDeleteRoom.setOnClickListener(del -> {
                        if (hostServer != null) hostServer.stop();
                        if (discoveryManager != null) discoveryManager.stopAll();
                        LanForegroundService.setActiveHost(null);
                        Executors.newSingleThreadExecutor().execute(() -> {
                            AppDatabase db = AppDatabase.getInstance(this);
                            db.messageDao().clearRoom("room-" + roomCode);
                            db.roomDao().deleteRoom("room-" + roomCode);
                        });
                        Toast.makeText(this, "Hosted room deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                    SoundManager.getInstance(this).play(SoundManager.SoundType.USER_JOINED);
                } catch (Exception e) {
                    Toast.makeText(this, "Error starting host: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            } else {
                Intent chat = new Intent(this, ChatActivity.class);
                chat.putExtra("room_id", "room-" + roomCode);
                chat.putExtra("room_name", roomName);
                chat.putExtra("host_ip", hostIp);
                chat.putExtra("port", NetworkUtils.DEFAULT_PORT);
                chat.putExtra("is_host", true);
                chat.putExtra("password", pass);
                startActivity(chat);
            }
        });

        btnShare.setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, "Join my DEA Labs Land Chat room!\nIP: " + hostIp + ":" + NetworkUtils.DEFAULT_PORT + "\nCode: " + roomCode);
            startActivity(Intent.createChooser(share, "Share LAN Room"));
        });
    }
}
