package com.dealabs.landchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.RecentChatAdapter;
import com.dealabs.landchat.database.AppDatabase;
import com.dealabs.landchat.database.ChatRoomEntity;
import com.dealabs.landchat.utils.NetworkUtils;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.ThemeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.List;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {
    private RecentChatAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        PrefsManager prefs = new PrefsManager(this);
        TextView tvIp = findViewById(R.id.tvHomeIpSubtitle);
        tvIp.setText("LAN READY · " + NetworkUtils.getLocalIpv4Address(this) + ":5000");

        TextView tvAvatar = findViewById(R.id.tvProfileAvatarChip);
        tvAvatar.setText(prefs.getAvatarEmoji());
        tvAvatar.setOnClickListener(v -> startActivity(new Intent(this, ProfileSetupActivity.class)));

        findViewById(R.id.cardHostRoom).setOnClickListener(v -> startActivity(new Intent(this, HostActivity.class)));
        findViewById(R.id.cardJoinRoom).setOnClickListener(v -> startActivity(new Intent(this, JoinActivity.class)));

        ExtendedFloatingActionButton fab = findViewById(R.id.fabDiscoverRooms);
        fab.setOnClickListener(v -> startActivity(new Intent(this, JoinActivity.class)));

        RecyclerView rv = findViewById(R.id.rvRecentChats);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecentChatAdapter(new RecentChatAdapter.OnRoomClick() {
            @Override
            public void onClick(ChatRoomEntity room) {
                Intent i = new Intent(HomeActivity.this, ChatActivity.class);
                i.putExtra("room_id", room.roomId);
                i.putExtra("room_name", room.roomName);
                i.putExtra("host_ip", room.hostIp);
                i.putExtra("port", room.port);
                i.putExtra("is_host", room.isHostedByMe);
                startActivity(i);
            }

            @Override
            public void onDeleteHostedRoom(ChatRoomEntity room) {
                new android.app.AlertDialog.Builder(HomeActivity.this)
                        .setTitle("Delete Hosted Room?")
                        .setMessage("Close and permanently delete \"" + room.roomName + "\" and its messages?")
                        .setPositiveButton("Delete Room", (d, w) -> Executors.newSingleThreadExecutor().execute(() -> {
                            AppDatabase db = AppDatabase.getInstance(HomeActivity.this);
                            db.messageDao().clearRoom(room.roomId);
                            db.roomDao().deleteRoom(room.roomId);
                            loadRecentRooms();
                        }))
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        rv.setAdapter(adapter);

        // Swipe left to archive, swipe right to delete
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {
                ChatRoomEntity room = adapter.getRoomAt(vh.getBindingAdapterPosition());
                Executors.newSingleThreadExecutor().execute(() -> {
                    if (dir == ItemTouchHelper.LEFT) {
                        AppDatabase.getInstance(HomeActivity.this).roomDao().setArchived(room.roomId, true);
                    } else {
                        AppDatabase.getInstance(HomeActivity.this).roomDao().deleteRoom(room.roomId);
                    }
                    loadRecentRooms();
                });
            }
        }).attachToRecyclerView(rv);

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_rooms) {
                startActivity(new Intent(this, HostActivity.class));
            } else if (id == R.id.nav_discover) {
                startActivity(new Intent(this, JoinActivity.class));
            } else if (id == R.id.nav_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
            }
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRecentRooms();
    }

    private void loadRecentRooms() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<ChatRoomEntity> list = AppDatabase.getInstance(this).roomDao().getActiveRooms();
            runOnUiThread(() -> adapter.setRooms(list));
        });
    }
}
