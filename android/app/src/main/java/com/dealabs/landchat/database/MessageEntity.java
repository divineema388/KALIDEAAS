package com.dealabs.landchat.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class MessageEntity {
    @PrimaryKey
    @NonNull
    public String messageId;

    public String roomId;
    public String senderId;
    public String senderName;
    public String senderColor;
    public String type;          // message, image, voice, file, sticker, system
    public String content;
    public String mediaPath;
    public String fileName;
    public long voiceDurationMs;
    public long timestamp;
    public String replyToMessageId;
    public String replyToPreview;
    public String reactionsJson; // {"❤️":["u1","u2"], "🔥":["u3"]}
    public int status;           // 0=clock, 1=sent, 2=delivered, 3=seen
    public boolean isMine;
    public boolean isEdited;
    public boolean isDeleted;
    public boolean isPinned;
    public boolean isStarred;
    public long expiresAt;       // 0 = never, otherwise epoch ms for disappearing messages

    public MessageEntity(@NonNull String messageId, String roomId, String senderId, String senderName, String type, String content, long timestamp, boolean isMine) {
        this.messageId = messageId;
        this.roomId = roomId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.type = type;
        this.content = content;
        this.timestamp = timestamp;
        this.isMine = isMine;
        this.status = isMine ? 0 : 3;
        this.reactionsJson = "{}";
    }
}
