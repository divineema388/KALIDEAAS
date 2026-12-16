package com.dealabs.landchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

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
            vh.tvText.setText(msg.isDeleted ? "Message deleted" : msg.content);
            vh.tvTime.setText(timeFormat.format(new Date(msg.timestamp)));
            vh.tvEdited.setVisibility(msg.isEdited ? View.VISIBLE : View.GONE);

            if (msg.replyToPreview != null && !msg.replyToPreview.isEmpty()) {
                vh.tvReply.setVisibility(View.VISIBLE);
                vh.tvReply.setText(msg.replyToPreview);
            } else {
                vh.tvReply.setVisibility(View.GONE);
            }

            if (msg.status == 3) {
                vh.ivTick.setImageResource(R.drawable.ic_ticks_double);
                vh.ivTick.setColorFilter(holder.itemView.getContext().getColor(R.color.tick_read_crimson));
            } else if (msg.status == 2) {
                vh.ivTick.setImageResource(R.drawable.ic_ticks_double);
                vh.ivTick.clearColorFilter();
            } else {
                vh.ivTick.setImageResource(R.drawable.ic_ticks_single);
            }

            bindReactions(vh.tvReactions, msg);
            vh.container.setOnLongClickListener(v -> {
                listener.onLongPressMessage(msg, v);
                return true;
            });
            vh.tvReactions.setOnClickListener(v -> listener.onClickReactionChip(msg));
        } else if (holder instanceof ReceivedVH) {
            ReceivedVH vh = (ReceivedVH) holder;
            vh.tvSender.setText(msg.senderName);
            vh.tvText.setText(msg.isDeleted ? "Message deleted" : msg.content);
            vh.tvTime.setText(timeFormat.format(new Date(msg.timestamp)));

            if (msg.replyToPreview != null && !msg.replyToPreview.isEmpty()) {
                vh.tvReply.setVisibility(View.VISIBLE);
                vh.tvReply.setText(msg.replyToPreview);
            } else {
                vh.tvReply.setVisibility(View.GONE);
            }

            bindReactions(vh.tvReactions, msg);
            vh.container.setOnLongClickListener(v -> {
                listener.onLongPressMessage(msg, v);
                return true;
            });
            vh.tvReactions.setOnClickListener(v -> listener.onClickReactionChip(msg));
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
        View container;
        TextView tvText, tvTime, tvEdited, tvReply, tvReactions;
        ImageView ivTick;

        SentVH(View v) {
            super(v);
            container = v.findViewById(R.id.bubbleSentContainer);
            tvText = v.findViewById(R.id.tvSentText);
            tvTime = v.findViewById(R.id.tvSentTime);
            tvEdited = v.findViewById(R.id.tvSentEdited);
            tvReply = v.findViewById(R.id.tvSentReplyQuote);
            tvReactions = v.findViewById(R.id.tvSentReactions);
            ivTick = v.findViewById(R.id.ivSentTick);
        }
    }

    static class ReceivedVH extends RecyclerView.ViewHolder {
        View container;
        TextView tvSender, tvText, tvTime, tvReply, tvReactions;

        ReceivedVH(View v) {
            super(v);
            container = v.findViewById(R.id.bubbleReceivedContainer);
            tvSender = v.findViewById(R.id.tvReceivedSender);
            tvText = v.findViewById(R.id.tvReceivedText);
            tvTime = v.findViewById(R.id.tvReceivedTime);
            tvReply = v.findViewById(R.id.tvReceivedReplyQuote);
            tvReactions = v.findViewById(R.id.tvReceivedReactions);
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
