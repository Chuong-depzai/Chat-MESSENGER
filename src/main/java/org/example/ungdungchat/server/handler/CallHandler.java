package org.example.ungdungchat.server.handler;

import org.example.ungdungchat.server.db.ConversationRepository;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.shared.model.CallSession;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.Packet;

import java.util.logging.Logger;

/**
 * Xử lý các tín hiệu điều khiển cuộc gọi thoại/video (Yêu cầu, Chấp nhận, Từ chối, Kết thúc).
 * Hỗ trợ chuyển tiếp cho cả cuộc gọi trực tiếp 1-1 và cuộc gọi nhóm/phòng chat chung.
 *
 * @author Senior JavaFX Developer
 */
public class CallHandler {
    private static final Logger LOGGER = Logger.getLogger(CallHandler.class.getName());

    private final SessionManager sessionManager;
    private final ConversationRepository convRepo;

    public CallHandler(SessionManager sessionManager, ConversationRepository convRepo) {
        this.sessionManager = sessionManager;
        this.convRepo = convRepo;
    }

    /** Chuyển tiếp tín hiệu cuộc gọi thoại tới người nhận hoặc tất cả thành viên trong nhóm */
    public void handleCall(ClientSession session, Packet packet) {
        CallSession call = packet.getPayloadAs(CallSession.class);
        if (call == null) return;

        User currentUser = session.getUser();
        if (currentUser == null) return;

        LOGGER.info("Xử lý tín hiệu cuộc gọi [" + packet.getType() + "] từ " + currentUser.getUsername());

        // 1. Trường hợp có receiverId chỉ định cụ thể (Cuộc gọi trực tiếp 1-1)
        if (call.getReceiverId() != null && !call.getReceiverId().isBlank()) {
            String targetUserId = currentUser.getId().equals(call.getCallerId())
                    ? call.getReceiverId() : call.getCallerId();

            boolean sent = sessionManager.sendToUser(targetUserId, packet);
            LOGGER.info("Tín hiệu cuộc gọi 1-1 gửi tới: " + targetUserId + " (Kết quả: " + sent + ")");
            if (sent) return;

            // Nếu đây là cuộc gọi 1-1 và người nhận đang ngoại tuyến khi gửi CALL_REQUEST, báo lại cho người gọi thay vì broadcast
            if (org.example.ungdungchat.shared.protocol.EventType.CALL_REQUEST.equals(packet.getType())) {
                CallSession unavailable = new CallSession(call.getCallId(), call.getCallerId(), call.getCallerName(),
                        call.getReceiverId(), call.getReceiverName());
                unavailable.setConversationId(call.getConversationId());
                unavailable.setCallType(call.getCallType());
                unavailable.setStatus(CallSession.STATUS_MISSED);
                session.sendPacket(Packet.create(org.example.ungdungchat.shared.protocol.EventType.CALL_REJECT)
                        .withPayload(unavailable));
            }
            return;
        }

        // 2. Trường hợp cuộc gọi nhóm hoặc phòng chat chung
        if (call.getConversationId() != null) {
            Conversation conv = convRepo.findById(call.getConversationId());
            if (conv != null) {
                if (Conversation.TYPE_PUBLIC.equals(conv.getType())) {
                    // Phát sóng cho tất cả các client online khác
                    sessionManager.broadcast(packet, currentUser.getId());
                    LOGGER.info("Phát sóng tín hiệu cuộc gọi phòng chat chung tới tất cả người dùng online.");
                } else if (conv.getMemberIds() != null) {
                    for (String memberId : conv.getMemberIds()) {
                        if (!memberId.equals(currentUser.getId())) {
                            sessionManager.sendToUser(memberId, packet);
                        }
                    }
                    LOGGER.info("Chuyển tiếp tín hiệu cuộc gọi nhóm tới các thành viên.");
                }
            } else {
                // Dự phòng: phát sóng tới tất cả nếu không tìm thấy conv
                sessionManager.broadcast(packet, currentUser.getId());
            }
        } else {
            sessionManager.broadcast(packet, currentUser.getId());
        }
    }
}
