package org.example.ungdungchat.server.net;

import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.Frame;
import org.example.ungdungchat.shared.protocol.Packet;
import org.example.ungdungchat.shared.protocol.ProtocolUtils;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Đại diện cho một phiên kết nối Socket TCP của Client với Server.
 *
 * <p>Quản lý socket, luồng xuất dữ liệu (DataOutputStream), định danh người dùng
 * và gửi gói tin nhị phân an toàn giữa các luồng.</p>
 *
 * @author Senior JavaFX Developer
 */
public class ClientSession {
    private static final Logger LOGGER = Logger.getLogger(ClientSession.class.getName());

    private final String sessionId;
    private final Socket socket;
    private final DataOutputStream os;
    private final Instant connectedAt;

    private User user;
    private String token;

    public ClientSession(String sessionId, Socket socket, DataOutputStream os) {
        this.sessionId = sessionId;
        this.socket = socket;
        this.os = os;
        this.connectedAt = Instant.now();
    }

    public String getSessionId() {
        return sessionId;
    }

    public Socket getSocket() {
        return socket;
    }

    public Instant getConnectedAt() {
        return connectedAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getRemoteAddress() {
        if (socket != null && socket.getRemoteSocketAddress() != null) {
            return socket.getRemoteSocketAddress().toString();
        }
        return "unknown";
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    /** Gửi gói tin Packet JSON tới Client qua Socket */
    public synchronized boolean sendPacket(Packet packet) {
        if (!isConnected()) return false;
        try {
            ProtocolUtils.writePacket(os, packet);
            return true;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Lỗi gửi packet tới session {0}: {1}", new Object[]{sessionId, e.getMessage()});
            close();
            return false;
        }
    }

    /** Gửi frame nhị phân tùy chỉnh tới Client qua Socket */
    public synchronized boolean sendFrame(byte type, byte[] payload) {
        if (!isConnected()) return false;
        try {
            ProtocolUtils.writeFrame(os, type, payload);
            return true;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Lỗi gửi frame tới session {0}: {1}", new Object[]{sessionId, e.getMessage()});
            close();
            return false;
        }
    }

    /** Đóng socket và kết thúc phiên làm việc */
    public void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {}
    }
}
