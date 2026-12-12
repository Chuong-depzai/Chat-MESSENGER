package org.example.ungdungchat.server.handler;

import com.google.gson.reflect.TypeToken;
import org.example.ungdungchat.server.db.ConversationRepository;
import org.example.ungdungchat.server.db.MessageRepository;
import org.example.ungdungchat.server.net.ClientSession;
import org.example.ungdungchat.server.net.SessionManager;
import org.example.ungdungchat.shared.model.Conversation;
import org.example.ungdungchat.shared.model.Message;
import org.example.ungdungchat.shared.model.User;
import org.example.ungdungchat.shared.protocol.EventType;
import org.example.ungdungchat.shared.protocol.Packet;

import java.time.Instant;
import java.util.*;
import java.util.logging.Logger;

/**
 * Xử lý các nghiệp vụ tin nhắn: Gửi, Lấy lịch sử, Chỉnh sửa, Thu hồi, Thả reaction, Đã đọc, Đang nhập.
 *
 * @author Senior JavaFX Developer
 */
public class MessageHandler {
    private static final Logger LOGGER = Logger.getLogger(MessageHandler.class.getName());

    private final MessageRepository msgRepo;
    private final ConversationRepository convRepo;
    private final SessionManager sessionManager;

    public MessageHandler(MessageRepository msgRepo, ConversationRepository convRepo, SessionManager sessionManager) {
        this.msgRepo = msgRepo;
        this.convRepo = convRepo;
        this.sessionManager = sessionManager;
    }

    /** Gửi tin nhắn mới trong hội thoại */
    public void handleMessageSend(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) {
            session.sendPacket(Packet.error(EventType.MESSAGE_SEND, packet.getRequestId(), "Chưa xác thực"));
            return;
        }

        Message msg = packet.getPayloadAs(Message.class);
        if (msg == null || msg.getConversationId() == null || msg.getContent() == null) {
            session.sendPacket(Packet.error(EventType.MESSAGE_SEND, packet.getRequestId(), "Dữ liệu tin nhắn không hợp lệ"));
            return;
        }

        Conversation conv = convRepo.findById(msg.getConversationId());
        if (conv == null) {
            session.sendPacket(Packet.error(EventType.MESSAGE_SEND, packet.getRequestId(), "Không tìm thấy cuộc hội thoại"));
            return;
        }

        msg.setId(UUID.randomUUID().toString());
        msg.setSenderId(currentUser.getId());
        msg.setSenderName(currentUser.getDisplayName());
        msg.setSenderAvatar(currentUser.getAvatarUrl());
        msg.setStatus(Message.STATUS_DELIVERED);
        msg.setCreatedAt(Instant.now());

        msgRepo.save(msg);
        convRepo.updateLastMessage(conv.getId(), msg.getContent(), msg.getCreatedAt());

        session.sendPacket(Packet.ok(EventType.MESSAGE_SEND, packet.getRequestId(), "Gửi tin nhắn thành công", msg));

        // Chuyển tiếp tới tất cả thành viên trong phòng chat (bao gồm cả người gửi để đồng bộ file/voice)
        Packet broadcastPacket = Packet.create(EventType.MESSAGE_RECEIVE).withPayload(msg);
        if (Conversation.TYPE_PUBLIC.equals(conv.getType())) {
            sessionManager.broadcast(broadcastPacket, null);
        } else if (conv.getMemberIds() != null) {
            for (String memberId : conv.getMemberIds()) {
                sessionManager.sendToUser(memberId, broadcastPacket);
            }
        }
    }

    /** Lấy danh sách lịch sử tin nhắn của hội thoại */
    public void handleMessageHistory(ClientSession session, Packet packet) {
        Map<String, Object> data = packet.getPayloadAs(new TypeToken<Map<String, Object>>() {}.getType());
        String conversationId = data != null ? (String) data.get("conversationId") : null;
        int limit = data != null && data.get("limit") != null ? ((Number) data.get("limit")).intValue() : 50;

        if (conversationId == null) {
            session.sendPacket(Packet.error(EventType.MESSAGE_HISTORY, packet.getRequestId(), "Thiếu mã hội thoại"));
            return;
        }

        List<Message> history = msgRepo.getHistory(conversationId, null, limit);
        session.sendPacket(Packet.ok(EventType.MESSAGE_HISTORY, packet.getRequestId(), "Lịch sử tin nhắn", history));
    }

    /** Chỉnh sửa nội dung tin nhắn */
    public void handleMessageEdit(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String messageId = data != null ? data.get("messageId") : null;
        String content = data != null ? data.get("content") : null;

        if (messageId != null && content != null) {
            msgRepo.editMessage(messageId, content);
            Packet editPacket = Packet.create(EventType.MESSAGE_EDIT).withPayload(Map.of("messageId", messageId, "content", content));
            sessionManager.broadcast(editPacket, currentUser != null ? currentUser.getId() : null);
        }
    }

    /** Thu hồi tin nhắn */
    public void handleMessageRecall(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String messageId = data != null ? data.get("messageId") : null;

        if (messageId != null) {
            msgRepo.recallMessage(messageId);
            Packet recallPacket = Packet.create(EventType.MESSAGE_RECALL).withPayload(Map.of("messageId", messageId));
            sessionManager.broadcast(recallPacket, currentUser != null ? currentUser.getId() : null);
        }
    }

    /** Thả cảm xúc emoji cho tin nhắn */
    public void handleMessageReact(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) return;

        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String messageId = data != null ? data.get("messageId") : null;
        String emoji = data != null ? data.get("emoji") : null;
        String action = data != null ? data.get("action") : "ADD";

        if (messageId != null && emoji != null) {
            Message msg = msgRepo.findById(messageId);
            if (msg != null) {
                msg.addReaction(emoji, currentUser.getId());
                msgRepo.save(msg);

                Packet reactPacket = Packet.create(EventType.MESSAGE_REACT).withPayload(Map.of(
                        "messageId", messageId,
                        "reactions", msg.getReactions()
                ));
                sessionManager.broadcast(reactPacket, null);
            }
        }
    }

    /** Đánh dấu tin nhắn đã đọc */
    public void handleMessageRead(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) return;

        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String conversationId = data != null ? data.get("conversationId") : null;
        String messageId = data != null ? data.get("messageId") : null;

        if (conversationId != null) {
            Packet readPacket = Packet.create(EventType.MESSAGE_READ).withPayload(Map.of(
                    "conversationId", conversationId,
                    "messageId", messageId != null ? messageId : "",
                    "userId", currentUser.getId()
            ));
            sessionManager.broadcast(readPacket, currentUser.getId());
        }
    }

    /** Báo hiệu trạng thái gõ phím */
    public void handleTyping(ClientSession session, Packet packet) {
        User currentUser = session.getUser();
        if (currentUser == null) return;

        Map<String, String> data = packet.getPayloadAs(new TypeToken<Map<String, String>>() {}.getType());
        String conversationId = data != null ? data.get("conversationId") : null;

        if (conversationId != null) {
            Conversation conv = convRepo.findById(conversationId);
            if (conv != null && conv.getMemberIds() != null) {
                Packet typingPacket = Packet.create(packet.getType()).withPayload(Map.of(
                        "conversationId", conversationId,
                        "userId", currentUser.getId(),
                        "userName", currentUser.getDisplayName()
                ));
                for (String memberId : conv.getMemberIds()) {
                    if (!memberId.equals(currentUser.getId())) {
                        sessionManager.sendToUser(memberId, typingPacket);
                    }
                }
            }
        }
    }
}
