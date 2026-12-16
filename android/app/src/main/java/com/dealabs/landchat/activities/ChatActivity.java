package com.dealabs.landchat.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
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

    // WhatsApp-style Voice Recording State
    private boolean recordingVoice = false;
    private boolean recordingLocked = false;
    private boolean recordingCancelled = false;
    private float touchStartX = 0f;
    private float touchStartY = 0f;
    private long recordStartMs = 0L;
    private File currentVoiceFile;
    private MediaRecorder recorder;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (!recordingVoice) return;
            long secs = (System.currentTimeMillis() - recordStartMs) / 1000L;
            tvRecTimer.setText(String.format(Locale.getDefault(), "%d:%02d", secs / 60, secs % 60));
            timerHandler.postDelayed(this, 500);
        }
    };

    // Pending Photo Preview State
    private File pendingPhotoFile;
    private byte[] pendingPhotoBytes;
    private Uri pendingCameraUri;

    private TextView tvSubtitle;
    private LinearLayout replyBanner;
    private TextView tvReplyPreview;
    private LinearLayout bannerPinned;
    private TextView tvPinnedPreview;
    private EditText etInput;
    private ImageButton btnSendOrMic;
    private RecyclerView rvMessages;

    // Recording & Tray & Preview Views
    private View inputPillBar;
    private View recordingBar;
    private View vRecPulseDot;
    private TextView tvRecTimer;
    private TextView tvRecSlideHint;
    private ImageButton btnRecCancel;
    private ImageButton btnRecSend;

    private LinearLayout emojiStickerTray;
    private GridLayout gridEmojiPicker;
    private TextView tabPickerEmoji, tabPickerGifs, tabPickerStickers;
    private int activePickerTab = 0;

    private LinearLayout imagePreviewOverlay;
    private ImageView ivImagePreview;
    private TextView tvImagePreviewMeta;
    private EditText etImageCaption;

    private final ActivityResultLauncher<String> audioPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, "Microphone permission required for voice notes", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> cameraPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) launchCameraCapture();
                else Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<String> galleryPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) prepareImagePreviewFromUri(uri);
            });

    private final ActivityResultLauncher<String> filePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) sendFileFromUri(uri);
            });

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingCameraUri != null) {
                    prepareImagePreviewFromUri(pendingCameraUri);
                }
            });

    @SuppressLint("ClickableViewAccessibility")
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

        inputPillBar = findViewById(R.id.inputPillBar);
        recordingBar = findViewById(R.id.recordingBar);
        vRecPulseDot = findViewById(R.id.vRecPulseDot);
        tvRecTimer = findViewById(R.id.tvRecTimer);
        tvRecSlideHint = findViewById(R.id.tvRecSlideHint);
        btnRecCancel = findViewById(R.id.btnRecCancel);
        btnRecSend = findViewById(R.id.btnRecSend);

        emojiStickerTray = findViewById(R.id.emojiStickerTray);
        gridEmojiPicker = findViewById(R.id.gridEmojiPicker);
        tabPickerEmoji = findViewById(R.id.tabPickerEmoji);
        tabPickerGifs = findViewById(R.id.tabPickerGifs);
        tabPickerStickers = findViewById(R.id.tabPickerStickers);

        imagePreviewOverlay = findViewById(R.id.imagePreviewOverlay);
        ivImagePreview = findViewById(R.id.ivImagePreview);
        tvImagePreviewMeta = findViewById(R.id.tvImagePreviewMeta);
        etImageCaption = findViewById(R.id.etImageCaption);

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

        // WhatsApp-style Hold-to-Record / Slide-to-Cancel / Slide-Up-to-Lock
        btnSendOrMic.setOnTouchListener((v, event) -> {
            String text = etInput.getText().toString().trim();
            if (!text.isEmpty()) {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    sendTextMessage(text);
                    etInput.setText("");
                }
                return true;
            }

            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    touchStartX = event.getRawX();
                    touchStartY = event.getRawY();
                    recordingCancelled = false;
                    recordingLocked = false;
                    startVoiceRecording();
                    return true;

                case MotionEvent.ACTION_MOVE:
                    if (!recordingVoice || recordingLocked) return true;
                    float dx = event.getRawX() - touchStartX;
                    float dy = event.getRawY() - touchStartY;
                    if (dx < -130f) {
                        recordingCancelled = true;
                        stopVoiceRecording(false);
                        Toast.makeText(this, "Recording cancelled", Toast.LENGTH_SHORT).show();
                    } else if (dy < -110f) {
                        recordingLocked = true;
                        tvRecSlideHint.setText("🔒 Locked · Tap Send");
                        btnRecCancel.setVisibility(View.VISIBLE);
                        SoundManager.getInstance(this).performHaptic(recordingBar, 25);
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (recordingVoice && !recordingLocked && !recordingCancelled) {
                        stopVoiceRecording(true);
                    }
                    return true;
            }
            return false;
        });

        btnRecCancel.setOnClickListener(v -> stopVoiceRecording(false));
        btnRecSend.setOnClickListener(v -> stopVoiceRecording(true));

        // File & Picture Pickers + Preview Before Send
        findViewById(R.id.btnAttachFile).setOnClickListener(v -> {
            String[] choices = {"Photo from Gallery", "Document / File"};
            new AlertDialog.Builder(this)
                    .setTitle("Attach & Send over LAN")
                    .setItems(choices, (d, which) -> {
                        if (which == 0) galleryPicker.launch("image/*");
                        else filePicker.launch("*/*");
                    })
                    .show();
        });

        findViewById(R.id.btnCameraPhoto).setOnClickListener(v -> {
            String[] choices = {"Take Camera Photo", "Choose from Gallery"};
            new AlertDialog.Builder(this)
                    .setTitle("Send Picture")
                    .setItems(choices, (d, which) -> {
                        if (which == 0) {
                            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                launchCameraCapture();
                            } else {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA);
                            }
                        } else {
                            galleryPicker.launch("image/*");
                        }
                    })
                    .show();
        });

        findViewById(R.id.btnCancelImagePreview).setOnClickListener(v -> {
            imagePreviewOverlay.setVisibility(View.GONE);
            pendingPhotoBytes = null;
            pendingPhotoFile = null;
            etImageCaption.setText("");
        });

        findViewById(R.id.btnSendImagePreview).setOnClickListener(v -> sendPendingPreviewImage());

        // Emoji / GIFs / Crimson Stickers Picker
        findViewById(R.id.btnEmojiSticker).setOnClickListener(v -> {
            if (emojiStickerTray.getVisibility() == View.VISIBLE) {
                emojiStickerTray.setVisibility(View.GONE);
            } else {
                emojiStickerTray.setVisibility(View.VISIBLE);
                renderEmojiStickerGrid(activePickerTab);
            }
        });
        tabPickerEmoji.setOnClickListener(v -> renderEmojiStickerGrid(0));
        tabPickerGifs.setOnClickListener(v -> renderEmojiStickerGrid(1));
        tabPickerStickers.setOnClickListener(v -> renderEmojiStickerGrid(2));

        findViewById(R.id.btnSearchChat).setOnClickListener(v -> showSearchDialog());
        findViewById(R.id.btnMenuChat).setOnClickListener(v -> showChatMenuDialog());

        loadHistory();
        connectNetworking();
    }

    private void renderEmojiStickerGrid(int tab) {
        activePickerTab = tab;
        tabPickerEmoji.setBackgroundResource(tab == 0 ? R.drawable.bg_nav_pill_indicator : 0);
        tabPickerGifs.setBackgroundResource(tab == 1 ? R.drawable.bg_nav_pill_indicator : 0);
        tabPickerStickers.setBackgroundResource(tab == 2 ? R.drawable.bg_nav_pill_indicator : 0);

        gridEmojiPicker.removeAllViews();
        if (tab == 0) {
            gridEmojiPicker.setColumnCount(6);
            String[] emojis = {"❤️", "🔥", "😂", "😮", "😢", "😡", "👍", "⚡", "🛡️", "🎉", "💯", "🙌"};
            for (String em : emojis) {
                TextView tv = makeGridTile(em, 24f);
                tv.setOnClickListener(v -> etInput.append(em));
                gridEmojiPicker.addView(tv);
            }
        } else if (tab == 1) {
            gridEmojiPicker.setColumnCount(3);
            String[] gifs = {"🔥 LIT GIF", "⚡ FAST GIF", "😂 LOL GIF", "❤️ LOVE GIF", "🛡️ SAFE GIF", "🎉 BOOM GIF"};
            for (String g : gifs) {
                TextView tv = makeGridTile(g, 13f);
                tv.setBackgroundResource(R.drawable.bg_nav_pill_indicator);
                tv.setOnClickListener(v -> {
                    sendTypedMessage("gif", g, null, null, 0L);
                    emojiStickerTray.setVisibility(View.GONE);
                });
                gridEmojiPicker.addView(tv);
            }
        } else {
            gridEmojiPicker.setColumnCount(6);
            String[] stickers = {"🦊", "🐺", "🔥", "⚡", "🛡️", "👑"};
            for (String st : stickers) {
                TextView tv = makeGridTile(st, 28f);
                tv.setOnClickListener(v -> {
                    sendTypedMessage("sticker", st, null, null, 0L);
                    emojiStickerTray.setVisibility(View.GONE);
                });
                gridEmojiPicker.addView(tv);
            }
        }
    }

    private TextView makeGridTile(String label, float textSizeSp) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(textSizeSp);
        tv.setTextColor(getColor(R.color.noir_text_white));
        tv.setPadding(18, 18, 18, 18);
        return tv;
    }

    private void launchCameraCapture() {
        try {
            File dir = new File(getCacheDir(), "images");
            if (!dir.exists()) dir.mkdirs();
            File photo = new File(dir, "cam_" + System.currentTimeMillis() + ".jpg");
            pendingCameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photo);
            cameraLauncher.launch(pendingCameraUri);
        } catch (Exception e) {
            Toast.makeText(this, "Camera unavailable: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void prepareImagePreviewFromUri(Uri uri) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp == null) return;
                int maxDim = 1280;
                float scale = Math.min(1f, (float) maxDim / Math.max(bmp.getWidth(), bmp.getHeight()));
                Bitmap scaled = scale < 1f
                        ? Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * scale), Math.round(bmp.getHeight() * scale), true)
                        : bmp;

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                scaled.compress(Bitmap.CompressFormat.JPEG, 76, baos);
                pendingPhotoBytes = baos.toByteArray();

                File dir = new File(getCacheDir(), "images");
                if (!dir.exists()) dir.mkdirs();
                pendingPhotoFile = new File(dir, "lan_img_" + System.currentTimeMillis() + ".jpg");
                try (FileOutputStream fos = new FileOutputStream(pendingPhotoFile)) {
                    fos.write(pendingPhotoBytes);
                }

                runOnUiThread(() -> {
                    ivImagePreview.setImageBitmap(scaled);
                    tvImagePreviewMeta.setText("Preview Photo · " + (pendingPhotoBytes.length / 1024) + " KB");
                    imagePreviewOverlay.setVisibility(View.VISIBLE);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Unable to load image", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void sendPendingPreviewImage() {
        if (pendingPhotoFile == null || pendingPhotoBytes == null) return;
        String caption = etImageCaption.getText().toString().trim();
        String b64 = Base64.encodeToString(pendingPhotoBytes, Base64.NO_WRAP);

        String id = UUID.randomUUID().toString();
        MessageEntity entity = new MessageEntity(id, roomId, prefs.getUserId(), prefs.getDisplayName(), "image", caption, System.currentTimeMillis(), true);
        entity.mediaPath = pendingPhotoFile.getAbsolutePath();
        entity.status = 2;

        LanPacket packet = new LanPacket(LanPacket.TYPE_IMAGE, prefs.getDisplayName(), prefs.getUserId(), b64, id);
        packet.fileName = caption;
        dispatchPacket(packet);

        persistAndDisplayMessage(entity, caption.isEmpty() ? "📷 Photo" : "📷 " + caption);

        imagePreviewOverlay.setVisibility(View.GONE);
        etImageCaption.setText("");
        pendingPhotoBytes = null;
        pendingPhotoFile = null;
    }

    private void sendFileFromUri(Uri uri) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return;
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) != -1) {
                    baos.write(buf, 0, n);
                }
                byte[] bytes = baos.toByteArray();
                String fileName = queryFileName(uri);

                File dir = new File(getFilesDir(), "files");
                if (!dir.exists()) dir.mkdirs();
                File local = new File(dir, System.currentTimeMillis() + "_" + fileName);
                try (FileOutputStream fos = new FileOutputStream(local)) {
                    fos.write(bytes);
                }

                String id = UUID.randomUUID().toString();
                MessageEntity entity = new MessageEntity(id, roomId, prefs.getUserId(), prefs.getDisplayName(), "file", fileName, System.currentTimeMillis(), true);
                entity.fileName = fileName;
                entity.mediaPath = local.getAbsolutePath();
                entity.status = 2;

                LanPacket packet = new LanPacket(LanPacket.TYPE_FILE, prefs.getDisplayName(), prefs.getUserId(), Base64.encodeToString(bytes, Base64.NO_WRAP), id);
                packet.fileName = fileName;
                dispatchPacket(packet);

                runOnUiThread(() -> persistAndDisplayMessage(entity, "📄 " + fileName));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "File send failed", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private String queryFileName(Uri uri) {
        String result = "lan_file.dat";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) result = c.getString(idx);
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private void startVoiceRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO);
            return;
        }
        try {
            File dir = new File(getFilesDir(), "voice");
            if (!dir.exists()) dir.mkdirs();
            currentVoiceFile = new File(dir, "voice_" + System.currentTimeMillis() + ".m4a");
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setOutputFile(currentVoiceFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();

            recordingVoice = true;
            recordStartMs = System.currentTimeMillis();
            inputPillBar.setVisibility(View.INVISIBLE);
            recordingBar.setVisibility(View.VISIBLE);
            btnRecCancel.setVisibility(View.GONE);
            tvRecSlideHint.setText("◀ Slide to cancel · ▲ Lock");
            tvRecTimer.setText("0:00");
            vRecPulseDot.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulse_live_dot));
            timerHandler.post(timerRunnable);

            SoundManager.getInstance(this).play(SoundManager.SoundType.RECORD_START);
            SoundManager.getInstance(this).performHaptic(btnSendOrMic, 20);
        } catch (Exception e) {
            SoundManager.getInstance(this).play(SoundManager.SoundType.ERROR);
        }
    }

    private void stopVoiceRecording(boolean send) {
        if (!recordingVoice) return;
        recordingVoice = false;
        recordingLocked = false;
        timerHandler.removeCallbacks(timerRunnable);
        vRecPulseDot.clearAnimation();
        recordingBar.setVisibility(View.GONE);
        inputPillBar.setVisibility(View.VISIBLE);

        long durMs = Math.max(1000L, System.currentTimeMillis() - recordStartMs);
        try {
            if (recorder != null) {
                recorder.stop();
                recorder.release();
                recorder = null;
            }
        } catch (Exception ignored) {
            recorder = null;
        }

        SoundManager.getInstance(this).play(SoundManager.SoundType.RECORD_STOP);
        if (!send || currentVoiceFile == null || !currentVoiceFile.exists()) {
            if (currentVoiceFile != null) currentVoiceFile.delete();
            return;
        }

        File voiceFile = currentVoiceFile;
        Executors.newSingleThreadExecutor().execute(() -> {
            String b64 = "";
            try (InputStream is = new java.io.FileInputStream(voiceFile)) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
                b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
            } catch (Exception ignored) {
            }

            String id = UUID.randomUUID().toString();
            LanPacket packet = new LanPacket(LanPacket.TYPE_VOICE, prefs.getDisplayName(), prefs.getUserId(), b64, id);
            packet.durationMs = durMs;
            packet.fileName = voiceFile.getName();
            dispatchPacket(packet);

            runOnUiThread(() -> sendTypedMessage("voice", "Voice Note", voiceFile.getAbsolutePath(), voiceFile.getName(), durMs));
        });
    }

    private void sendTextMessage(String text) {
        String id = UUID.randomUUID().toString();
        LanPacket packet = new LanPacket(LanPacket.TYPE_MESSAGE, prefs.getDisplayName(), prefs.getUserId(), text, id);
        if (replyingTo != null) packet.replyTo = replyingTo.messageId;
        dispatchPacket(packet);
        sendTypedMessage("message", text, null, null, 0L);
    }

    private void sendTypedMessage(String type, String content, String mediaPath, String fileName, long durationMs) {
        String id = UUID.randomUUID().toString();
        MessageEntity entity = new MessageEntity(id, roomId, prefs.getUserId(), prefs.getDisplayName(), type, content, System.currentTimeMillis(), true);
        entity.mediaPath = mediaPath;
        entity.fileName = fileName;
        entity.voiceDurationMs = durationMs;
        if (replyingTo != null) {
            entity.replyToMessageId = replyingTo.messageId;
            entity.replyToPreview = replyingTo.senderName + ": " + replyingTo.content;
        }
        if (disappearingMs > 0) {
            entity.expiresAt = System.currentTimeMillis() + disappearingMs;
        }
        entity.status = 2;

        if (!"message".equals(type) && !"voice".equals(type)) {
            LanPacket packet = new LanPacket(LanPacket.TYPE_MESSAGE, prefs.getDisplayName(), prefs.getUserId(), content, id);
            dispatchPacket(packet);
        }

        clearReply();
        persistAndDisplayMessage(entity, "voice".equals(type) ? "🎙️ Voice Note" : content);
    }

    private void persistAndDisplayMessage(MessageEntity entity, String roomPreview) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(this);
            db.messageDao().insert(entity);
            ChatRoomEntity existing = db.roomDao().getRoom(roomId);
            ChatRoomEntity room = existing != null ? existing : new ChatRoomEntity(roomId, roomName, hostIp, port, false);
            room.lastMessage = roomPreview;
            room.lastMessageTime = entity.timestamp;
            room.isHostedByMe = isHost || room.isHostedByMe;
            db.roomDao().upsert(room);
        });

        adapter.addMessage(entity);
        rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        SoundManager.getInstance(this).play(SoundManager.SoundType.SENT);
        SoundManager.getInstance(this).performHaptic(btnSendOrMic, 14);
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

    private void handleIncomingPacket(LanPacket packet) {
        if (LanPacket.TYPE_TYPING.equals(packet.type)) {
            runOnUiThread(() -> tvSubtitle.setText(packet.sender + " is typing…"));
            return;
        }
        String msgId = packet.messageId != null ? packet.messageId : UUID.randomUUID().toString();
        if (LanPacket.TYPE_VOICE.equals(packet.type) || LanPacket.TYPE_IMAGE.equals(packet.type) || LanPacket.TYPE_FILE.equals(packet.type)) {
            Executors.newSingleThreadExecutor().execute(() -> {
                String savedPath = null;
                try {
                    byte[] raw = Base64.decode(packet.content, Base64.NO_WRAP);
                    String sub = LanPacket.TYPE_VOICE.equals(packet.type) ? "voice" : (LanPacket.TYPE_IMAGE.equals(packet.type) ? "images" : "files");
                    File dir = new File(getFilesDir(), sub);
                    if (!dir.exists()) dir.mkdirs();
                    String ext = LanPacket.TYPE_VOICE.equals(packet.type) ? ".m4a" : (LanPacket.TYPE_IMAGE.equals(packet.type) ? ".jpg" : "_" + packet.fileName);
                    File out = new File(dir, "in_" + System.currentTimeMillis() + ext);
                    try (FileOutputStream fos = new FileOutputStream(out)) {
                        fos.write(raw);
                    }
                    savedPath = out.getAbsolutePath();
                } catch (Exception ignored) {
                }

                String displayBody = LanPacket.TYPE_IMAGE.equals(packet.type)
                        ? (packet.fileName != null ? packet.fileName : "")
                        : (LanPacket.TYPE_FILE.equals(packet.type) ? packet.fileName : "Voice Note");

                MessageEntity entity = new MessageEntity(msgId, roomId, packet.senderId, packet.sender, packet.type, displayBody, packet.time, false);
                entity.mediaPath = savedPath;
                entity.fileName = packet.fileName;
                entity.voiceDurationMs = packet.durationMs;
                AppDatabase.getInstance(this).messageDao().insert(entity);

                runOnUiThread(() -> {
                    adapter.addMessage(entity);
                    rvMessages.scrollToPosition(adapter.getItemCount() - 1);
                    SoundManager.getInstance(this).play(SoundManager.SoundType.RECEIVED_CHAT);
                });
            });
            return;
        }

        if (LanPacket.TYPE_MESSAGE.equals(packet.type) || LanPacket.TYPE_JOIN.equals(packet.type) || LanPacket.TYPE_LEAVE.equals(packet.type)) {
            String msgType = LanPacket.TYPE_MESSAGE.equals(packet.type) ? "message" : "system";
            MessageEntity entity = new MessageEntity(msgId, roomId, packet.senderId, packet.sender, msgType, packet.content, packet.time, false);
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
                    if (hasWindowFocus()) sendReadReceipt(entity.messageId);
                    else NotificationUtils.showMessageNotification(this, roomId, roomName, packet.sender, packet.content, 1);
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
        timerHandler.removeCallbacks(timerRunnable);
        if (adapter != null) adapter.releasePlayer();
        if (clientSocket != null) clientSocket.disconnect();
    }
}
