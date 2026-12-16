package com.dealabs.landchat.activities;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dealabs.landchat.R;
import com.dealabs.landchat.adapters.MessageAdapter;
import com.dealabs.landchat.database.AppDatabase;
import com.dealabs.landchat.database.ChatRoomEntity;
import com.dealabs.landchat.database.MessageEntity;
import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.network.LanClientSocket;
import com.dealabs.landchat.network.LanForegroundService;
import com.dealabs.landchat.utils.NetworkUtils;
import com.dealabs.landchat.utils.NotificationUtils;
import com.dealabs.landchat.utils.PrefsManager;
import com.dealabs.landchat.utils.SoundManager;
import com.dealabs.landchat.utils.ThemeUtils;

import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;

public class ChatActivity extends AppCompatActivity {
    private String roomId;
    private String roomName;
    private String hostIp;
    private int port;
    private boolean isHost;
    private String password;

    private PrefsManager prefs;
    private MessageAdapter adapter;
    private LanClientSocket clientSocket;
    private MessageEntity replyingTo;
    private long disappearingMs = 0L;
    private boolean recordingVoice = false;
    private MediaRecorder recorder;

    private TextView tvSubtitle;
    private LinearLayout replyBanner;
    private TextView tvReplyPreview;
    private LinearLayout bannerPinned;
    private TextView tvPinnedPreview;
    private EditText etInput;
    private ImageButton btnSendOrMic;
    private RecyclerView rvMessages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtils.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        prefs = new PrefsManager(this);
        roomId = getIntent().getStringExtra("room_id");
        if (roomId == null) roomId = "room-default";
        roomName = getIntent().getStringExtra("room_name");
        if (roomName == null) roomName = "Crimson War Room";
        hostIp = getIntent().getStringExtra("host_ip");
        if (hostIp == null) hostIp = "192.168.43.1";
        port = getIntent().getIntExtra("port", NetworkUtils.DEFAULT_PORT);
        isHost = getIntent().getBooleanExtra("is_host", false);
        password = getIntent().getStringExtra("password");

        ((TextView) findViewById(R.id.tvChatRoomName)).setText(roomName);
        tvSubtitle = findViewById(R.id.tvChatSubtitle);
        replyBanner = findViewById(R.id.replyBanner);
        tvReplyPreview = findViewById(R.id.tvReplyPreviewText);
        bannerPinned = findViewById(R.id.bannerPinned);
        tvPinnedPreview = findViewById(R.id.tvPinnedPreview);
        etInput = findViewById(R.id.etMessageInput);
        btnSendOrMic = findViewById(R.id.btnSendOrMic);
        rvMessages = findViewById(R.id.rvMessages);

