package org.example.ungdungchat.server.handler;

import com.google.gson.reflect.TypeToken;
import org.example.ungdungchat.server.db.AuditLogRepository;
import org.example.ungdungchat.server.db.ConversationRepository;
import org.example.ungdungchat.server.db.MessageRepository;
import org.example.ungdungchat.server.db.MongoDBManager;
import org.example.ungdungchat.server.db.UserRepository;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.Map;
import java.util.logging.Logger;

/**
 * Xử lý các nghiệp vụ quản trị máy chủ (Thống kê hệ thống, Kick, Ban, Broadcast).
 *
 * @author Senior JavaFX Developer
 */
public class AdminHandler {
    private static final Logger LOGGER = Logger.getLogger(AdminHandler.class.getName());

    private final UserRepository userRepo;
    private final MessageRepository msgRepo;
    private final ConversationRepository convRepo;
    private final AuditLogRepository auditRepo;
    private final SessionManager sessionManager;

    public AdminHandler(UserRepository userRepo, MessageRepository msgRepo, ConversationRepository convRepo,
                        AuditLogRepository auditRepo, SessionManager sessionManager) {
        this.userRepo = userRepo;
        this.msgRepo = msgRepo;
        this.convRepo = convRepo;
        this.auditRepo = auditRepo;
        this.sessionManager = sessionManager;
    }

    /** Trả về thông số thống kê sức khỏe máy chủ */
    public void handleAdminStats(ClientSession session, Packet packet) {
        long totalUsers = userRepo.count();
        long totalMessages = msgRepo.count();
        int activeConnections = sessionManager.getActiveSessionCount();
        int onlineUsers = sessionManager.getOnlineUserCount();
        boolean isMongo = MongoDBManager.getInstance().isMongoConnected();

        Map<String, Object> stats = Map.of(
                "totalUsers", totalUsers,
                "totalMessages", totalMessages,
                "activeConnections", activeConnections,
                "onlineUsers", onlineUsers,
                "isMongoConnected", isMongo,
                "uptime", "Đang chạy ổn định"
        );

        session.sendPacket(Packet.ok(EventType.ADMIN_STATS, packet.getRequestId(), "Thống kê hệ thống", stats));
    }

    /** Trả về danh sách phiên client đang kết nối */
    public void handleAdminClientList(ClientSession session, Packet packet) {
        session.sendPacket(Packet.ok(EventType.ADMIN_CLIENT_LIST, packet.getRequestId(), "Danh sách kết nối", sessionManager.getAllSessions()));
    }

    /** Kick ngắt kết nối một người dùng */
    public void handleAdminKick(ClientSession session, Packet packet) {
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String targetUserId = data != null ? data.get("userId") : null;
        if (targetUserId != null) {
            sessionManager.removeSession(targetUserId);
        }
        session.sendPacket(Packet.ok(EventType.ADMIN_KICK, packet.getRequestId(), "Đã ngắt kết nối người dùng", null));
    }

    /** Ban cấm tài khoản người dùng */
    public void handleAdminBan(ClientSession session, Packet packet) {
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String targetUserId = data != null ? data.get("userId") : null;
        if (targetUserId != null) {
            userRepo.updateStatus(targetUserId, "BANNED");
            sessionManager.removeSession(targetUserId);
        }
        session.sendPacket(Packet.ok(EventType.ADMIN_BAN, packet.getRequestId(), "Đã cấm tài khoản người dùng", null));
    }
}
