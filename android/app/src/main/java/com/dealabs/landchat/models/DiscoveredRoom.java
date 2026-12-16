package com.dealabs.landchat.models;

public class DiscoveredRoom {
    public String roomName;
    public String roomCode;
    public String hostIp;
    public int port;
    public boolean passwordProtected;
    public int memberCount;
    public String hostName;
    public long lastSeenMs;

    public DiscoveredRoom(String roomName, String roomCode, String hostIp, int port, boolean passwordProtected, int memberCount, String hostName) {
        this.roomName = roomName;
        this.roomCode = roomCode;
        this.hostIp = hostIp;
        this.port = port;
        this.passwordProtected = passwordProtected;
        this.memberCount = memberCount;
        this.hostName = hostName;
        this.lastSeenMs = System.currentTimeMillis();
    }
}
