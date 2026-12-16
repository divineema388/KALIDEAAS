package com.dealabs.landchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.database.ChatRoomEntity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecentChatAdapter extends RecyclerView.Adapter<RecentChatAdapter.VH> {
    public interface OnRoomClick {
        void onClick(ChatRoomEntity room);
        void onDeleteHostedRoom(ChatRoomEntity room);
    }

    private final List<ChatRoomEntity> rooms = new ArrayList<>();
    private final OnRoomClick listener;
    private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

    public RecentChatAdapter(OnRoomClick listener) {
        this.listener = listener;
    }

    public void setRooms(List<ChatRoomEntity> list) {
        rooms.clear();
        rooms.addAll(list);
        notifyDataSetChanged();
    }

    public ChatRoomEntity getRoomAt(int pos) {
        return rooms.get(pos);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_chat, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ChatRoomEntity r = rooms.get(position);
        h.tvAvatar.setText(r.isPrivateChat ? "👤" : "🔥");
        h.tvName.setText((r.isPinned ? "📌 " : "") + r.roomName);
        h.tvLastMsg.setText(r.lastMessage != null ? r.lastMessage : "Tap to open LAN chat");
        h.tvTime.setText(fmt.format(new Date(r.lastMessageTime)));

        h.tvHostedBadge.setVisibility(r.isHostedByMe ? View.VISIBLE : View.GONE);
        h.btnDeleteHosted.setVisibility(r.isHostedByMe ? View.VISIBLE : View.GONE);
        h.btnDeleteHosted.setOnClickListener(v -> listener.onDeleteHostedRoom(r));

        if (r.unreadCount > 0) {
            h.tvUnread.setVisibility(View.VISIBLE);
            h.tvUnread.setText(String.valueOf(r.unreadCount));
        } else {
            h.tvUnread.setVisibility(View.GONE);
        }
        h.itemView.setOnClickListener(v -> listener.onClick(r));
    }

    @Override
    public int getItemCount() {
        return rooms.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvName, tvHostedBadge, tvLastMsg, tvTime, tvUnread;
        ImageButton btnDeleteHosted;

        VH(View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvRecentAvatar);
            tvName = v.findViewById(R.id.tvRecentName);
            tvHostedBadge = v.findViewById(R.id.tvHostedBadge);
            tvLastMsg = v.findViewById(R.id.tvRecentLastMsg);
            tvTime = v.findViewById(R.id.tvRecentTime);
            tvUnread = v.findViewById(R.id.tvRecentUnread);
            btnDeleteHosted = v.findViewById(R.id.btnDeleteHostedRoom);
        }
    }
}
