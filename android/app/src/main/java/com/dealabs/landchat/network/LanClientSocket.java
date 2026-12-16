package com.dealabs.landchat.network;

import com.dealabs.landchat.models.LanPacket;
import com.dealabs.landchat.utils.CryptoUtils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.SecretKey;

public class LanClientSocket {
    public enum ConnectionState { WAITING, CONNECTING, CONNECTED, RECONNECTING, DISCONNECTED }

    public interface ClientListener {
        void onStateChanged(ConnectionState state, int latencyMs);
        void onPacketReceived(LanPacket packet);
    }

    private final String hostIp;
    private final int port;
    private final String userId;
    private final String displayName;
    private final String avatarEmoji;
    private final SecretKey roomKey;
    private final ClientListener listener;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ExecutorService sendExecutor = Executors.newSingleThreadExecutor();
    private Socket socket;
    private BufferedWriter writer;
    private volatile boolean active = false;

    public LanClientSocket(String hostIp, int port, String userId, String displayName, String avatarEmoji, String password, ClientListener listener) throws Exception {
        this.hostIp = hostIp;
        this.port = port;
        this.userId = userId;
        this.displayName = displayName;
        this.avatarEmoji = avatarEmoji;
        this.roomKey = (password != null && !password.isEmpty()) ? CryptoUtils.deriveKeyFromPassword(password) : null;
        this.listener = listener;
    }

    public void connect() {
        if (active) return;
        active = true;
        executor.execute(() -> {
            int attempt = 0;
            while (active) {
                try {
                    if (listener != null) {
                        listener.onStateChanged(attempt == 0 ? ConnectionState.CONNECTING : ConnectionState.RECONNECTING, -1);
                    }
                    long start = System.currentTimeMillis();
                    socket = new Socket();
                    socket.connect(new InetSocketAddress(hostIp, port), 4500);
                    int rtt = (int) (System.currentTimeMillis() - start);
                    writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                    BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

                    attempt = 0;
                    if (listener != null) listener.onStateChanged(ConnectionState.CONNECTED, rtt);

                    LanPacket join = new LanPacket(LanPacket.TYPE_JOIN, displayName, userId, displayName + " joined", UUID.randomUUID().toString());
                    join.senderAvatar = avatarEmoji;
                    sendPacket(join);

                    String line;
                    while (active && (line = reader.readLine()) != null) {
                        LanPacket packet = LanPacket.fromJson(line);
                        if (packet == null) continue;
                        if (packet.encrypted && roomKey != null && packet.content != null) {
                            try {
                                packet.content = CryptoUtils.decrypt(packet.content, roomKey);
                                packet.encrypted = false;
                            } catch (Exception e) {
                                packet.content = "[Unable to decrypt — check room password]";
                            }
                        }
                        if (listener != null) listener.onPacketReceived(packet);
                    }
                } catch (Exception e) {
                    attempt++;
                    if (listener != null) listener.onStateChanged(ConnectionState.WAITING, -1);
                    try {
                        Thread.sleep(Math.min(5000, 1200L * attempt));
                    } catch (InterruptedException ignored) {
                        break;
                    }
                }
            }
            if (listener != null) listener.onStateChanged(ConnectionState.DISCONNECTED, -1);
        });
    }

    public void sendPacket(LanPacket packet) {
        sendExecutor.execute(() -> {
            try {
                if (roomKey != null && packet.content != null && !packet.content.isEmpty() && !packet.encrypted) {
                    packet.content = CryptoUtils.encrypt(packet.content, roomKey);
                    packet.encrypted = true;
                }
                if (writer != null) {
                    writer.write(packet.toJson());
                    writer.newLine();
                    writer.flush();
                }
            } catch (Exception ignored) {
            }
        });
    }

    public void disconnect() {
        active = false;
        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {
        }
        executor.shutdownNow();
        sendExecutor.shutdownNow();
    }
}
