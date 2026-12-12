package org.example.ungdungchat.server.net;

import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Quản lý tập trung toàn bộ các phiên kết nối Socket (ClientSession) đang hoạt động.
 *
 * <p>Theo dõi phiên theo userId, sessionId, hỗ trợ broadcast và gửi tin nhắn đích danh.</p>
 *
 * @author Senior JavaFX Developer
 */
public class SessionManager {
    private static final Logger LOGGER = Logger.getLogger(SessionManager.class.getName());

    private static final SessionManager INSTANCE = new SessionManager();

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    private final Map<String, ClientSession> sessionsBySessionId = new ConcurrentHashMap<>();
    private final Map<String, ClientSession> sessionsByUserId = new ConcurrentHashMap<>();

    private SessionManager() {}

    /** Đăng ký session thô khi client mới kết nối socket */
    public void registerRawSession(ClientSession session) {
        sessionsBySessionId.put(session.getSessionId(), session);
    }

    /** Đăng ký tài khoản người dùng sau khi xác thực đăng nhập thành công */
    public String registerSession(User user, ClientSession session) {
        String token = UUID.randomUUID().toString();
        session.setUser(user);
        session.setToken(token);

        sessionsBySessionId.put(session.getSessionId(), session);
        sessionsByUserId.put(user.getId(), session);

        LOGGER.info("Người dùng đăng nhập thành công: " + user.getUsername() + " (" + user.getId() + ")");
        return token;
    }

    /** Xoá phiên kết nối theo userId */
    public void removeSession(String userId) {
        ClientSession session = sessionsByUserId.remove(userId);
        if (session != null) {
            sessionsBySessionId.remove(session.getSessionId());
            session.close();
        }
    }

    /** Xoá phiên kết nối thô khi socket đóng */
    public void removeSessionBySessionId(String sessionId) {
        ClientSession session = sessionsBySessionId.remove(sessionId);
        if (session != null && session.getUser() != null) {
            sessionsByUserId.remove(session.getUser().getId());
        }
    }

    /** Lấy session theo userId */
    public ClientSession getSessionByUserId(String userId) {
        return sessionsByUserId.get(userId);
    }

    /** Gửi gói tin Packet tới một người dùng cụ thể */
    public boolean sendToUser(String userId, Packet packet) {
        ClientSession session = sessionsByUserId.get(userId);
        if (session != null && session.isConnected()) {
            return session.sendPacket(packet);
        }
        return false;
    }

    /** Gửi frame nhị phân tới một người dùng cụ thể (phục vụ truyền audio) */
    public boolean sendFrameToUser(String userId, byte type, byte[] payload) {
        ClientSession session = sessionsByUserId.get(userId);
        if (session != null && session.isConnected()) {
            return session.sendFrame(type, payload);
        }
        return false;
    }

    /** Phát sóng gói tin tới tất cả người dùng (ngoại trừ excludeUserId) */
    public void broadcast(Packet packet, String excludeUserId) {
        for (Map.Entry<String, ClientSession> entry : sessionsByUserId.entrySet()) {
            if (excludeUserId == null || !excludeUserId.equals(entry.getKey())) {
                entry.getValue().sendPacket(packet);
            }
        }
    }

    /** Lấy số lượng socket kết nối đồng thời */
    public int getActiveSessionCount() {
        return sessionsBySessionId.size();
    }

    /** Lấy số lượng người dùng đã xác thực đang online */
    public int getOnlineUserCount() {
        return sessionsByUserId.size();
    }

    /** Lấy toàn bộ danh sách phiên đang hoạt động */
    public Collection<ClientSession> getAllSessions() {
        return sessionsBySessionId.values();
    }
}
