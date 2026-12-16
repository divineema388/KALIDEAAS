package com.dealabs.landchat.models;

public class UserProfile {
    public String userId;
    public String displayName;
    public String about;
    public String avatarEmoji;
    public String avatarPhotoUri;
    public String accentColorHex;
    public boolean online;
    public boolean muted;
    public boolean blocked;
    public long lastSeen;

    public UserProfile(String userId, String displayName, String about, String avatarEmoji, String accentColorHex) {
        this.userId = userId;
        this.displayName = displayName;
        this.about = about;
        this.avatarEmoji = avatarEmoji;
        this.accentColorHex = accentColorHex;
        this.online = true;
        this.lastSeen = System.currentTimeMillis();
    }
}
