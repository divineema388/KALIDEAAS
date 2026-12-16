package com.dealabs.landchat.utils;

import android.content.Context;
import android.net.wifi.WifiManager;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Random;

public class NetworkUtils {
    public static final int DEFAULT_PORT = 5000;
    public static final int DISCOVERY_UDP_PORT = 5001;

    /**
     * Detects local Wi-Fi or Hotspot IPv4 address (e.g. 192.168.43.1 on Android Hotspot or 192.168.1.x on router).
     */
    public static String getLocalIpv4Address(Context context) {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface nif : Collections.list(interfaces)) {
                if (!nif.isUp() || nif.isLoopback()) continue;
                String name = nif.getName().toLowerCase();
                boolean preferred = name.contains("wlan") || name.contains("ap") || name.contains("swlan");
                for (InetAddress addr : Collections.list(nif.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String host = addr.getHostAddress();
                        if (preferred) return host;
                    }
                }
            }
            // Fallback: any non-loopback IPv4
            for (NetworkInterface nif : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InetAddress addr : Collections.list(nif.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.getConnectionInfo() != null) {
                int ip = wm.getConnectionInfo().getIpAddress();
                if (ip != 0) {
                    return String.format("%d.%d.%d.%d", (ip & 0xff), (ip >> 8 & 0xff), (ip >> 16 & 0xff), (ip >> 24 & 0xff));
                }
            }
        } catch (Exception ignored) {
        }
        return "192.168.43.1";
    }

    public static String generateSixDigitRoomCode() {
        int num = 100000 + new Random().nextInt(900000);
        return String.valueOf(num);
    }

    public static String buildSharePayload(String roomName, String ip, int port, String roomCode, boolean hasPassword) {
        return "DEALABS_LANDCHAT|" + roomName + "|" + ip + "|" + port + "|" + roomCode + "|" + (hasPassword ? "1" : "0");
    }
}
