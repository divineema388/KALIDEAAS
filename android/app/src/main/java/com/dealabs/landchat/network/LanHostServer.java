package com.dealabs.landchat.network;

import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.models.UserProfile;
import com.dealabs.landchat.utils.CryptoUtils;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.SecretKey;

public class LanHostServer {
    public interface HostListener {
        void onPacketReceived(LanPacket packet);
        void onPeersChanged(List<UserProfile> peers);
        void onServerError(String message);
    }

    private final int port;
    private final String roomName;
    private final String hostUserId;
    private final String hostDisplayName;
    private final SecretKey roomKey;
    private final HostListener listener;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final Map<String, Boolean> mutedPeers = new ConcurrentHashMap<>();
    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public LanHostServer(int port, String roomName, String hostUserId, String hostDisplayName, String password, HostListener listener) throws Exception {
        this.port = port;
        this.roomName = roomName;
        this.hostUserId = hostUserId;
        this.hostDisplayName = hostDisplayName;
        this.roomKey = (password != null && !password.isEmpty()) ? CryptoUtils.deriveKeyFromPassword(password) : null;
        this.listener = listener;
    }

    public void start() {
        if (running) return;
        running = true;
        executor.execute(() -> {
            try {
                serverSocket = new ServerSocket(port);
                while (running) {
                    Socket socket = serverSocket.accept();
                    ClientHandler handler = new ClientHandler(socket);
                    executor.execute(handler);
                }
            } catch (Exception e) {
                if (running && listener != null) {
                    listener.onServerError(e.getMessage());
                }
            }
        });
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (Exception ignored) {
        }
        for (ClientHandler ch : clients.values()) {
            ch.close();
        }
        clients.clear();
        executor.shutdownNow();
    }

    public void broadcastPacket(LanPacket packet) {
        if (roomKey != null && packet.content != null && !packet.content.isEmpty() && !packet.encrypted) {
            try {
                packet.content = CryptoUtils.encrypt(packet.content, roomKey);
                packet.encrypted = true;
            } catch (Exception ignored) {
            }
        }
        String line = packet.toJson();
        for (ClientHandler ch : clients.values()) {
            ch.sendLine(line);
        }
    }

    public void sendPrivatePacket(LanPacket packet) {
        if (roomKey != null && packet.content != null && !packet.encrypted) {
            try {
                packet.content = CryptoUtils.encrypt(packet.content, roomKey);
                packet.encrypted = true;
            } catch (Exception ignored) {
            }
        }
        ClientHandler target = clients.get(packet.targetId);
        if (target != null) {
            target.sendLine(packet.toJson());
        }
        if (hostUserId.equals(packet.targetId) && listener != null) {
            listener.onPacketReceived(decodeIfEncrypted(packet));
        }
    }

    public void kickPeer(String peerId) {
        ClientHandler ch = clients.remove(peerId);
        if (ch != null) {
            LanPacket kick = new LanPacket(LanPacket.TYPE_KICK, hostDisplayName, hostUserId, "Removed by host", UUID.randomUUID().toString());
            ch.sendLine(kick.toJson());
            ch.close();
            broadcastUserList();
        }
    }

    public void toggleMutePeer(String peerId) {
        boolean next = !Boolean.TRUE.equals(mutedPeers.get(peerId));
        mutedPeers.put(peerId, next);
        broadcastUserList();
    }

    private LanPacket decodeIfEncrypted(LanPacket packet) {
        if (packet.encrypted && roomKey != null && packet.content != null) {
            try {
                packet.content = CryptoUtils.decrypt(packet.content, roomKey);
                packet.encrypted = false;
            } catch (Exception e) {
                packet.content = "[Encrypted message — invalid room password]";
            }
        }
        return packet;
    }

    private void broadcastUserList() {
        List<UserProfile> list = new ArrayList<>();
        list.add(new UserProfile(hostUserId, hostDisplayName + " (Host)", "Room Host", "🦊", "#FF3B5C"));
        for (ClientHandler ch : clients.values()) {
            if (ch.profile != null) {
                ch.profile.muted = Boolean.TRUE.equals(mutedPeers.get(ch.profile.userId));
                list.add(ch.profile);
            }
        }
        if (listener != null) listener.onPeersChanged(list);
        LanPacket ul = new LanPacket(LanPacket.TYPE_USER_LIST, hostDisplayName, hostUserId, new Gson().toJson(list), UUID.randomUUID().toString());
        broadcastPacket(ul);
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private BufferedWriter writer;
        private UserProfile profile;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                String line;
                while (running && (line = reader.readLine()) != null) {
                    LanPacket packet = LanPacket.fromJson(line);
                    if (packet == null) continue;

                    if (LanPacket.TYPE_JOIN.equals(packet.type)) {
                        profile = new UserProfile(packet.senderId, packet.sender, "Connected via LAN", packet.senderAvatar != null ? packet.senderAvatar : "🐼", packet.senderColor != null ? packet.senderColor : "#38BDF8");
                        clients.put(packet.senderId, this);
                        broadcastUserList();
                    }

                    if (Boolean.TRUE.equals(mutedPeers.get(packet.senderId)) && LanPacket.TYPE_MESSAGE.equals(packet.type)) {
                        continue;
                    }

                    if (LanPacket.TYPE_PRIVATE_MESSAGE.equals(packet.type) && packet.targetId != null) {
                        sendPrivatePacket(packet);
                        continue;
                    }

                    // Relay raw packet to other peers
                    for (ClientHandler peer : clients.values()) {
                        if (peer != this) peer.sendLine(line);
                    }

                    if (listener != null) {
                        listener.onPacketReceived(decodeIfEncrypted(packet));
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (profile != null) {
                    clients.remove(profile.userId);
                    LanPacket leave = new LanPacket(LanPacket.TYPE_LEAVE, profile.displayName, profile.userId, profile.displayName + " left", UUID.randomUUID().toString());
                    broadcastPacket(leave);
                    if (listener != null) listener.onPacketReceived(leave);
                    broadcastUserList();
                }
                close();
            }
        }

        synchronized void sendLine(String json) {
            try {
                if (writer != null) {
                    writer.write(json);
                    writer.newLine();
                    writer.flush();
                }
            } catch (Exception ignored) {
            }
        }

        void close() {
            try {
                socket.close();
            } catch (Exception ignored) {
            }
        }
    }
}