        findViewById(R.id.btnBackChat).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancelReply).setOnClickListener(v -> clearReply());

        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(new MessageAdapter.OnMessageActionListener() {
            @Override
            public void onLongPressMessage(MessageEntity message, View anchor) {
                SoundManager.getInstance(ChatActivity.this).performHaptic(anchor, 24);
                showMessageActionsDialog(message);
            }

            @Override
            public void onClickReactionChip(MessageEntity message) {
                Toast.makeText(ChatActivity.this, "Reactions: " + message.reactionsJson, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onClickImage(MessageEntity message) {
                Intent img = new Intent(ChatActivity.this, ImageViewerActivity.class);
                img.putExtra("media_path", message.mediaPath);
                startActivity(img);
            }
        });
        rvMessages.setAdapter(adapter);

        // Swipe right to reply with haptic feedback
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                adapter.notifyItemChanged(pos);
                MessageEntity target = adapter.getItem(pos);
                replyingTo = target;
                replyBanner.setVisibility(View.VISIBLE);
                tvReplyPreview.setText(target.senderName + ": " + target.content);
                SoundManager.getInstance(ChatActivity.this).performHaptic(rvMessages, 20);
            }
        }).attachToRecyclerView(rvMessages);

        // Morph Send <-> Mic icon dynamically
        etInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s != null && s.toString().trim().length() > 0;
                btnSendOrMic.setImageResource(hasText ? R.drawable.ic_send_crimson : R.drawable.ic_mic_crimson);
                sendTypingSignal(hasText);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnSendOrMic.setOnClickListener(v -> {
            String text = etInput.getText().toString().trim();
            if (!text.isEmpty()) {
                sendTextMessage(text);
                etInput.setText("");
            } else {
                toggleVoiceRecording();
            }
        });

        findViewById(R.id.btnSearchChat).setOnClickListener(v -> showSearchDialog());
        findViewById(R.id.btnMenuChat).setOnClickListener(v -> showChatMenuDialog());

        loadHistory();
        connectNetworking();
    }

    private void loadHistory() {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            db.messageDao().purgeExpired(System.currentTimeMillis());
            db.roomDao().clearUnread(roomId);
            List<MessageEntity> list = db.messageDao().getMessagesForRoom(roomId, System.currentTimeMillis());
            MessageEntity pinned = db.messageDao().getPinnedMessage(roomId);
            runOnUiThread(() -> {
                adapter.setMessages(list);
                if (!list.isEmpty()) rvMessages.scrollToPosition(list.size() - 1);
                if (pinned != null) {
                    bannerPinned.setVisibility(View.VISIBLE);
                    tvPinnedPreview.setText("Pinned: " + pinned.content);
                }
            });
        });
    }

    private void connectNetworking() {
        if (isHost) {
            tvSubtitle.setText("● Hosting · Port " + port);
            return;
        }
        try {
            clientSocket = new LanClientSocket(hostIp, port, prefs.getUserId(), prefs.getDisplayName(), prefs.getAvatarEmoji(), password,
                    new LanClientSocket.ClientListener() {
                        @Override
                        public void onStateChanged(LanClientSocket.ConnectionState state, int latencyMs) {
                            runOnUiThread(() -> {
                                if (state == LanClientSocket.ConnectionState.CONNECTED) {
                                    tvSubtitle.setText("● Connected · " + latencyMs + "ms LAN");
                                } else if (state == LanClientSocket.ConnectionState.RECONNECTING) {
                                    tvSubtitle.setText(getString(R.string.reconnecting_status));
                                } else {
                                    tvSubtitle.setText(getString(R.string.waiting_connection));
                                }
                            });
                        }

                        @Override
                        public void onPacketReceived(LanPacket packet) {
                            handleIncomingPacket(packet);
                        }
                    });
            clientSocket.connect();
            LanForegroundService.setActiveClient(clientSocket);

            Intent svc = new Intent(this, LanForegroundService.class);
            svc.putExtra("mode", "Connected to LAN");
            svc.putExtra("room_name", roomName);
            ContextCompat.startForegroundService(this, svc);
        } catch (Exception e) {
            SoundManager.getInstance(this).play(SoundManager.SoundType.ERROR);
        }
    }

    private void sendTextMessage(String text) {
        String id = UUID.randomUUID().toString();
        MessageEntity entity = new MessageEntity(id, roomId, prefs.getUserId(), prefs.getDisplayName(), "message", text, System.currentTimeMillis(), true);
        if (replyingTo != null) {
            entity.replyToMessageId = replyingTo.messageId;
            entity.replyToPreview = replyingTo.senderName + ": " + replyingTo.content;
        }
        if (disappearingMs > 0) {
            entity.expiresAt = System.currentTimeMillis() + disappearingMs;
        }
        entity.status = 2;

        LanPacket packet = new LanPacket(LanPacket.TYPE_MESSAGE, prefs.getDisplayName(), prefs.getUserId(), text, id);
        if (replyingTo != null) packet.replyTo = replyingTo.messageId;

        dispatchPacket(packet);
        clearReply();

        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            db.messageDao().insert(entity);
            ChatRoomEntity room = new ChatRoomEntity(roomId, roomName, hostIp, port, false);
            room.lastMessage = text;
            room.lastMessageTime = entity.timestamp;
            db.roomDao().upsert(room);
        });

        runOnUiThread(() -> {
            adapter.addMessage(entity);
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
            SoundManager.getInstance(this).play(SoundManager.SoundType.SENT);
            SoundManager.getInstance(this).performHaptic(btnSendOrMic, 14);
        });
    }

    private void handleIncomingPacket(LanPacket packet) {
        if (LanPacket.TYPE_TYPING.equals(packet.type)) {
            runOnUiThread(() -> tvSubtitle.setText(packet.sender + " is typing…"));
            return;
        }
        if (LanPacket.TYPE_MESSAGE.equals(packet.type) || LanPacket.TYPE_JOIN.equals(packet.type) || LanPacket.TYPE_LEAVE.equals(packet.type)) {
            String msgType = LanPacket.TYPE_MESSAGE.equals(packet.type) ? "message" : "system";
            MessageEntity entity = new MessageEntity(
                    packet.messageId != null ? packet.messageId : UUID.randomUUID().toString(),
                    roomId,
                    packet.senderId,
                    packet.sender,
                    msgType,
                    packet.content,
                    packet.time,
                    false
            );
            Executors.newSingleThreadExecutor().execute(() -> AppDatabase.getInstance(this).messageDao().insert(entity));
            runOnUiThread(() -> {
                adapter.addMessage(entity);
                rvMessages.scrollToPosition(adapter.getItemCount() - 1);
                if (LanPacket.TYPE_JOIN.equals(packet.type)) {
                    SoundManager.getInstance(this).play(SoundManager.SoundType.USER_JOINED);
                } else if (LanPacket.TYPE_LEAVE.equals(packet.type)) {
                    SoundManager.getInstance(this).play(SoundManager.SoundType.USER_LEFT);
                } else {
                    SoundManager.getInstance(this).play(SoundManager.SoundType.RECEIVED_CHAT);
                    if (hasWindowFocus()) {
                        sendReadReceipt(entity.messageId);
                    } else {
                        NotificationUtils.showMessageNotification(this, roomId, roomName, packet.sender, packet.content, 1);
                    }
                }
            });
        }
    }

    private void sendTypingSignal(boolean typing) {
        LanPacket p = new LanPacket(LanPacket.TYPE_TYPING, prefs.getDisplayName(), prefs.getUserId(), typing ? "1" : "0", UUID.randomUUID().toString());
        dispatchPacket(p);
    }

    private void sendReadReceipt(String messageId) {
        if (!prefs.isReadReceiptsEnabled()) return;
        LanPacket p = new LanPacket(LanPacket.TYPE_RECEIPT, prefs.getDisplayName(), prefs.getUserId(), "seen", messageId);
        dispatchPacket(p);
    }

    private void dispatchPacket(LanPacket packet) {
        if (isHost && LanForegroundService.getActiveHost() != null) {
            LanForegroundService.getActiveHost().broadcastPacket(packet);
        } else if (clientSocket != null) {
            clientSocket.sendPacket(packet);
        }
    }

    private void toggleVoiceRecording() {
        SoundManager sm = SoundManager.getInstance(this);
        if (!recordingVoice) {
            try {
                File dir = new File(getFilesDir(), "voice");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, "voice_" + System.currentTimeMillis() + ".m4a");
                recorder = new MediaRecorder();
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                recorder.setOutputFile(out.getAbsolutePath());
                recorder.prepare();
                recorder.start();
                recordingVoice = true;
                sm.play(SoundManager.SoundType.RECORD_START);
                Toast.makeText(this, "Recording voice note… Tap mic again to send", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                sm.play(SoundManager.SoundType.ERROR);
            }
        } else {
            try {
                recorder.stop();
                recorder.release();
                recorder = null;
                recordingVoice = false;
                sm.play(SoundManager.SoundType.RECORD_STOP);
                sendTextMessage("🎙️ Voice Note (0:04)");
            } catch (Exception ignored) {
                recordingVoice = false;
            }
        }
    }

    private void showMessageActionsDialog(MessageEntity msg) {
        String[] actions = {"React ❤️", "React 🔥", "Reply", "Copy", "Pin Message", "Star Message", "Delete for me"};
        new AlertDialog.Builder(this)
                .setTitle("Message Actions")
                .setItems(actions, (d, which) -> {
                    if (which == 0 || which == 1) {
                        SoundManager.getInstance(this).play(SoundManager.SoundType.REACTION);
                        dispatchPacket(new LanPacket(LanPacket.TYPE_REACTION, prefs.getDisplayName(), prefs.getUserId(), which == 0 ? "❤️" : "🔥", msg.messageId));
                    } else if (which == 2) {
                        replyingTo = msg;
                        replyBanner.setVisibility(View.VISIBLE);
                        tvReplyPreview.setText(msg.senderName + ": " + msg.content);
                    } else if (which == 3) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("LandChat", msg.content));
                    } else if (which == 4) {
                        bannerPinned.setVisibility(View.VISIBLE);
                        tvPinnedPreview.setText("Pinned: " + msg.content);
                        dispatchPacket(new LanPacket(LanPacket.TYPE_PIN, prefs.getDisplayName(), prefs.getUserId(), msg.content, msg.messageId));
                    } else if (which == 5) {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            msg.isStarred = !msg.isStarred;
                            AppDatabase.getInstance(this).messageDao().update(msg);
                        });
                    } else if (which == 6) {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            AppDatabase.getInstance(this).messageDao().deleteForMe(msg.messageId);
                            loadHistory();
                        });
                    }
                }).show();
    }

    private void showSearchDialog() {
        EditText input = new EditText(this);
        input.setHint("Search messages…");
        new AlertDialog.Builder(this)
                .setTitle("Search Chat")
                .setView(input)
                .setPositiveButton("Search", (d, w) -> adapter.setSearchHighlight(input.getText().toString()))
                .setNegativeButton("Clear", (d, w) -> adapter.setSearchHighlight(""))
                .show();
    }

    private void showChatMenuDialog() {
        String[] opts = {"Disappearing Messages: Off", "Disappearing Messages: 1 Hour", "Disappearing Messages: 24 Hours"};
        new AlertDialog.Builder(this)
                .setTitle("Room Controls")
                .setItems(opts, (d, w) -> {
                    disappearingMs = w == 1 ? 3600_000L : (w == 2 ? 86400_000L : 0L);
                    Toast.makeText(this, "Disappearing timer updated", Toast.LENGTH_SHORT).show();
                }).show();
    }

    private void clearReply() {
        replyingTo = null;
        replyBanner.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (clientSocket != null) clientSocket.disconnect();
    }
}
