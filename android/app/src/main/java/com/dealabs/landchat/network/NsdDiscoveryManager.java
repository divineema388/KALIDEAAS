package com.dealabs.landchat.network;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;

import com.dealabs.landchat.models.DiscoveredRoom;
import com.dealabs.landchat.utils.NetworkUtils;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Combines Android NSD/mDNS (_dealabschat._tcp.) with UDP broadcast discovery
 * so nearby rooms appear reliably on both router Wi-Fi and Android Hotspot.
 */
public class NsdDiscoveryManager {
    private static final String SERVICE_TYPE = "_dealabschat._tcp.";

    public interface DiscoveryListener {
        void onRoomFound(DiscoveredRoom room);
    }

    private final NsdManager nsdManager;
    private NsdManager.RegistrationListener regListener;
    private NsdManager.DiscoveryListener discListener;
    private ExecutorService udpExecutor;
    private volatile boolean broadcasting = false;
    private volatile boolean listening = false;

    public NsdDiscoveryManager(Context context) {
        this.nsdManager = (NsdManager) context.getApplicationContext().getSystemService(Context.NSD_SERVICE);
    }

    public void advertiseRoom(String roomName, String roomCode, String hostIp, int port, boolean hasPassword, String hostName) {
        NsdServiceInfo info = new NsdServiceInfo();
        info.setServiceName("DEALabs-" + roomCode);
        info.setServiceType(SERVICE_TYPE);
        info.setPort(port);

        regListener = new NsdManager.RegistrationListener() {
            @Override public void onServiceRegistered(NsdServiceInfo serviceInfo) {}
            @Override public void onRegistrationFailed(NsdServiceInfo serviceInfo, int errorCode) {}
            @Override public void onServiceUnregistered(NsdServiceInfo serviceInfo) {}
            @Override public void onUnregistrationFailed(NsdServiceInfo serviceInfo, int errorCode) {}
        };
        try {
            nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, regListener);
        } catch (Exception ignored) {
        }

        // UDP beacon every 2s for hotspot compatibility
        broadcasting = true;
        udpExecutor = Executors.newSingleThreadExecutor();
        udpExecutor.execute(() -> {
            String beacon = NetworkUtils.buildSharePayload(roomName, hostIp, port, roomCode, hasPassword) + "|" + hostName;
            byte[] data = beacon.getBytes(StandardCharsets.UTF_8);
            try (DatagramSocket ds = new DatagramSocket()) {
                ds.setBroadcast(true);
                InetAddress broadcast = InetAddress.getByName("255.255.255.255");
                while (broadcasting) {
                    ds.send(new DatagramPacket(data, data.length, broadcast, NetworkUtils.DISCOVERY_UDP_PORT));
                    Thread.sleep(2000);
                }
            } catch (Exception ignored) {
            }
        });
    }

    public void startDiscovery(DiscoveryListener listener) {
        discListener = new NsdManager.DiscoveryListener() {
            @Override public void onDiscoveryStarted(String regType) {}
            @Override public void onServiceFound(NsdServiceInfo service) {
                nsdManager.resolveService(service, new NsdManager.ResolveListener() {
                    @Override public void onResolveFailed(NsdServiceInfo serviceInfo, int errorCode) {}
                    @Override public void onServiceResolved(NsdServiceInfo resolved) {
                        if (resolved.getHost() != null) {
                            listener.onRoomFound(new DiscoveredRoom(
                                    resolved.getServiceName(),
                                    resolved.getServiceName().replace("DEALabs-", ""),
                                    resolved.getHost().getHostAddress(),
                                    resolved.getPort(),
                                    false,
                                    1,
                                    "LAN Host"
                            ));
                        }
                    }
                });
            }
            @Override public void onServiceLost(NsdServiceInfo service) {}
            @Override public void onDiscoveryStopped(String serviceType) {}
            @Override public void onStartDiscoveryFailed(String serviceType, int errorCode) {}
            @Override public void onStopDiscoveryFailed(String serviceType, int errorCode) {}
        };
        try {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discListener);
        } catch (Exception ignored) {
        }

        listening = true;
        udpExecutor = Executors.newSingleThreadExecutor();
        udpExecutor.execute(() -> {
            try (DatagramSocket ds = new DatagramSocket(NetworkUtils.DISCOVERY_UDP_PORT)) {
                byte[] buf = new byte[1024];
                while (listening) {
                    DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                    ds.receive(pkt);
                    String raw = new String(pkt.getData(), 0, pkt.getLength(), StandardCharsets.UTF_8);
                    if (raw.startsWith("DEALABS_LANDCHAT|")) {
                        String[] parts = raw.split("\\|");
                        if (parts.length >= 6) {
                            listener.onRoomFound(new DiscoveredRoom(
                                    parts[1],
                                    parts[4],
                                    parts[2],
                                    Integer.parseInt(parts[3]),
                                    "1".equals(parts[5]),
                                    1,
                                    parts.length > 6 ? parts[6] : "LAN Host"
                            ));
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        });
    }

    public void stopAll() {
        broadcasting = false;
        listening = false;
        try {
            if (regListener != null) nsdManager.unregisterService(regListener);
        } catch (Exception ignored) {
        }
        try {
            if (discListener != null) nsdManager.stopServiceDiscovery(discListener);
        } catch (Exception ignored) {
        }
        if (udpExecutor != null) udpExecutor.shutdownNow();
    }
}
