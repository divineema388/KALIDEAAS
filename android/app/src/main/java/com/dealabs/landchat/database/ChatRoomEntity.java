package com.dealabs.landchat.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "chat_rooms")
public class ChatRoomEntity {
    @PrimaryKey
    @NonNull
    public String roomId;

    public String roomName;
    public String roomCode;
    public String hostIp;
    public int port;
    public boolean isPrivateChat;
    public String targetPeerId;
    public boolean isPasswordProtected;
    public String lastMessage;
    public long lastMessageTime;
    public int unreadCount;
    public boolean isPinned;
    public boolean isArchived;
    public boolean isHostedByMe;
    public long disappearingDurationMs; // 0=off, 3600000=1h, 86400000=24h

    public ChatRoomEntity(@NonNull String roomId, String roomName, String hostIp, int port, boolean isPrivateChat) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.hostIp = hostIp;
        this.port = port;
        this.isPrivateChat = isPrivateChat;
        this.lastMessageTime = System.currentTimeMillis();
    }
}
