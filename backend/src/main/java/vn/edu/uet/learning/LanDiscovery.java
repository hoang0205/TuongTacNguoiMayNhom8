package vn.edu.uet.learning;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Responds to UDP LAN discovery probes from the Android app so phones on the same Wi-Fi
// find the backend automatically without typing the computer's IP address every time.
@Component
class LanDiscovery {
    static final String PROBE = "MAYHOC_DISCOVER";
    static final String REPLY_PREFIX = "MAYHOC_SERVER:";
    private static final Logger log = LoggerFactory.getLogger(LanDiscovery.class);

    private final boolean enabled;
    private final int discoveryPort;
    private final int serverPort;
    private volatile boolean running;
    private DatagramSocket socket;

    LanDiscovery(
        @Value("${app.discovery.enabled:true}") boolean enabled,
        @Value("${app.discovery.port:41234}") int discoveryPort,
        @Value("${server.port:8081}") int serverPort
    ) {
        this.enabled = enabled;
        this.discoveryPort = discoveryPort;
        this.serverPort = serverPort;
    }

    @PostConstruct
    void start() {
        if (!enabled) return;
        try {
            socket = new DatagramSocket(null);
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress(discoveryPort));
            socket.setBroadcast(true);
            running = true;
            Thread t = new Thread(this::listen, "mayhoc-lan-discovery");
            t.setDaemon(true);
            t.start();
            log.info("LAN discovery listening on UDP port {} (advertising HTTP port {})", discoveryPort, serverPort);
        } catch (Exception e) {
            log.warn("LAN discovery disabled (could not bind UDP port {}): {}", discoveryPort, e.getMessage());
        }
    }

    private void listen() {
        byte[] buffer = new byte[128];
        byte[] reply = (REPLY_PREFIX + serverPort).getBytes(StandardCharsets.UTF_8);
        while (running && socket != null && !socket.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String msg = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8).trim();
                if (PROBE.equals(msg)) {
                    DatagramPacket response = new DatagramPacket(reply, reply.length, packet.getAddress(), packet.getPort());
                    socket.send(response);
                }
            } catch (Exception e) {
                if (running) log.debug("LAN discovery packet error: {}", e.getMessage());
            }
        }
    }

    @PreDestroy
    void stop() {
        running = false;
        if (socket != null) socket.close();
    }
}
