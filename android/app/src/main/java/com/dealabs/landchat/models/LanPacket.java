package com.dealabs.landchat.models;

import com.google.gson.Gson;

public class LanPacket {
    // All 16 protocol message types
    public static final String TYPE_MESSAGE = "message";
    public static final String TYPE_JOIN = "join";
    public static final String TYPE_LEAVE = "leave";
    public static final String TYPE_TYPING = "typing";
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VOICE = "voice";
    public static final String TYPE_FILE = "file";
    public static final String TYPE_REACTION = "reaction";
    public static final String TYPE_EDIT = "edit";
    public static final String TYPE_DELETE = "delete";
    public static final String TYPE_PIN = "pin";
    public static final String TYPE_PRIVATE_MESSAGE = "private_message";
    public static final String TYPE_USER_LIST = "user_list";
    public static final String TYPE_STATUS = "status";
    public static final String TYPE_RECEIPT = "receipt";
    public static final String TYPE_KICK = "kick";

    public String type;
    public String sender;
    public String senderId;
    public String content;
    public long time;
    public String replyTo;
    public String messageId;

    // Optional metadata for routing, encryption, media, and reactions
    public String targetId;
    public String roomCode;
    public String mimeType;
    public String fileName;
    public long durationMs;
    public boolean encrypted;
    public String senderAvatar;
    public String senderColor;

    private static final Gson GSON = new Gson();

    public LanPacket() {
        this.time = System.currentTimeMillis();
    }

    public LanPacket(String type, String sender, String senderId, String content, String messageId) {
        this.type = type;
        this.sender = sender;
        this.senderId = senderId;
        this.content = content;
        this.messageId = messageId;
        this.time = System.currentTimeMillis();
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static LanPacket fromJson(String json) {
        return GSON.fromJson(json, LanPacket.class);
    }
}
