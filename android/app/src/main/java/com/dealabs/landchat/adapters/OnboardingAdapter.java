package com.dealabs.landchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.VH> {
    private final String[][] pages = new String[][]{
            {"📡", "Offline LAN Chat", "No internet, no SIM, no cloud servers. Chat directly with phones on the same Wi-Fi or hotspot."},
            {"⚡", "Host or Join in Seconds", "One phone hosts on Port 5000 with a 6-digit code & QR. Friends auto-discover on radar."},
            {"🛡️", "Private, Fast & Encrypted", "Room passwords derive AES-256-GCM keys locally. All chats stay in Room on your device."}
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_onboarding_page, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        h.tvEmoji.setText(pages[position][0]);
        h.tvTitle.setText(pages[position][1]);
        h.tvBody.setText(pages[position][2]);
    }

    @Override
    public int getItemCount() {
        return pages.length;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvEmoji, tvTitle, tvBody;

        VH(View v) {
            super(v);
            tvEmoji = v.findViewById(R.id.tvOnboardEmoji);
            tvTitle = v.findViewById(R.id.tvOnboardTitle);
            tvBody = v.findViewById(R.id.tvOnboardBody);
        }
    }
}
