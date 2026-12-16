package com.dealabs.landchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.models.UserProfile;

import java.util.ArrayList;
import java.util.List;

public class ConnectedPeerAdapter extends RecyclerView.Adapter<ConnectedPeerAdapter.VH> {
    public interface PeerHostAction {
        void onMute(UserProfile peer);
        void onKick(UserProfile peer);
    }

    private final List<UserProfile> peers = new ArrayList<>();
    private final PeerHostAction action;

    public ConnectedPeerAdapter(PeerHostAction action) {
        this.action = action;
    }

    public void setPeers(List<UserProfile> list) {
        peers.clear();
        peers.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_connected_peer, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        UserProfile p = peers.get(position);
        h.tvAvatar.setText(p.avatarEmoji != null ? p.avatarEmoji : "🐼");
        h.tvName.setText(p.displayName);
        h.tvStatus.setText(p.muted ? "Muted by Host" : "Online via LAN");
        h.btnMute.setText(p.muted ? "Unmute" : "Mute");
        h.btnMute.setOnClickListener(v -> action.onMute(p));
        h.btnKick.setOnClickListener(v -> action.onKick(p));
    }

    @Override
    public int getItemCount() {
        return peers.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvName, tvStatus;
        Button btnMute, btnKick;

        VH(View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvPeerAvatar);
            tvName = v.findViewById(R.id.tvPeerName);
            tvStatus = v.findViewById(R.id.tvPeerStatus);
            btnMute = v.findViewById(R.id.btnMutePeer);
            btnKick = v.findViewById(R.id.btnKickPeer);
        }
    }
}
