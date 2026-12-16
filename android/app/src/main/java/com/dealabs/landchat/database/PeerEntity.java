package com.dealabs.landchat.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "peers")
public class PeerEntity {
    @PrimaryKey
    @NonNull
    public String peerId;

    public String displayName;
    public String about;
    public String avatarEmoji;
    public String colorHex;
    public boolean isOnline;
    public boolean isBlocked;
    public boolean isMuted;
    public long lastSeen;

    public PeerEntity(@NonNull String peerId, String displayName, String avatarEmoji, String colorHex) {
        this.peerId = peerId;
        this.displayName = displayName;
        this.avatarEmoji = avatarEmoji;
        this.colorHex = colorHex;
        this.lastSeen = System.currentTimeMillis();
    }
}
