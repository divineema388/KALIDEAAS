package com.dealabs.landchat.adapters;

import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.dealabs.landchat.R;
import com.dealabs.landchat.database.MessageEntity;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;
    private static final int TYPE_SYSTEM = 3;

    public interface OnMessageActionListener {
        void onLongPressMessage(MessageEntity message, View anchor);
        void onClickReactionChip(MessageEntity message);
        void onClickImage(MessageEntity message);
    }

    private final List<MessageEntity> items = new ArrayList<>();
    private final OnMessageActionListener listener;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final Gson gson = new Gson();
    private String searchHighlight = "";

    private MediaPlayer activePlayer;
    private String playingMessageId = null;
    private float playbackSpeed = 1.0f;

    public MessageAdapter(OnMessageActionListener listener) {
        this.listener = listener;
    }

    public void setMessages(List<MessageEntity> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    public void addMessage(MessageEntity msg) {
        items.add(msg);
        notifyItemInserted(items.size() - 1);
    }

    public MessageEntity getItem(int pos) {
        return items.get(pos);
    }

    public void setSearchHighlight(String q) {
        this.searchHighlight = q == null ? "" : q.toLowerCase();
        notifyDataSetChanged();
    }

    public void releasePlayer() {
        if (activePlayer != null) {
            try {
                activePlayer.stop();
                activePlayer.release();
            } catch (Exception ignored) {
            }
            activePlayer = null;
            playingMessageId = null;
        }
    }

    @Override
    public int getItemViewType(int position) {
        MessageEntity m = items.get(position);
        if ("system".equals(m.type)) return TYPE_SYSTEM;
        return m.isMine ? TYPE_SENT : TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_SYSTEM) {
            return new SystemVH(inf.inflate(R.layout.item_message_system, parent, false));
        } else if (viewType == TYPE_SENT) {
            return new SentVH(inf.inflate(R.layout.item_message_sent, parent, false));
        } else {
            return new ReceivedVH(inf.inflate(R.layout.item_message_received, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        MessageEntity msg = items.get(position);
        holder.itemView.startAnimation(AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.bubble_enter_spring));

        if (holder instanceof SystemVH) {
            ((SystemVH) holder).tvPill.setText(msg.content);
        } else if (holder instanceof SentVH) {
            SentVH vh = (SentVH) holder;
            bindBubbleContent(
                    msg,
                    vh.tvText,
                    vh.ivPhoto,
                    vh.voiceContainer,
                    vh.btnVoicePlay,
                    vh.tvVoiceDur,
                    vh.btnVoiceSpeed,
                    vh.fileContainer,
                    vh.tvFileName,
                    vh.tvReply,
                    vh.tvReactions
            );
            vh.tvTime.setText(timeFormat.format(new Date(msg.timestamp)));
            vh.tvEdited.setVisibility(msg.isEdited ? View.VISIBLE : View.GONE);

            if (msg.status == 3) {
                vh.ivTick.setImageResource(R.drawable.ic_ticks_double);
                vh.ivTick.setColorFilter(holder.itemView.getContext().getColor(R.color.tick_read_crimson));
            } else if (msg.status == 2) {
                vh.ivTick.setImageResource(R.drawable.ic_ticks_double);
                vh.ivTick.clearColorFilter();
            } else {
                vh.ivTick.setImageResource(R.drawable.ic_ticks_single);
            }

            vh.container.setOnLongClickListener(v -> {
                listener.onLongPressMessage(msg, v);
                return true;
            });
        } else if (holder instanceof ReceivedVH) {
            ReceivedVH vh = (ReceivedVH) holder;
            vh.tvSender.setText(msg.senderName);
            bindBubbleContent(
                    msg,
                    vh.tvText,
                    vh.ivPhoto,
                    vh.voiceContainer,
                    vh.btnVoicePlay,
                    vh.tvVoiceDur,
                    vh.btnVoiceSpeed,
                    vh.fileContainer,
                    vh.tvFileName,
                    vh.tvReply,
                    vh.tvReactions
            );
            vh.tvTime.setText(timeFormat.format(new Date(msg.timestamp)));
            vh.container.setOnLongClickListener(v -> {
                listener.onLongPressMessage(msg, v);
                return true;
            });
        }
    }

    private void bindBubbleContent(
            MessageEntity msg,
            TextView tvText,
            ImageView ivPhoto,
            View voiceContainer,
            ImageButton btnVoicePlay,
            TextView tvVoiceDur,
            TextView btnVoiceSpeed,
            View fileContainer,
            TextView tvFileName,
            TextView tvReply,
            TextView tvReactions
    ) {
        if (msg.replyToPreview != null && !msg.replyToPreview.isEmpty()) {
            tvReply.setVisibility(View.VISIBLE);
            tvReply.setText(msg.replyToPreview);
        } else {
            tvReply.setVisibility(View.GONE);
        }

        // Reset visibility
        ivPhoto.setVisibility(View.GONE);
        voiceContainer.setVisibility(View.GONE);
        fileContainer.setVisibility(View.GONE);
        tvText.setVisibility(View.VISIBLE);
        tvText.setTextSize(15f);

        if (msg.isDeleted) {
            tvText.setText("Message deleted");
        } else if ("voice".equals(msg.type)) {
            voiceContainer.setVisibility(View.VISIBLE);
            tvText.setVisibility(View.GONE);
            long secs = Math.max(1, msg.voiceDurationMs / 1000);
            tvVoiceDur.setText(String.format(Locale.getDefault(), "0:%02d", secs));
            boolean isPlaying = msg.messageId.equals(playingMessageId);
            btnVoicePlay.setImageResource(isPlaying ? R.drawable.ic_pause_crimson : R.drawable.ic_play_crimson);
            btnVoiceSpeed.setText(playbackSpeed == 1.0f ? "1x" : (playbackSpeed == 1.5f ? "1.5x" : "2x"));

            btnVoicePlay.setOnClickListener(v -> toggleVoicePlayback(msg, v));
            btnVoiceSpeed.setOnClickListener(v -> {
                playbackSpeed = playbackSpeed == 1.0f ? 1.5f : (playbackSpeed == 1.5f ? 2.0f : 1.0f);
                if (activePlayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        PlaybackParams params = activePlayer.getPlaybackParams();
                        params.setSpeed(playbackSpeed);
                        activePlayer.setPlaybackParams(params);
                    } catch (Exception ignored) {
                    }
                }
                notifyDataSetChanged();
            });
        } else if ("image".equals(msg.type)) {
            ivPhoto.setVisibility(View.VISIBLE);
            if (msg.mediaPath != null && !msg.mediaPath.isEmpty()) {
                Glide.with(ivPhoto.getContext()).load(msg.mediaPath).into(ivPhoto);
            }
            ivPhoto.setOnClickListener(v -> listener.onClickImage(msg));
            if (msg.content != null && !msg.content.isEmpty()) {
                tvText.setText(msg.content);
            } else {
                tvText.setVisibility(View.GONE);
            }
        } else if ("file".equals(msg.type)) {
            fileContainer.setVisibility(View.VISIBLE);
            tvFileName.setText(msg.fileName != null ? msg.fileName : msg.content);
            tvText.setVisibility(View.GONE);
            fileContainer.setOnClickListener(v -> Toast.makeText(v.getContext(), "Saved: " + (msg.mediaPath != null ? msg.mediaPath : msg.fileName), Toast.LENGTH_SHORT).show());
        } else if ("sticker".equals(msg.type) || "gif".equals(msg.type)) {
            tvText.setTextSize(34f);
            tvText.setText(msg.content);
        } else {
            tvText.setText(msg.content);
        }

        bindReactions(tvReactions, msg);
        tvReactions.setOnClickListener(v -> listener.onClickReactionChip(msg));
    }

    private void toggleVoicePlayback(MessageEntity msg, View v) {
        if (msg.messageId.equals(playingMessageId)) {
            releasePlayer();
            notifyDataSetChanged();
            return;
        }
        releasePlayer();
        if (msg.mediaPath == null || msg.mediaPath.isEmpty()) {
            Toast.makeText(v.getContext(), "Audio file unavailable", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            activePlayer = new MediaPlayer();
            activePlayer.setDataSource(msg.mediaPath);
            activePlayer.prepare();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && playbackSpeed != 1.0f) {
                PlaybackParams params = activePlayer.getPlaybackParams();
                params.setSpeed(playbackSpeed);
                activePlayer.setPlaybackParams(params);
            }
            playingMessageId = msg.messageId;
            activePlayer.setOnCompletionListener(mp -> {
                releasePlayer();
                notifyDataSetChanged();
            });
            activePlayer.start();
            notifyDataSetChanged();
        } catch (Exception e) {
            Toast.makeText(v.getContext(), "Unable to play voice note", Toast.LENGTH_SHORT).show();
            releasePlayer();
        }
    }

    private void bindReactions(TextView tv, MessageEntity msg) {
        if (msg.reactionsJson == null || msg.reactionsJson.equals("{}")) {
            tv.setVisibility(View.GONE);
            return;
        }
        try {
            Map<String, List<String>> map = gson.fromJson(msg.reactionsJson, new TypeToken<Map<String, List<String>>>() {}.getType());
            if (map == null || map.isEmpty()) {
                tv.setVisibility(View.GONE);
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, List<String>> e : map.entrySet()) {
                if (e.getValue() != null && !e.getValue().isEmpty()) {
                    if (sb.length() > 0) sb.append("  ");
                    sb.append(e.getKey()).append(" ").append(e.getValue().size());
                }
            }
            if (sb.length() == 0) {
                tv.setVisibility(View.GONE);
            } else {
                tv.setVisibility(View.VISIBLE);
                tv.setText(sb.toString());
            }
        } catch (Exception e) {
            tv.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class SentVH extends RecyclerView.ViewHolder {
        View container, voiceContainer, fileContainer;
        TextView tvText, tvTime, tvEdited, tvReply, tvReactions, tvVoiceDur, btnVoiceSpeed, tvFileName;
        ImageView ivTick, ivPhoto;
        ImageButton btnVoicePlay;

        SentVH(View v) {
            super(v);
            container = v.findViewById(R.id.bubbleSentContainer);
            tvText = v.findViewById(R.id.tvSentText);
            tvTime = v.findViewById(R.id.tvSentTime);
            tvEdited = v.findViewById(R.id.tvSentEdited);
            tvReply = v.findViewById(R.id.tvSentReplyQuote);
            tvReactions = v.findViewById(R.id.tvSentReactions);
            ivTick = v.findViewById(R.id.ivSentTick);
            ivPhoto = v.findViewById(R.id.ivSentPhoto);
            voiceContainer = v.findViewById(R.id.sentVoicePlayer);
            btnVoicePlay = v.findViewById(R.id.btnSentVoicePlay);
            tvVoiceDur = v.findViewById(R.id.tvSentVoiceDur);
            btnVoiceSpeed = v.findViewById(R.id.btnSentVoiceSpeed);
            fileContainer = v.findViewById(R.id.sentFileContainer);
            tvFileName = v.findViewById(R.id.tvSentFileName);
        }
    }

    static class ReceivedVH extends RecyclerView.ViewHolder {
        View container, voiceContainer, fileContainer;
        TextView tvSender, tvText, tvTime, tvReply, tvReactions, tvVoiceDur, btnVoiceSpeed, tvFileName;
        ImageView ivPhoto;
        ImageButton btnVoicePlay;

        ReceivedVH(View v) {
            super(v);
            container = v.findViewById(R.id.bubbleReceivedContainer);
            tvSender = v.findViewById(R.id.tvReceivedSender);
            tvText = v.findViewById(R.id.tvReceivedText);
            tvTime = v.findViewById(R.id.tvReceivedTime);
            tvReply = v.findViewById(R.id.tvReceivedReplyQuote);
            tvReactions = v.findViewById(R.id.tvReceivedReactions);
            ivPhoto = v.findViewById(R.id.ivReceivedPhoto);
            voiceContainer = v.findViewById(R.id.receivedVoicePlayer);
            btnVoicePlay = v.findViewById(R.id.btnReceivedVoicePlay);
            tvVoiceDur = v.findViewById(R.id.tvReceivedVoiceDur);
            btnVoiceSpeed = v.findViewById(R.id.btnReceivedVoiceSpeed);
            fileContainer = v.findViewById(R.id.receivedFileContainer);
            tvFileName = v.findViewById(R.id.tvReceivedFileName);
        }
    }

    static class SystemVH extends RecyclerView.ViewHolder {
        TextView tvPill;

        SystemVH(View v) {
            super(v);
            tvPill = v.findViewById(R.id.tvSystemPill);
        }
    }
}
