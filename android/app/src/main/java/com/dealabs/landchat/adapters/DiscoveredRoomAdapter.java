package com.dealabs.landchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.models.DiscoveredRoom;

import java.util.ArrayList;
import java.util.List;

public class DiscoveredRoomAdapter extends RecyclerView.Adapter<DiscoveredRoomAdapter.VH> {
    public interface OnJoinRoom {
        void onJoin(DiscoveredRoom room);
    }

    private final List<DiscoveredRoom> rooms = new ArrayList<>();
    private final OnJoinRoom listener;

    public DiscoveredRoomAdapter(OnJoinRoom listener) {
        this.listener = listener;
    }

    public void addOrUpdate(DiscoveredRoom room) {
        for (int i = 0; i < rooms.size(); i++) {
            if (rooms.get(i).hostIp.equals(room.hostIp) && rooms.get(i).port == room.port) {
                rooms.set(i, room);
                notifyItemChanged(i);
                return;
            }
        }
        rooms.add(room);
        notifyItemInserted(rooms.size() - 1);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_discovered_room, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        DiscoveredRoom r = rooms.get(position);
        h.tvName.setText((r.passwordProtected ? "🔒 " : "") + r.roomName);
        h.tvMeta.setText(r.hostIp + ":" + r.port + " · CODE " + r.roomCode);
        h.btnJoin.setOnClickListener(v -> listener.onJoin(r));
    }

    @Override
    public int getItemCount() {
        return rooms.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName, tvMeta;
        Button btnJoin;

        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvDiscoveredName);
            tvMeta = v.findViewById(R.id.tvDiscoveredMeta);
            btnJoin = v.findViewById(R.id.btnTapJoinRoom);
        }
    }
}
